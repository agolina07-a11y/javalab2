package dbms.parser;

/** Основной класс компонента Statement проекта файловой мини-СУБД. */
public abstract class Statement {
/** Выполняет операцию компонента; параметры и результат определяются сигнатурой метода. */
    public abstract String getType();
}
