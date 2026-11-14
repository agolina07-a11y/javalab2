package dbms.model;

import dbms.storage.BTreeIndex;
import java.io.Serializable;
import java.util.*;
import java.util.stream.Collectors;

public class Table implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String name;
    private final List<Column> columns;
    private final List<Row> rows;
    private final Map<String, BTreeIndex> indexes;

    public Table(String name, List<Column> columns) {
        this.name = name;
        this.columns = columns;
        this.rows = new ArrayList<>();
        this.indexes = new HashMap<>();
    }

    public String getName() { return name; }
    public List<Column> getColumns() { return columns; }
    public List<Row> getRows() { return rows; }

    public List<String> getColumnNames() {
        return columns.stream().map(c -> c.name).collect(Collectors.toList());
    }

    public int getColumnIndex(String columnName) {
        for (int i = 0; i < columns.size(); i++) {
            if (columns.get(i).name.equalsIgnoreCase(columnName)) {
                return i;
            }
        }
        throw new IllegalArgumentException("Column not found: " + columnName);
    }

    public DataType getColumnType(String columnName) {
        int idx = getColumnIndex(columnName);
        return columns.get(idx).type;
    }

    public void addRow(Row row) {
        rows.add(row);
        int rowIndex = rows.size() - 1;

        for (Map.Entry<String, BTreeIndex> entry : indexes.entrySet()) {
            String colName = entry.getKey();
            BTreeIndex index = entry.getValue();
            int colIdx = getColumnIndex(colName);
            Comparable<?> value = (Comparable<?>) row.getValue(colIdx);
            index.addEntry(value, rowIndex);
        }
    }

    public BTreeIndex getIndex(String columnName) {
        return indexes.get(columnName);
    }

    public void createIndex(String columnName) {
        BTreeIndex index = new BTreeIndex(columnName);
        int colIdx = getColumnIndex(columnName);

        for (int i = 0; i < rows.size(); i++) {
            Comparable<?> value = (Comparable<?>) rows.get(i).getValue(colIdx);
            index.addEntry(value, i);
        }

        indexes.put(columnName, index);
    }

    // FIX #9: перестроение индексов после UPDATE/DELETE
    public void rebuildIndexes() {
        Set<String> indexedColumns = new HashSet<>(indexes.keySet());
        indexes.clear();
        for (String colName : indexedColumns) {
            createIndex(colName);
        }
    }

    public int getPrimaryKeyIndex() {
        for (int i = 0; i < columns.size(); i++) {
            if (columns.get(i).isPrimaryKey) return i;
        }
        return -1;
    }
}