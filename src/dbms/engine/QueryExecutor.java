package dbms.engine;

import dbms.Database;
import dbms.model.*;
import dbms.parser.*;
import dbms.storage.BTreeIndex;
import java.util.*;

public class QueryExecutor {
    private final Database db;

    public QueryExecutor(Database db) {
        this.db = db;
    }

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

        Object[] parsedValues;

        if (stmt.columns.isEmpty()) {
            // INSERT INTO table VALUES (val1, val2, ...)
            if (stmt.values.size() != table.getColumns().size()) {
                throw new IllegalArgumentException(
                        "Column count mismatch: expected " + table.getColumns().size() +
                                ", got " + stmt.values.size());
            }
            parsedValues = new Object[stmt.values.size()];
            for (int i = 0; i < stmt.values.size(); i++) {
                parsedValues[i] = table.getColumns().get(i).type.parse(stmt.values.get(i));
            }
        } else {
            // INSERT INTO table (col1, col2) VALUES (val1, val2)
            parsedValues = new Object[table.getColumns().size()];
            for (int i = 0; i < stmt.columns.size(); i++) {
                int colIdx = table.getColumnIndex(stmt.columns.get(i));
                parsedValues[colIdx] = table.getColumns().get(colIdx).type.parse(stmt.values.get(i));
            }
        }

        // Проверка уникальности PK
        int pkIdx = table.getPrimaryKeyIndex();
        if (pkIdx != -1) {
            Object newPk = parsedValues[pkIdx];
            if (newPk == null) {
                throw new IllegalArgumentException("Primary key cannot be NULL");
            }
            for (Row row : table.getRows()) {
                if (newPk.equals(row.getValue(pkIdx))) {
                    throw new IllegalArgumentException("Primary key violation: " + newPk);
                }
            }
        }

        table.addRow(new Row(parsedValues));
        return 1;
    }

    // FIX #9: перестроение индексов после UPDATE
    private int executeUpdate(UpdateStatement stmt) {
        Table table = db.getTable(stmt.tableName);
        int count = 0;

        for (Row row : table.getRows()) {
            if (stmt.whereClause == null || matchesWhere(row, stmt.whereClause, table)) {
                for (Map.Entry<String, String> entry : stmt.setClauses.entrySet()) {
                    int colIdx = table.getColumnIndex(entry.getKey());
                    Object newVal = table.getColumns().get(colIdx).type.parse(entry.getValue());
                    row.setValue(colIdx, newVal);
                }
                count++;
            }
        }

        if (count > 0) {
            table.rebuildIndexes();
        }
        return count;
    }

    // FIX #9: перестроение индексов после DELETE
    private int executeDelete(DeleteStatement stmt) {
        Table table = db.getTable(stmt.tableName);
        List<Row> toDelete = new ArrayList<>();

        for (Row row : table.getRows()) {
            if (stmt.whereClause == null || matchesWhere(row, stmt.whereClause, table)) {
                toDelete.add(row);
            }
        }

        table.getRows().removeAll(toDelete);

        if (!toDelete.isEmpty()) {
            table.rebuildIndexes();
        }
        return toDelete.size();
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