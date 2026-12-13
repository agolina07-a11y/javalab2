package dbms.parser;

import dbms.model.Column;
import java.util.List;

/** Основной класс компонента CreateTableStatement проекта файловой мини-СУБД. */
public class CreateTableStatement extends Statement {
    public final String tableName;
    public final List<Column> columns;

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public CreateTableStatement(String tableName, List<Column> columns) {
        this.tableName = tableName;
        this.columns = columns;
    }

    @Override
    public String getType() { return "CREATE TABLE"; }
}
