package dbms.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Поддерживаемые типы данных и преобразование SQL-значений в Java-типы. */
public enum DataType implements Serializable { INT, DOUBLE, STRING, BOOLEAN, DATE;
/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public Object parse(String value) {
        if (value == null) throw new IllegalArgumentException("Value cannot be NULL");
        value = value.trim();
        if (value.length() >= 2 && value.startsWith("'") && value.endsWith("'")) value = value.substring(1, value.length()-1);
        try {
            switch (this) {
                case INT: return Integer.valueOf(value);
                case DOUBLE: return Double.valueOf(value);
                case STRING: return value;
                case BOOLEAN:
                    if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false")) throw new IllegalArgumentException("BOOLEAN accepts only TRUE or FALSE");
                    return Boolean.valueOf(value);
                case DATE: return LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE);
                default: throw new IllegalArgumentException("Unknown type: " + this);
            }
        } catch (NumberFormatException ex) { throw new IllegalArgumentException("Invalid " + this + " value: " + value, ex); }
    }
/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public static DataType fromString(String type) { return DataType.valueOf(type.toUpperCase()); }
}
