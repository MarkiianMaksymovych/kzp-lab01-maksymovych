package ua.lpnu.kzp;

/**
 * Повідомляє про помилку зберігання даних: формат CSV, хибне значення,
 * файлова система або рефлексія. Першопричина зберігається в {@link #getCause()}.
 */
public class DataStorageException extends Exception {
    private static final long serialVersionUID = 1L;

    /**
     * Створює виняток із повідомленням.
     *
     * @param message опис операції, яка не вдалася
     */
    public DataStorageException(String message) {
        super(message);
    }

    /**
     * Створює виняток із повідомленням і першопричиною.
     *
     * @param message опис операції, яка не вдалася
     * @param cause   початкова технічна помилка
     */
    public DataStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
