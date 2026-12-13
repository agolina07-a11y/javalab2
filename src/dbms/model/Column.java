package dbms.model;

import java.io.Serializable;

/** Описание столбца таблицы, включая первичный и внешний ключи. */
public class Column implements Serializable {
    private static final long serialVersionUID = 1L;
    public final String name;
    public final DataType type;
    public final boolean isPrimaryKey;
    public final String referencedTable;
    public final String referencedColumn;

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public Column(String name, DataType type, boolean isPrimaryKey) {
        this(name, type, isPrimaryKey, null, null);
    }

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public Column(String name, DataType type, boolean isPrimaryKey, String referencedTable, String referencedColumn) {
        if (name == null || name.trim().isEmpty()) throw new IllegalArgumentException("Column name cannot be empty");
        if (isPrimaryKey && referencedTable != null) throw new IllegalArgumentException("A column cannot be both PRIMARY KEY and FOREIGN KEY");
        this.name = name; this.type = type; this.isPrimaryKey = isPrimaryKey;
        this.referencedTable = referencedTable; this.referencedColumn = referencedColumn;
    }

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public boolean isForeignKey() { return referencedTable != null; }

    @Override public String toString() {
        String result = name + ":" + type + (isPrimaryKey ? "(PK)" : "");
        if (isForeignKey()) result += "(FK -> " + referencedTable + "." + referencedColumn + ")";
        return result;
    }
}
