package dbms.parser;

import java.util.List;
import java.util.Map;

/** Основной класс компонента UpdateStatement проекта файловой мини-СУБД. */
public class UpdateStatement extends Statement {
    public final String tableName;
    public final Map<String, String> setClauses;
    public final SelectStatement.WhereClause whereClause;

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public UpdateStatement(String tableName, Map<String, String> setClauses,
                           SelectStatement.WhereClause whereClause) {
        this.tableName = tableName;
        this.setClauses = setClauses;
        this.whereClause = whereClause;
    }

    @Override
    public String getType() { return "UPDATE"; }
}
