package dbms.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public enum DataType implements Serializable {
    INT, DOUBLE, STRING, BOOLEAN, DATE;

    public Object parse(String value) {
        value = value.trim().replace("'", "");
        switch (this) {
            case INT: return Integer.parseInt(value);
            case DOUBLE: return Double.parseDouble(value);
            case STRING: return value;
            case BOOLEAN: return Boolean.parseBoolean(value.toUpperCase());
            case DATE: return LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE);
            default: throw new IllegalArgumentException("Unknown type: " + this);
        }
    }

    public static DataType fromString(String type) {
        return DataType.valueOf(type.toUpperCase());
    }
}
