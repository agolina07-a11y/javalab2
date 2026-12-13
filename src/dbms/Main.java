package dbms;

import dbms.engine.QueryExecutor;
import dbms.model.*;
import dbms.parser.*;
import java.util.*;

/**
 * Точка входа и консольный REPL-интерфейс (паттерн Command для ввода).
 * Поддерживает SQL-команды и служебные: HELP, SHOW TABLES, DESC, BENCHMARK.
 * Данные автоматически сохраняются при корректном и аварийном завершении.
 */
/** Основной класс компонента Main проекта файловой мини-СУБД. */
public class Main {
    private static Database db;

/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    @SuppressWarnings("unchecked")
    public static void main(String[] args) {
        db = new Database();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\nСохранение данных...");
            db.shutdown();
        }));
        QueryParser parser = new QueryParser();
        QueryExecutor executor = new QueryExecutor(db);
        Scanner scanner = new Scanner(System.in);

        System.out.println("╔══════════════════════════════════════════════╗");
        System.out.println("║   Введите HELP для списка команд             ║");
        System.out.println("║   Для выхода введите exit                    ║");
        System.out.println("╚══════════════════════════════════════════════╝");
        System.out.println("База данных готова. Введите SHOW TABLES; для просмотра таблиц.");
        System.out.println();

        while (true) {
            System.out.print("dbms> ");
            if (!scanner.hasNextLine()) break;
            String input = scanner.nextLine().trim();
            if (input.equalsIgnoreCase("exit")) { db.shutdown(); System.out.println("До свидания!"); break; }
            if (input.isEmpty()) continue;
            String upper = input.toUpperCase();
            if (upper.equals("HELP")) { printHelp(); continue; }
            if (upper.startsWith("SHOW TABLES")) { printTables(); continue; }
            if (upper.startsWith("BENCHMARK")) { runBenchmark(input); continue; }
            for (String q : input.split(";")) {
                q = q.trim();
                if (q.isEmpty()) continue;
                try {
                    if (q.toUpperCase().startsWith("DESC")) { printDesc(q); continue; }
                    Statement stmt = parser.parse(q);
                    Object result = executor.execute(stmt);
                    if (result instanceof Iterator) printTable((Iterator<Row>) result, (SelectStatement) stmt);
                    else if (result != null) System.out.println("✓ " + result);
                } catch (Exception e) {
                    System.out.println("✗ ОШИБКА: " + e.getMessage());
                }
            }
            System.out.println();
        }
    }

    private static void printHelp() {
        System.out.println("Поддерживаемые команды:");
        System.out.println("  CREATE TABLE t (col TYPE [PRIMARY KEY] [REFERENCES t2(col)], ...);");
        System.out.println("  DROP TABLE t;");
        System.out.println("  INSERT INTO t VALUES (...);  INSERT INTO t (c1,c2) VALUES (...);");
        System.out.println("  SELECT * FROM t [WHERE col OP val];");
        System.out.println("  UPDATE t SET col=val [WHERE ...];   DELETE FROM t [WHERE ...];");
        System.out.println("  CREATE INDEX name ON t (col);");
        System.out.println("  SHOW TABLES;   DESC t;   BENCHMARK [N];   HELP;   exit");
        System.out.println("Типы: INT DOUBLE STRING BOOLEAN DATE");
    }

    private static void printTables() {
        System.out.println("Таблицы: " + String.join(", ", db.getTableNames()));
    }

    private static void printDesc(String q) {
        String[] parts = q.split("\\s+");
        if (parts.length < 2) { System.out.println("Использование: DESC table_name"); return; }
        Table t = db.getTable(parts[1]);
        System.out.println("Столбцы таблицы " + t.getName() + ":");
        for (Column c : t.getColumns()) System.out.println("  " + c);
    }

    /**
     * Замер производительности: сравнение полного сканирования и поиска по B-Tree индексу.
     * Вставляет N записей, выполняет 5 запросов без индекса, создаёт индекс и повторяет.
     */
    private static void runBenchmark(String input) {
        int n = 100000;
        String[] parts = input.trim().split("\\s+");
        if (parts.length > 1) { try { n = Integer.parseInt(parts[1]); } catch (NumberFormatException ignored) {} }
        System.out.println("BENCHMARK: генерация " + n + " записей...");
        if (db.getTableNames().contains("bench")) db.dropTable("bench");
        List<Column> cols = Arrays.asList(
            new Column("id", DataType.INT, true),
            new Column("value", DataType.DOUBLE, false));
        db.createTable("bench", cols);
        Table bench = db.getTable("bench");
        for (int i = 0; i < n; i++) bench.addRow(new Row(new Object[]{i, (double) i}));
        double target = n / 2.0;
        int runs = 5;

        long noIdx = 0;
        for (int r = 0; r < runs; r++) {
            long start = System.nanoTime();
            int found = 0;
            for (Row row : bench.getRows()) if (((Double) row.getValue(1)) == target) found++;
            noIdx += System.nanoTime() - start;
        }
        bench.createIndex("value");
        long withIdx = 0;
        for (int r = 0; r < runs; r++) {
            long start = System.nanoTime();
            int found = bench.getIndex("value").getExact((Comparable<?>) target).size();
            withIdx += System.nanoTime() - start;
        }
        double noMs = noIdx / 1e6 / runs, withMs = withIdx / 1e6 / runs;
        System.out.printf("Без индекса (Full Scan):  %.3f мс%n", noMs);
        System.out.printf("С B-Tree индексом:        %.3f мс%n", withMs);
        System.out.printf("Ускорение:                %.0fx%n", noMs / withMs);
        db.dropTable("bench");
        System.out.println("(таблица bench удалена, чтобы не раздувать диск)");
    }

    private static String repeat(String s, int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) sb.append(s);
        return sb.toString();
    }

    private static void printTable(Iterator<Row> iterator, SelectStatement stmt) {
        List<Row> rows = new ArrayList<>();
        while (iterator.hasNext()) rows.add(iterator.next());
        if (rows.isEmpty()) { System.out.println("(пустой результат)"); return; }
        List<String> columns = (stmt.columns.size() == 1 && stmt.columns.get(0).equals("*"))
            ? db.getTable(stmt.tableName).getColumnNames() : stmt.columns;
        int[] widths = new int[columns.size()];
        for (int i = 0; i < columns.size(); i++) widths[i] = Math.max(columns.get(i).length(), 10);
        for (Row row : rows)
            for (int i = 0; i < row.size() && i < widths.length; i++)
                widths[i] = Math.max(widths[i], String.valueOf(row.getValue(i)).length());
        StringBuilder header = new StringBuilder(), sep = new StringBuilder();
        for (int i = 0; i < columns.size(); i++) {
            if (i > 0) { header.append(" | "); sep.append("-+-"); }
            header.append(String.format("%-" + widths[i] + "s", columns.get(i)));
            sep.append(repeat("-", widths[i]));
        }
        System.out.println(header); System.out.println(sep);
        for (Row row : rows) {
            StringBuilder line = new StringBuilder();
            for (int i = 0; i < row.size() && i < widths.length; i++) {
                if (i > 0) line.append(" | ");
                line.append(String.format("%-" + widths[i] + "s", row.getValue(i)));
            }
            System.out.println(line);
        }
        System.out.println("(" + rows.size() + " строк)");
    }
}
