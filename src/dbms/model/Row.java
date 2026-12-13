package dbms.model;

import java.io.Serializable;
import java.util.Arrays;

/** Основной класс компонента Row проекта файловой мини-СУБД. */
public class Row implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Object[] values;

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public Row(Object[] values) {
        this.values = values;
    }

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public Object getValue(int index) {
        return values[index];
    }

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public void setValue(int index, Object value) {
        values[index] = value;
    }

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public int size() {
        return values.length;
    }

    @Override
    public String toString() {
        return Arrays.toString(values);
    }
}
