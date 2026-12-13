package dbms.parser;

import java.util.List;

/** Основной класс компонента SelectStatement проекта файловой мини-СУБД. */
public class SelectStatement extends Statement {
    public final String tableName;
    public final List<String> columns;
    public final WhereClause whereClause;

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public SelectStatement(String tableName, List<String> columns, WhereClause whereClause) {
        this.tableName = tableName;
        this.columns = columns;
        this.whereClause = whereClause;
    }

    @Override
    public String getType() { return "SELECT"; }

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public List<String> getSelectColumns() { return columns; }
/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public String getTableName() { return tableName; }

    public static class WhereClause {
        public final String column;
        public final String operator;
        public final String value;

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
        public WhereClause(String column, String operator, String value) {
            this.column = column;
            this.operator = operator;
            this.value = value;
        }
    }
}
