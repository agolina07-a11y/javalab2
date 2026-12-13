package dbms.storage;

import java.io.Serializable;
import java.util.*;

/** Основной класс компонента BTreeIndex проекта файловой мини-СУБД. */
public class BTreeIndex implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String columnName;
    private final TreeMap<Comparable<?>, List<Integer>> indexMap;

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public BTreeIndex(String columnName) {
        this.columnName = columnName;
        this.indexMap = new TreeMap<>();
    }

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public String getColumnName() {
        return columnName;
    }

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public void addEntry(Comparable<?> key, int rowIndex) {
        indexMap.computeIfAbsent(key, k -> new ArrayList<>()).add(rowIndex);
    }

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public List<Integer> getExact(Comparable<?> key) {
        return indexMap.getOrDefault(key, Collections.emptyList());
    }

    @SuppressWarnings("unchecked")
/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public List<Integer> getRange(Comparable<?> from, boolean inclusiveFrom,
                                  Comparable<?> to, boolean inclusiveTo) {
        NavigableMap<Comparable<?>, List<Integer>> sub =
                indexMap.subMap(from, inclusiveFrom, to, inclusiveTo);
        List<Integer> result = new ArrayList<>();
        sub.values().forEach(result::addAll);
        return result;
    }

    @SuppressWarnings("unchecked")
/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public List<Integer> getGreaterThan(Comparable<?> value, boolean inclusive) {
        NavigableMap<Comparable<?>, List<Integer>> sub =
                indexMap.tailMap(value, inclusive);
        List<Integer> result = new ArrayList<>();
        sub.values().forEach(result::addAll);
        return result;
    }

    @SuppressWarnings("unchecked")
/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public List<Integer> getLessThan(Comparable<?> value, boolean inclusive) {
        NavigableMap<Comparable<?>, List<Integer>> sub =
                indexMap.headMap(value, inclusive);
        List<Integer> result = new ArrayList<>();
        sub.values().forEach(result::addAll);
        return result;
    }
}
