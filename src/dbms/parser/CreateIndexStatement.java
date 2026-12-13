package dbms.parser;

/** Основной класс компонента CreateIndexStatement проекта файловой мини-СУБД. */
public class CreateIndexStatement extends Statement {
    public final String indexName;
    public final String tableName;
    public final String columnName;

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public CreateIndexStatement(String indexName, String tableName, String columnName) {
        this.indexName = indexName;
        this.tableName = tableName;
        this.columnName = columnName;
    }

    @Override
    public String getType() { return "CREATE INDEX"; }
}
