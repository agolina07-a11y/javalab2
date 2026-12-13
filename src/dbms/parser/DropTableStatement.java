package dbms.parser;

/** Основной класс компонента DropTableStatement проекта файловой мини-СУБД. */
public class DropTableStatement extends Statement {
    public final String tableName;

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public DropTableStatement(String tableName) {
        this.tableName = tableName;
    }

    @Override
    public String getType() { return "DROP TABLE"; }
}
