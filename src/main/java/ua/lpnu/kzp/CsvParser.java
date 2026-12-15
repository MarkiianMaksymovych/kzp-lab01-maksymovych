package ua.lpnu.kzp;

import java.util.ArrayList;
import java.util.List;

/**
 * Розбирає CSV-документ машиною станів: розрізняє коми й перенесення рядка
 * всередині лапок (дані) і поза ними (роздільники).
 */
public final class CsvParser {

    /* Забороняє створення екземплярів статичного парсера. */
    private CsvParser() {
    }

    /**
     * Розбирає один CSV-запис.
     *
     * @param line текст одного запису (може містити перенесення в лапках)
     * @return значення полів
     * @throws DataStorageException якщо текст не є рівно одним записом або формат хибний
     */
    public static List<String> parse(String line) throws DataStorageException {
        List<List<String>> records = parseDocument(line);
        if (records.size() != 1) {
            throw new DataStorageException("Очікується один CSV-запис, знайдено " + records.size());
        }
        return records.get(0);
    }

    /**
     * Розбирає весь CSV-документ.
     *
     * @param text повний текст файла
     * @return список записів; кожен запис — список значень полів
     * @throws DataStorageException якщо текст null, лапки не закриті або після них зайвий символ
     */
    public static List<List<String>> parseDocument(String text) throws DataStorageException {
        if (text == null) {
            throw new DataStorageException("CSV-документ не може бути null");
        }
        List<List<String>> records = new ArrayList<>();
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        // quoted: поточне поле всередині лапок;
        // quoteClosed: лапки поля вже закриті, далі дозволені лише кома або кінець запису.
        boolean quoted = false;
        boolean quoteClosed = false;
        for (int index = 0; index < text.length(); index++) {
            char symbol = text.charAt(index);
            if (symbol == '"' && !quoted && !quoteClosed && current.length() == 0) {
                quoted = true;
            } else if (symbol == '"' && quoted
                    && index + 1 < text.length() && text.charAt(index + 1) == '"') {
                current.append('"');
                index++;
            } else if (symbol == '"' && quoted) {
                quoted = false;
                quoteClosed = true;
            } else if (symbol == ',' && !quoted) {
                fields.add(current.toString());
                current.setLength(0);
                quoteClosed = false;
            } else if ((symbol == '\r' || symbol == '\n') && !quoted) {
                fields.add(current.toString());
                records.add(List.copyOf(fields));
                fields = new ArrayList<>();
                current.setLength(0);
                quoteClosed = false;
                if (symbol == '\r' && index + 1 < text.length() && text.charAt(index + 1) == '\n') {
                    index++;
                }
            } else {
                if (quoteClosed) {
                    throw new DataStorageException(
                            "Символ після закритих CSV-лапок у позиції " + index);
                }
                current.append(symbol);
            }
        }
        if (quoted) {
            throw new DataStorageException("Незакриті CSV-лапки");
        }
        if (!fields.isEmpty() || current.length() > 0) {
            fields.add(current.toString());
            records.add(List.copyOf(fields));
        }
        return List.copyOf(records);
    }
}
