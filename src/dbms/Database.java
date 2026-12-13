package dbms;

import dbms.model.*;
import dbms.storage.StorageManager;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Управляет таблицами базы данных и их файловым хранением. */
public class Database {
    private final Map<String, Table> tables = new LinkedHashMap<>();
    private final StorageManager storage = new StorageManager(Paths.get("db_data"));

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public Database() { loadAllTables(); }

    private String key(String name) { return name.toLowerCase(Locale.ROOT); }

    private void loadAllTables() {
        Path dir = Paths.get("db_data");
        if (!Files.exists(dir)) return;
        try (java.util.stream.Stream<Path> files = Files.list(dir)) {
            files.filter(p -> p.toString().endsWith(".dat")).forEach(p -> {
                String tableName = p.getFileName().toString().replaceFirst("\\.dat$", "");
                try { Object data = storage.loadTable(tableName); if (data instanceof Table) tables.put(key(tableName), (Table)data); }
                catch (Exception e) { System.err.println("Не удалось загрузить таблицу " + tableName + ": " + e.getMessage()); }
            });
        } catch (IOException e) { throw new RuntimeException("Не удалось прочитать каталог базы данных", e); }
    }

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public List<String> getTableNames() {
        List<String> names = new ArrayList<>(); for (Table t : tables.values()) names.add(t.getName()); return names;
    }

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public boolean hasTable(String name) { return tables.containsKey(key(name)); }

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public Table getTable(String name) {
        Table t = tables.get(key(name)); if (t == null) throw new IllegalArgumentException("Table not found: " + name); return t;
    }

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public void createTable(String name, List<Column> columns) {
        if (name == null || name.trim().isEmpty() || columns == null || columns.isEmpty()) throw new IllegalArgumentException("Table name and columns are required");
        if (hasTable(name)) throw new IllegalArgumentException("Table already exists: " + name);
        Set<String> names = new HashSet<>(); int pkCount = 0;
        for (Column c : columns) {
            if (!names.add(key(c.name))) throw new IllegalArgumentException("Duplicate column: " + c.name);
            if (c.isPrimaryKey) pkCount++;
            if (c.isForeignKey()) {
                Table parent = getTable(c.referencedTable); int parentCol = parent.getColumnIndex(c.referencedColumn);
                if (!parent.getColumns().get(parentCol).isPrimaryKey) throw new IllegalArgumentException("Referenced column must be PRIMARY KEY: " + c.referencedTable + "." + c.referencedColumn);
                if (parent.getColumnType(c.referencedColumn) != c.type) throw new IllegalArgumentException("Foreign key type must match referenced column type");
            }
        }
        if (pkCount > 1) throw new IllegalArgumentException("Only one PRIMARY KEY is supported");
        Table table = new Table(name, new ArrayList<>(columns)); tables.put(key(name), table); saveOne(name, table);
    }

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public void validateForeignKeys(Table table, Object[] values) {
        for (int i=0; i<table.getColumns().size(); i++) {
            Column c = table.getColumns().get(i);
            if (c.isForeignKey()) {
                Object value = values[i]; if (value == null) throw new IllegalArgumentException("Foreign key cannot be NULL: " + c.name);
                Table parent = getTable(c.referencedTable); int parentIdx = parent.getColumnIndex(c.referencedColumn);
                boolean found = false; for (Row r : parent.getRows()) if (value.equals(r.getValue(parentIdx))) { found=true; break; }
                if (!found) throw new IllegalArgumentException("Foreign key violation: " + c.name + "=" + value + " not found in " + c.referencedTable);
            }
        }
    }

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public void validateParentKeyCanBeChanged(Table parent, Object oldValue, Object newValue) {
        if (Objects.equals(oldValue, newValue)) return;
        for (Table child : tables.values()) for (int i=0; i<child.getColumns().size(); i++) {
            Column c=child.getColumns().get(i);
            if (c.isForeignKey() && key(c.referencedTable).equals(key(parent.getName())) &&
                    c.referencedColumn.equalsIgnoreCase(parent.getColumns().get(parent.getPrimaryKeyIndex()).name)) {
                for (Row cr:child.getRows()) if (oldValue.equals(cr.getValue(i)))
                    throw new IllegalArgumentException("Cannot change referenced primary key; child table " + child.getName() + " uses it");
            }
        }
    }

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public void validateParentRowCanBeDeleted(Table parent, Row row) {
        int pk = parent.getPrimaryKeyIndex(); if (pk < 0) return; Object pkValue = row.getValue(pk);
        for (Table child : tables.values()) for (int i=0; i<child.getColumns().size(); i++) {
            Column c=child.getColumns().get(i);
            if (c.isForeignKey() && key(c.referencedTable).equals(key(parent.getName()))) {
                int ref=parent.getColumnIndex(c.referencedColumn); if (ref != pk) continue;
                for (Row cr:child.getRows()) if (pkValue.equals(cr.getValue(i))) throw new IllegalArgumentException("Cannot delete referenced row from " + parent.getName() + "; child table " + child.getName() + " uses it");
            }
        }
    }

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public void dropTable(String name) {
        Table target=getTable(name);
        for (Table child:tables.values()) for (Column c:child.getColumns()) if(c.isForeignKey() && key(c.referencedTable).equals(key(name))) throw new IllegalArgumentException("Cannot drop table " + name + "; it is referenced by " + child.getName());
        tables.remove(key(name)); try { storage.deleteTable(target.getName()); } catch(IOException e) { throw new RuntimeException("Failed to delete table file",e); }
    }

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public void saveOne(String name, Table table) { try { storage.saveTable(name, table); } catch(IOException e) { throw new RuntimeException("Failed to save table " + name,e); } }
/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public void shutdown() { for(Table t:tables.values()) saveOne(t.getName(),t); }
}
