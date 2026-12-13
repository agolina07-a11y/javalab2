package dbms.storage;

import java.io.*;
import java.nio.file.*;

/** Основной класс компонента StorageManager проекта файловой мини-СУБД. */
public class StorageManager {
    private final Path dbDir;

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public StorageManager(Path dbDir) {
        this.dbDir = dbDir;
        try {
            Files.createDirectories(dbDir);
        } catch (IOException e) {
            throw new RuntimeException("Cannot create database directory", e);
        }
    }

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public void saveTable(String tableName, Object data) throws IOException {
        Path target = dbDir.resolve(tableName + ".dat");
        Path temp = dbDir.resolve(tableName + ".tmp");

        try (ObjectOutputStream oos = new ObjectOutputStream(Files.newOutputStream(temp))) {
            oos.writeObject(data);
            oos.flush();
        }

        // Атомарная замена файла (защита от crash)
        try {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public Object loadTable(String tableName) throws IOException, ClassNotFoundException {
        Path target = dbDir.resolve(tableName + ".dat");
        if (!Files.exists(target)) return null;

        try (ObjectInputStream ois = new ObjectInputStream(Files.newInputStream(target))) {
            return ois.readObject();
        }
    }

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public void deleteTable(String tableName) throws IOException {
        Path target = dbDir.resolve(tableName + ".dat");
        Files.deleteIfExists(target);
    }
}
