# Файловая мини-СУБД на Java

## 1. Назначение

Программа реализует упрощённую реляционную СУБД с консольным интерфейсом. Данные хранятся в отдельных файлах `db_data/<имя_таблицы>.dat` с помощью Java-сериализации. Таблицы и индексы загружаются при запуске и сохраняются после изменения данных и при завершении программы.

## 2. Архитектура

Проект разделён на пять уровней:

- **UI (`Main`)** — консольный интерфейс, ввод команд и вывод таблиц.
- **Parser (`QueryParser`, `Statement` и наследники)** — разбор поддерживаемого подмножества SQL.
- **Engine (`QueryExecutor`)** — выполнение разобранных команд.
- **Model (`Table`, `Row`, `Column`, `DataType`)** — структура таблиц, строк, столбцов и типы значений.
- **Storage (`StorageManager`, `BTreeIndex`)** — сохранение/загрузка объектов и индексация.

### 2.1. Диаграмма классов (PlantUML)

```plantuml
@startuml
class Main
class Database
class QueryParser
class QueryExecutor
abstract class Statement
class SelectStatement
class InsertStatement
class UpdateStatement
class DeleteStatement
class CreateTableStatement
class DropTableStatement
class CreateIndexStatement
class Table
class Row
class Column
class DataType
class StorageManager
class BTreeIndex
Main --> Database
Main --> QueryParser
Main --> QueryExecutor
QueryParser ..> Statement : creates
Statement <|-- SelectStatement
Statement <|-- InsertStatement
Statement <|-- UpdateStatement
Statement <|-- DeleteStatement
Statement <|-- CreateTableStatement
Statement <|-- DropTableStatement
Statement <|-- CreateIndexStatement
QueryExecutor --> Database
Database "1" o-- "*" Table
Database --> StorageManager
Table "1" o-- "*" Column
Table "1" o-- "*" Row
Table --> BTreeIndex
Column --> DataType
@enduml
```

### 2.2. Диаграмма последовательностей SELECT

```plantuml
@startuml
actor User
participant Main
participant QueryParser
participant QueryExecutor
participant Database
participant Table
User -> Main : SELECT * FROM products WHERE price > 100;
Main -> QueryParser : parse(sql)
QueryParser --> Main : SelectStatement
Main -> QueryExecutor : execute(statement)
QueryExecutor -> Database : getTable("products")
Database --> QueryExecutor : Table
QueryExecutor -> Table : getIndex("price")
alt индекс существует
Table --> QueryExecutor : BTreeIndex
QueryExecutor -> BTreeIndex : getGreaterThan(100, false)
BTreeIndex --> QueryExecutor : индексы строк
else индекса нет
QueryExecutor -> Table : полный просмотр строк
end
QueryExecutor --> Main : Iterator<Row>
Main --> User : табличный результат
@enduml
```

## 3. Связь таблиц и ограничения

Поддерживается один первичный ключ на таблицу и внешний ключ на первичный ключ другой ранее созданной таблицы. Внешний ключ объявляется в столбце:

```sql
CREATE TABLE categories (id INT PRIMARY KEY, title STRING);
CREATE TABLE products (id INT PRIMARY KEY, name STRING, category_id INT REFERENCES categories(id), price DOUBLE, active BOOLEAN, created DATE);
```

При `INSERT` и `UPDATE` проверяется существование родительской записи. Нельзя удалить родительскую запись или таблицу, на которую ссылаются дочерние данные. Нельзя изменить первичный ключ, если на него есть ссылки.

## 4. Поддерживаемые типы и SQL-команды

Типы: `INT`, `DOUBLE`, `STRING`, `BOOLEAN`, `DATE` (дата в формате `YYYY-MM-DD`).

Поддерживаются:

- `CREATE TABLE` с `PRIMARY KEY` и `REFERENCES`;
- `DROP TABLE`;
- `INSERT INTO table VALUES (...)` и `INSERT INTO table (columns) VALUES (...)`;
- `SELECT *` и выбор перечисленных столбцов с одним условием `WHERE`;
- операторы сравнения `=`, `!=`, `>`, `>=`, `<`, `<=`;
- `UPDATE` с присваиваниями и одним условием `WHERE`;
- `DELETE` с одним условием `WHERE`;
- `CREATE INDEX name ON table (column)`;
- служебные команды `SHOW TABLES`, `DESC table`, `HELP`, `BENCHMARK [N]`, `exit`.

Ограничения учебной реализации: нет `JOIN`, `GROUP BY`, `ORDER BY`, `AND`/`OR`, `NULL`, составных первичных ключей и транзакций. Это подмножество SQL, а не промышленная СУБД.

## 5. Индексация

Индекс реализован на основе `java.util.TreeMap` (сбалансированное дерево поиска). Он хранит значение индексируемого столбца и номера соответствующих строк. Для условий сравнения по индексируемому столбцу `SELECT` использует индекс; в противном случае выполняется полный просмотр таблицы. После `UPDATE` и `DELETE` индексы перестраиваются. Индексы сериализуются вместе с таблицей.

Важно: в проекте используется `TreeMap`, поэтому в отчёте следует называть это **индексом на основе TreeMap**, а не самостоятельной реализацией B-Tree.

## 6. Сборка и запуск

Требуется JDK 8 или новее. Из корневой папки проекта:

```bash
mkdir -p bin
javac -encoding UTF-8 -d bin $(find src -name '*.java')
java -cp bin dbms.Main
```

Каталог `db_data` создаётся автоматически. Не удаляйте его, если нужно сохранить ранее введённые данные. Для чистого демонстрационного запуска предварительно сохраните резервную копию и очистите `db_data`.

## 7. Демонстрационный сценарий

Вводить команды в консоли программы по одной:

```sql
CREATE TABLE categories (id INT PRIMARY KEY, title STRING);
CREATE TABLE products (id INT PRIMARY KEY, name STRING, category_id INT REFERENCES categories(id), price DOUBLE, active BOOLEAN, created DATE);
INSERT INTO categories VALUES (1, 'Электроника');
INSERT INTO products VALUES (1, 'Телефон', 1, 25000.0, TRUE, '2026-12-13');
SELECT * FROM categories;
SELECT id, name, price FROM products WHERE price > 20000;
UPDATE products SET price = 30000.0 WHERE id = 1;
CREATE INDEX idx_products_price ON products (price);
SELECT * FROM products WHERE price >= 25000.0;
DELETE FROM products WHERE id = 1;
DROP TABLE products;
DROP TABLE categories;
```

Проверка ограничений (эти команды должны завершиться сообщением об ошибке):

```sql
INSERT INTO products VALUES (2, 'Планшет', 999, 15000.0, TRUE, '2026-12-13');
DELETE FROM categories WHERE id = 1;
```

Для проверки сохранения: создать таблицы и записи, ввести `exit`, запустить программу снова и выполнить `SELECT`. Для проверки индекса: создать индекс и выполнить `SELECT` с условием по индексированному столбцу.

## 8. Тестирование производительности

Запуск:

```text
BENCHMARK 100000
```

Команда сравнивает поиск значения полным просмотром и по индексу на временной таблице `bench`, повторяя измерение пять раз. В отчёт необходимо перенести фактические числа, полученные на компьютере, где выполняется защита. Время зависит от процессора, JVM, фоновой нагрузки и размера набора данных; поэтому фиксированные миллисекунды заранее не указываются.

Для корректного сравнения следует выполнить тест несколько раз, записать все результаты и сравнить среднее время. Следует помнить, что тест демонстрирует поиск точного значения по `TreeMap`, а не универсальное ускорение всех SQL-запросов.

## 9. Javadoc

Генерация HTML-документации:

```bash
javadoc -encoding UTF-8 -charset UTF-8 -d docs -sourcepath src $(find src -name '*.java')
```


## 11. Вывод

Разработана учебная файловая мини-СУБД на Java. Реализованы сериализация таблиц, загрузка при старте, консольный интерфейс, базовые команды SQL, первичные и внешние ключи, проверка ссылочной целостности, индексация на основе `TreeMap` и тест сравнения поиска с индексом и без него. Поддерживается ограниченное подмножество SQL; ограничения перечислены в разделе 4.


