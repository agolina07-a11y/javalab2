package dbms.model;

import java.io.Serializable;

public class Column implements Serializable {
    private static final long serialVersionUID = 1L;

    public final String name;
    public final DataType type;
    public final boolean isPrimaryKey;

    public Column(String name, DataType type, boolean isPrimaryKey) {
        this.name = name;
        this.type = type;
        this.isPrimaryKey = isPrimaryKey;
    }

    @Override
    public String toString() {
        return name + ":" + type + (isPrimaryKey ? "(PK)" : "");
    }
}
