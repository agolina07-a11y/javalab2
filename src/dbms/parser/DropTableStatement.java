package dbms.parser;

public class DropTableStatement extends Statement {
    public final String tableName;

    public DropTableStatement(String tableName) {
        this.tableName = tableName;
    }

    @Override
    public String getType() { return "DROP TABLE"; }
}