package ua.lpnu.kzp;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Універсальний експортер: записує у CSV поля з {@link CsvColumn} будь-якого
 * плоского класу. Не знає жодного конкретного домену — усе, що йому потрібно,
 * він отримує рефлексією з переданого класу.
 */
public final class CsvExporter {

    /* Забороняє створення екземплярів статичного експортера. */
    private CsvExporter() {
    }

    /**
     * Записує анотовані поля записів у UTF-8 CSV. Наявний файл перезаписується.
     *
     * @param <T>     тип записів
     * @param path    шлях до CSV-файла
     * @param type    клас записів (потрібен для заголовка навіть без записів)
     * @param records записи для експорту
     * @throws DataStorageException якщо клас не має CSV-полів, поле неможливо
     *                              прочитати або файл неможливо записати
     */
    public static <T> void write(Path path, Class<T> type, List<? extends T> records)
            throws DataStorageException {
        Objects.requireNonNull(path, "Шлях не може бути null");
        Objects.requireNonNull(records, "Записи не можуть бути null");
        List<Field> fields = annotatedFields(type);
        String nl = System.lineSeparator();
        StringBuilder csv = new StringBuilder(fields.stream()
                .map(field -> escape(field.getAnnotation(CsvColumn.class).value()))
                .collect(Collectors.joining(",")))
                .append(nl);
        for (T record : records) {
            if (record == null) {
                throw new DataStorageException("Список містить null-запис");
            }
            List<String> values = new ArrayList<>();
            for (Field field : fields) {
                try {
                    values.add(escape(field.get(record)));
                } catch (IllegalAccessException exception) {
                    throw new DataStorageException(
                            "Не вдалося прочитати поле " + field.getName(), exception);
                }
            }
            csv.append(String.join(",", values)).append(nl);
        }
        try {
            Path parent = path.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(path, csv.toString(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE);
        } catch (IOException exception) {
            throw new DataStorageException("Не вдалося записати CSV: " + path, exception);
        }
    }

    /**
     * Повертає назви стовпців класу в тому самому порядку, що й у файлі.
     *
     * @param type клас записів
     * @return незмінний список заголовків
     * @throws DataStorageException якщо клас не має CSV-полів або поле недоступне
     */
    public static List<String> header(Class<?> type) throws DataStorageException {
        return annotatedFields(type).stream()
                .map(field -> field.getAnnotation(CsvColumn.class).value())
                .toList();
    }

    /* Повертає анотовані поля класу та його предків, відсортовані за Java-іменем. */
    private static List<Field> annotatedFields(Class<?> type) throws DataStorageException {
        Objects.requireNonNull(type, "Тип не може бути null");
        List<Field> fields = new ArrayList<>();
        for (Class<?> current = type;
                current != null && current != Object.class;
                current = current.getSuperclass()) {
            fields.addAll(Arrays.stream(current.getDeclaredFields())
                    .filter(field -> field.isAnnotationPresent(CsvColumn.class))
                    .toList());
        }
        if (fields.isEmpty()) {
            throw new DataStorageException("Клас " + type.getSimpleName() + " не має CSV-полів");
        }
        // Анотація задає текст заголовка, а порядок не залежить від JVM.
        fields.sort(Comparator.comparing(Field::getName));
        for (Field field : fields) {
            if (!field.trySetAccessible()) {
                throw new DataStorageException("Немає доступу до поля " + field.getName());
            }
        }
        return List.copyOf(fields);
    }

    /**
     * Екранує значення за правилами CSV: поле з комою, лапкою або перенесенням
     * рядка береться в лапки, а лапка всередині подвоюється. {@code null} дає порожнє поле.
     *
     * @param value значення
     * @return текст для CSV
     */
    static String escape(Object value) {
        String text = Objects.toString(value, "");
        boolean needsQuotes = text.contains(",") || text.contains("\"")
                || text.contains("\r") || text.contains("\n");
        return needsQuotes ? "\"" + text.replace("\"", "\"\"") + "\"" : text;
    }
}
