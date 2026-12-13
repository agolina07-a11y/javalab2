package dbms.engine;

import dbms.Database;
import dbms.model.*;
import dbms.parser.*;
import dbms.storage.BTreeIndex;
import java.util.*;

/** Основной класс компонента QueryExecutor проекта файловой мини-СУБД. */
public class QueryExecutor {
    private final Database db;

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public QueryExecutor(Database db) {
        this.db = db;
    }

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public Object execute(Statement stmt) {
        if (stmt instanceof SelectStatement) return executeSelect((SelectStatement) stmt);
        if (stmt instanceof InsertStatement) return executeInsert((InsertStatement) stmt);
        if (stmt instanceof UpdateStatement) return executeUpdate((UpdateStatement) stmt);
        if (stmt instanceof DeleteStatement) return executeDelete((DeleteStatement) stmt);
        if (stmt instanceof CreateTableStatement) return executeCreateTable((CreateTableStatement) stmt);
        if (stmt instanceof DropTableStatement) return executeDropTable((DropTableStatement) stmt);
        if (stmt instanceof CreateIndexStatement) return executeCreateIndex((CreateIndexStatement) stmt);
        throw new IllegalArgumentException("Unknown statement type");
    }

    // FIX #8: добавлена проекция колонок
    private Iterator<Row> executeSelect(SelectStatement stmt) {
        Table table = db.getTable(stmt.tableName);
        List<Row> allRows = table.getRows();

        List<Row> filteredRows;

        if (stmt.whereClause == null) {
            filteredRows = allRows;
        } else {
            String colName = stmt.whereClause.column;
            BTreeIndex index = table.getIndex(colName);

            if (index != null) {
                Object val = table.getColumnType(colName).parse(stmt.whereClause.value);
                List<Integer> rowIds;

                switch (stmt.whereClause.operator) {
                    case "=": rowIds = index.getExact((Comparable<?>) val); break;
                    case ">": rowIds = index.getGreaterThan((Comparable<?>) val, false); break;
                    case ">=": rowIds = index.getGreaterThan((Comparable<?>) val, true); break;
                    case "<": rowIds = index.getLessThan((Comparable<?>) val, false); break;
                    case "<=": rowIds = index.getLessThan((Comparable<?>) val, true); break;
                    default: rowIds = fullScan(allRows, stmt.whereClause, table);
                }

                filteredRows = new ArrayList<>();
                for (Integer id : rowIds) {
                    filteredRows.add(allRows.get(id));
                }
            } else {
                List<Integer> rowIds = fullScan(allRows, stmt.whereClause, table);
                filteredRows = new ArrayList<>();
                for (Integer id : rowIds) {
                    filteredRows.add(allRows.get(id));
                }
            }
        }

        // FIX #8: проекция — оставляем только запрошенные колонки
        List<String> selectColumns = stmt.columns;
        if (selectColumns.size() == 1 && selectColumns.get(0).equals("*")) {
            return filteredRows.iterator();
        }

        // Создаём новые Row только с нужными колонками
        List<Row> projectedRows = new ArrayList<>();
        List<Integer> colIndexes = new ArrayList<>();
        for (String colName : selectColumns) {
            colIndexes.add(table.getColumnIndex(colName));
        }

        for (Row row : filteredRows) {
            Object[] projectedValues = new Object[colIndexes.size()];
            for (int i = 0; i < colIndexes.size(); i++) {
                projectedValues[i] = row.getValue(colIndexes.get(i));
            }
            projectedRows.add(new Row(projectedValues));
        }

        return projectedRows.iterator();
    }

    private List<Integer> fullScan(List<Row> rows, SelectStatement.WhereClause where, Table table) {
        List<Integer> result = new ArrayList<>();
        int colIdx = table.getColumnIndex(where.column);
        Object val = table.getColumnType(where.column).parse(where.value);

        for (int i = 0; i < rows.size(); i++) {
            Object rowVal = rows.get(i).getValue(colIdx);
            if (compare(rowVal, where.operator, val)) {
                result.add(i);
            }
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private boolean compare(Object left, String op, Object right) {
        if (!(left instanceof Comparable) || !(right instanceof Comparable)) return false;
        int cmp = ((Comparable) left).compareTo(right);
        switch (op) {
            case "=": return cmp == 0;
            case "!=": return cmp != 0;
            case ">": return cmp > 0;
            case ">=": return cmp >= 0;
            case "<": return cmp < 0;
            case "<=": return cmp <= 0;
            default: return false;
        }
    }

    // FIX #7: исправлена вставка с указанием колонок
    private int executeInsert(InsertStatement stmt) {
        Table table = db.getTable(stmt.tableName);
        if (stmt.columns.isEmpty() && stmt.values.size() != table.getColumns().size()) throw new IllegalArgumentException("Column count mismatch");
        if (!stmt.columns.isEmpty() && stmt.columns.size() != stmt.values.size()) throw new IllegalArgumentException("Column/value count mismatch");
        Object[] values = new Object[table.getColumns().size()];
        if (stmt.columns.isEmpty()) {
            for (int i=0;i<values.length;i++) values[i]=table.getColumns().get(i).type.parse(stmt.values.get(i));
        } else {
            Set<Integer> used = new HashSet<>();
            for (int i=0;i<stmt.columns.size();i++) {
                int idx=table.getColumnIndex(stmt.columns.get(i));
                if (!used.add(idx)) throw new IllegalArgumentException("Column specified more than once: " + stmt.columns.get(i));
                values[idx]=table.getColumns().get(idx).type.parse(stmt.values.get(i));
            }
            for(int i=0;i<values.length;i++) if(values[i]==null) throw new IllegalArgumentException("Missing value for column " + table.getColumns().get(i).name);
        }
        int pk=table.getPrimaryKeyIndex();
        if(pk>=0) { if(values[pk]==null) throw new IllegalArgumentException("Primary key cannot be NULL"); for(Row r:table.getRows()) if(values[pk].equals(r.getValue(pk))) throw new IllegalArgumentException("Primary key violation: " + values[pk]); }
        db.validateForeignKeys(table, values);
        table.addRow(new Row(values)); db.saveOne(table.getName(),table); return 1;
    }

    private int executeUpdate(UpdateStatement stmt) {
        Table table=db.getTable(stmt.tableName); int pk=table.getPrimaryKeyIndex(); int count=0;
        List<Object[]> proposed=new ArrayList<>(); List<Row> targets=new ArrayList<>();
        for(Row row:table.getRows()) if(stmt.whereClause==null || matchesWhere(row,stmt.whereClause,table)) {
            Object[] values=new Object[row.size()]; for(int i=0;i<row.size();i++) values[i]=row.getValue(i);
            for(Map.Entry<String,String> e:stmt.setClauses.entrySet()) values[table.getColumnIndex(e.getKey())]=table.getColumnType(e.getKey()).parse(e.getValue());
            db.validateForeignKeys(table,values); targets.add(row); proposed.add(values);
        }
        if(pk>=0) {
            Set<Object> keys=new HashSet<>(); for(Row r:table.getRows()) { int pos=targets.indexOf(r); Object v=pos>=0?proposed.get(pos)[pk]:r.getValue(pk); if(v==null || !keys.add(v)) throw new IllegalArgumentException("PRIMARY KEY must remain unique"); }
        }
        if (pk >= 0) for (int i=0;i<targets.size();i++)
            db.validateParentKeyCanBeChanged(table, targets.get(i).getValue(pk), proposed.get(i)[pk]);
        for(int i=0;i<targets.size();i++) { Row r=targets.get(i); Object[] v=proposed.get(i); for(int c=0;c<v.length;c++) r.setValue(c,v[c]); count++; }
        if(count>0) { table.rebuildIndexes(); db.saveOne(table.getName(),table); } return count;
    }

    private int executeDelete(DeleteStatement stmt) {
        Table table=db.getTable(stmt.tableName); List<Row> targets=new ArrayList<>();
        for(Row row:table.getRows()) if(stmt.whereClause==null || matchesWhere(row,stmt.whereClause,table)) targets.add(row);
        for(Row row:targets) db.validateParentRowCanBeDeleted(table,row);
        table.getRows().removeAll(targets); if(!targets.isEmpty()) { table.rebuildIndexes(); db.saveOne(table.getName(),table); } return targets.size();
    }

    private boolean matchesWhere(Row row, SelectStatement.WhereClause where, Table table) {
        int colIdx = table.getColumnIndex(where.column);
        Object rowVal = row.getValue(colIdx);
        Object whereVal = table.getColumnType(where.column).parse(where.value);
        return compare(rowVal, where.operator, whereVal);
    }

    private String executeCreateTable(CreateTableStatement stmt) {
        db.createTable(stmt.tableName, stmt.columns);
        return "Table " + stmt.tableName + " created";
    }

    private String executeDropTable(DropTableStatement stmt) {
        db.dropTable(stmt.tableName);
        return "Table " + stmt.tableName + " dropped";
    }

    private String executeCreateIndex(CreateIndexStatement stmt) {
        Table table = db.getTable(stmt.tableName);
        table.createIndex(stmt.columnName);
        return "Index " + stmt.indexName + " created on " + stmt.tableName + "(" + stmt.columnName + ")";
    }
}
