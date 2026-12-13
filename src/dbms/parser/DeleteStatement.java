package dbms.parser;

/** Основной класс компонента DeleteStatement проекта файловой мини-СУБД. */
public class DeleteStatement extends Statement {
    public final String tableName;
    public final SelectStatement.WhereClause whereClause;

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public DeleteStatement(String tableName, SelectStatement.WhereClause whereClause) {
        this.tableName = tableName;
        this.whereClause = whereClause;
    }

    @Override
    public String getType() { return "DELETE"; }
}
