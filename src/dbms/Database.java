package dbms;

import dbms.model.*;
import dbms.storage.StorageManager;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public class Database {
    private final Map<String, Table> tables;
    private final StorageManager storage;

    public Database() {
        this.tables = new HashMap<>();
        this.storage = new StorageManager(Paths.get("db_data"));
        loadAllTables();
    }

    private void loadAllTables() {
        try {
            Path dbDir = Paths.get("db_data");
            if (!Files.exists(dbDir)) return;

            Files.list(dbDir)
                    .filter(p -> p.toString().endsWith(".dat"))
                    .forEach(p -> {
                        try {
                            String tableName = p.getFileName().toString().replace(".dat", "");
                            Object data = storage.loadTable(tableName);
                            if (data instanceof Table) {
                                tables.put(tableName, (Table) data);
                            }
                        } catch (Exception e) {
                            System.err.println("Failed to load table: " + p + " - " + e.getMessage());
                        }
                    });
        } catch (IOException e) {
            System.err.println("Failed to load database: " + e.getMessage());
        }
    }

    public Table getTable(String name) {
        Table table = tables.get(name);
        if (table == null) throw new IllegalArgumentException("Table not found: " + name);
        return table;
    }

    public void createTable(String name, List<Column> columns) {
        if (tables.containsKey(name)) {
            throw new IllegalArgumentException("Table already exists: " + name);
        }
        tables.put(name, new Table(name, columns));
    }

    public void dropTable(String name) {
        if (!tables.containsKey(name)) {
            throw new IllegalArgumentException("Table not found: " + name);
        }
        tables.remove(name);
        try {
            storage.deleteTable(name);
        } catch (IOException e) {
            throw new RuntimeException("Failed to delete table file", e);
        }
    }

    public void shutdown() {
        for (Map.Entry<String, Table> entry : tables.entrySet()) {
            try {
                storage.saveTable(entry.getKey(), entry.getValue());
            } catch (IOException e) {
                System.err.println("Failed to save table: " + entry.getKey() + " - " + e.getMessage());
            }
        }
    }
}
