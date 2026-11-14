package dbms.model;

import java.io.Serializable;
import java.util.Arrays;

public class Row implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Object[] values;

    public Row(Object[] values) {
        this.values = values;
    }

    public Object getValue(int index) {
        return values[index];
    }

    public void setValue(int index, Object value) {
        values[index] = value;
    }

    public int size() {
        return values.length;
    }

    @Override
    public String toString() {
        return Arrays.toString(values);
    }
}