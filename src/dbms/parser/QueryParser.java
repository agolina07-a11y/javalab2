package dbms.parser;

import dbms.model.Column;
import dbms.model.DataType;
import java.util.*;
import java.util.regex.*;

/** Основной класс компонента QueryParser проекта файловой мини-СУБД. */
public class QueryParser {

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public List<String> tokenize(String sql) {
        List<String> tokens = new ArrayList<>();
        Matcher m = Pattern.compile(
                ">=|<=|!=|=|>|<|" +
                        "[,;()]|\\*|" +
                        "'[^']*'|" +
                        "-?[0-9]+(\\.[0-9]+)?|" +
                        "[a-zA-Z_][a-zA-Z_0-9]*"
        ).matcher(sql);

        while (m.find()) {
            String token = m.group();
            if (token.equals(",")) continue;
            if (token.startsWith("'") && token.endsWith("'")) {
                token = token.substring(1, token.length() - 1);
            }
            tokens.add(token);
        }
        return tokens;
    }

    private int indexOfIgnoreCase(List<String> tokens, String target) {
        for (int i = 0; i < tokens.size(); i++) {
            if (tokens.get(i).equalsIgnoreCase(target)) return i;
        }
        return -1;
    }

    // НОВЫЙ МЕТОД: поиск с учётом регистра начиная с позиции
    private int indexOfFrom(List<String> tokens, String target, int fromIndex) {
        for (int i = fromIndex; i < tokens.size(); i++) {
            if (tokens.get(i).equals(target)) return i;
        }
        return -1;
    }

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public Statement parse(String sql) {
        sql = sql.trim();
        if (sql.endsWith(";")) sql = sql.substring(0, sql.length() - 1).trim();

        List<String> tokens = tokenize(sql);
        if (tokens.isEmpty()) throw new IllegalArgumentException("Empty query");

        String command = tokens.get(0).toUpperCase();
        switch (command) {
            case "SELECT": return parseSelect(tokens);
            case "INSERT": return parseInsert(tokens);
            case "UPDATE": return parseUpdate(tokens);
            case "DELETE": return parseDelete(tokens);
            case "CREATE": return parseCreate(tokens);
            case "DROP": return parseDrop(tokens);
            default: throw new IllegalArgumentException("Unknown command: " + command);
        }
    }

    private SelectStatement parseSelect(List<String> tokens) {
        int fromIdx = indexOfIgnoreCase(tokens, "FROM");
        if (fromIdx == -1) throw new IllegalArgumentException("Missing FROM");

        List<String> columns = new ArrayList<>(tokens.subList(1, fromIdx));
        String tableName = tokens.get(fromIdx + 1);

        SelectStatement.WhereClause where = null;
        int whereIdx = indexOfIgnoreCase(tokens, "WHERE");
        if (whereIdx != -1) {
            where = parseWhereClause(tokens, whereIdx);
        }

        return new SelectStatement(tableName, columns, where);
    }

    private InsertStatement parseInsert(List<String> tokens) {
        int intoIdx = indexOfIgnoreCase(tokens, "INTO");
        if (intoIdx == -1) throw new IllegalArgumentException("Missing INTO");

        String tableName = tokens.get(intoIdx + 1);
        int valuesIdx = indexOfIgnoreCase(tokens, "VALUES");
        if (valuesIdx == -1) throw new IllegalArgumentException("Missing VALUES");

        List<String> columns = new ArrayList<>();
        if (valuesIdx > intoIdx + 2) {
            int openParen = tokens.indexOf("(");
            int closeParen = tokens.indexOf(")");
            if (openParen != -1 && closeParen != -1 && openParen < valuesIdx) {
                columns = new ArrayList<>(tokens.subList(openParen + 1, closeParen));
            }
        }

        // ИСПРАВЛЕНО: используем indexOfFrom вместо indexOf с двумя аргументами
        int openParen = indexOfFrom(tokens, "(", valuesIdx);
        int closeParen = indexOfFrom(tokens, ")", valuesIdx);
        if (openParen == -1 || closeParen == -1) {
            throw new IllegalArgumentException("Missing parentheses in VALUES");
        }
        List<String> values = new ArrayList<>(tokens.subList(openParen + 1, closeParen));

        return new InsertStatement(tableName, columns, values);
    }

    private UpdateStatement parseUpdate(List<String> tokens) {
        String tableName = tokens.get(1);
        int setIdx = indexOfIgnoreCase(tokens, "SET");
        int whereIdx = indexOfIgnoreCase(tokens, "WHERE");

        Map<String, String> setClauses = new LinkedHashMap<>();
        int end = whereIdx != -1 ? whereIdx : tokens.size();

        for (int i = setIdx + 1; i < end; i++) {
            if (i + 2 < end && tokens.get(i + 1).equals("=")) {
                setClauses.put(tokens.get(i), tokens.get(i + 2));
                i += 2;
            }
        }

        SelectStatement.WhereClause where = whereIdx != -1 ? parseWhereClause(tokens, whereIdx) : null;
        return new UpdateStatement(tableName, setClauses, where);
    }

    private DeleteStatement parseDelete(List<String> tokens) {
        int fromIdx = indexOfIgnoreCase(tokens, "FROM");
        String tableName = tokens.get(fromIdx + 1);
        int whereIdx = indexOfIgnoreCase(tokens, "WHERE");
        SelectStatement.WhereClause where = whereIdx != -1 ? parseWhereClause(tokens, whereIdx) : null;
        return new DeleteStatement(tableName, where);
    }

    private Statement parseCreate(List<String> tokens) {
        if (tokens.size() < 3) throw new IllegalArgumentException("Invalid CREATE");

        String type = tokens.get(1).toUpperCase();
        if (type.equals("TABLE")) {
            return parseCreateTable(tokens);
        } else if (type.equals("INDEX")) {
            return parseCreateIndex(tokens);
        }
        throw new IllegalArgumentException("Unknown CREATE type: " + type);
    }

    private CreateTableStatement parseCreateTable(List<String> tokens) {
        if (tokens.size() < 6 || !tokens.get(3).equals("(")) throw new IllegalArgumentException("Invalid CREATE TABLE syntax");
        String tableName = tokens.get(2);
        int close = tokens.lastIndexOf(")");
        if (close < 0) throw new IllegalArgumentException("Missing ) in CREATE TABLE");
        List<Column> columns = new ArrayList<>();
        int i = 4;
        while (i < close) {
            String name = tokens.get(i++);
            if (i >= close) throw new IllegalArgumentException("Missing column type for " + name);
            DataType type = DataType.fromString(tokens.get(i++));
            boolean pk = false; String refTable = null; String refColumn = null;
            if (i < close && tokens.get(i).equalsIgnoreCase("PRIMARY")) {
                if (i + 1 >= close || !tokens.get(i + 1).equalsIgnoreCase("KEY")) throw new IllegalArgumentException("Expected PRIMARY KEY");
                pk = true; i += 2;
            } else if (i < close && tokens.get(i).equalsIgnoreCase("REFERENCES")) {
                if (i + 3 >= close || !tokens.get(i + 2).equals("(")) throw new IllegalArgumentException("Expected REFERENCES table(column)");
                if (!tokens.get(i + 4).equals(")")) throw new IllegalArgumentException("Expected closing ) in REFERENCES");
                refTable = tokens.get(i + 1); refColumn = tokens.get(i + 3); i += 5;
            }
            columns.add(new Column(name, type, pk, refTable, refColumn));
        }
        if (columns.isEmpty()) throw new IllegalArgumentException("Table must contain at least one column");
        return new CreateTableStatement(tableName, columns);
    }

    private CreateIndexStatement parseCreateIndex(List<String> tokens) {
        int onIdx = indexOfIgnoreCase(tokens, "ON");
        String indexName = tokens.get(2);
        String tableName = tokens.get(onIdx + 1);
        // ИСПРАВЛЕНО: используем indexOfFrom
        int openParen = indexOfFrom(tokens, "(", onIdx);
        String columnName = tokens.get(openParen + 1);
        return new CreateIndexStatement(indexName, tableName, columnName);
    }

    private Statement parseDrop(List<String> tokens) {
        String tableName = tokens.get(2);
        return new DropTableStatement(tableName);
    }

    private SelectStatement.WhereClause parseWhereClause(List<String> tokens, int whereIdx) {
        String column = tokens.get(whereIdx + 1);
        String operator = tokens.get(whereIdx + 2);
        String value = tokens.get(whereIdx + 3);
        return new SelectStatement.WhereClause(column, operator, value);
    }
}
