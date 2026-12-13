package dbms.parser;

import java.util.List;
import java.util.Map;

/** Основной класс компонента InsertStatement проекта файловой мини-СУБД. */
public class InsertStatement extends Statement {
    public final String tableName;
    public final List<String> columns;
    public final List<String> values;

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public InsertStatement(String tableName, List<String> columns, List<String> values) {
        this.tableName = tableName;
        this.columns = columns;
        this.values = values;
    }

    @Override
    public String getType() { return "INSERT"; }
}
