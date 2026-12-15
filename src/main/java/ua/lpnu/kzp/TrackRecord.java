package ua.lpnu.kzp;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Плоский запис треку для CSV (ЛР5, варіант 13).
 *
 * <p>Порядок стовпців задає сортування Java-імен полів:
 * album, durationSeconds, genre, performer, title. Назви стовпців беруться
 * з {@link CsvColumn}. Ключ для демонстрації відновлення — performer + title.</p>
 */
public final class TrackRecord {
    /** Кількість CSV-полів у записі. */
    public static final int FIELD_COUNT = 5;

    @CsvColumn("виконавець")
    private final String performer;

    @CsvColumn("назва")
    private final String title;

    @CsvColumn("альбом")
    private final String album;

    @CsvColumn("тривалість")
    private final int durationSeconds;

    @CsvColumn("жанр")
    private final TrackGenre genre;

    /**
     * Створює перевірений запис.
     *
     * @param performer       виконавець, не порожній
     * @param title           назва, не порожня
     * @param album           альбом, не порожній
     * @param durationSeconds тривалість, с, більша за 0
     * @param genre           жанр, не null
     * @throws IllegalArgumentException якщо дані порушують інваріанти
     */
    public TrackRecord(String performer, String title, String album,
                       int durationSeconds, TrackGenre genre) {
        this.performer = requireText(performer, "виконавець");
        this.title = requireText(title, "назва");
        this.album = requireText(album, "альбом");
        this.durationSeconds = requirePositive(durationSeconds);
        this.genre = requireGenre(genre);
    }

    /**
     * Перетворює трек моделі ЛР1–ЛР4 на запис для CSV.
     *
     * @param track трек будь-якого підтипу
     * @return запис
     * @throws DataStorageException якщо жанр треку не входить до {@link TrackGenre}
     */
    public static TrackRecord from(Track track) throws DataStorageException {
        Objects.requireNonNull(track, "трек не може бути null");
        try {
            return new TrackRecord(track.getArtist(), track.getTitle(), track.getAlbum(),
                    track.getDurationSec(), TrackGenre.fromLabel(track.getGenre()));
        } catch (IllegalArgumentException exception) {
            throw new DataStorageException(
                    "Трек «" + track.displayName() + "» неможливо зберегти", exception);
        }
    }

    /**
     * Створює запис з одного CSV-рядка.
     *
     * @param line CSV-рядок у порядку стовпців експорту
     * @return запис
     * @throws DataStorageException якщо формат або значення хибні
     */
    public static TrackRecord fromCsv(String line) throws DataStorageException {
        return fromFields(CsvParser.parse(line));
    }

    /**
     * Створює запис із уже розібраних CSV-полів у порядку
     * альбом, тривалість, жанр, виконавець, назва.
     *
     * @param fields значення полів
     * @return запис
     * @throws DataStorageException якщо кількість полів хибна, число або жанр некоректні
     */
    public static TrackRecord fromFields(List<String> fields) throws DataStorageException {
        Objects.requireNonNull(fields, "поля не можуть бути null");
        if (fields.size() != FIELD_COUNT) {
            throw new DataStorageException(
                    "Очікується " + FIELD_COUNT + " полів CSV, знайдено " + fields.size());
        }
        try {
            return new TrackRecord(
                    fields.get(3),
                    fields.get(4),
                    fields.get(0),
                    Integer.parseInt(fields.get(1)),
                    TrackGenre.fromLabel(fields.get(2)));
        } catch (IllegalArgumentException exception) {
            throw new DataStorageException("Некоректний CSV-запис треку", exception);
        }
    }

    /**
     * Читає CSV-файл повністю (UTF-8) і відновлює записи.
     * Порожній файл і файл лише із заголовком дають порожній список.
     *
     * @param path шлях до файла
     * @return незмінний список записів у порядку файла
     * @throws DataStorageException якщо файл не читається, заголовок чужий або рядок хибний
     */
    public static List<TrackRecord> readAll(Path path) throws DataStorageException {
        Objects.requireNonNull(path, "Шлях не може бути null");
        String text;
        try {
            text = Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new DataStorageException("Не вдалося прочитати CSV: " + path, exception);
        }
        List<List<String>> rows = CsvParser.parseDocument(text);
        if (rows.isEmpty()) {
            return List.of();
        }
        List<String> expected = CsvExporter.header(TrackRecord.class);
        if (!rows.get(0).equals(expected)) {
            throw new DataStorageException(
                    "Неочікуваний заголовок CSV: " + rows.get(0) + ", потрібно " + expected);
        }
        List<TrackRecord> records = new ArrayList<>();
        for (int index = 1; index < rows.size(); index++) {
            try {
                records.add(fromFields(rows.get(index)));
            } catch (DataStorageException exception) {
                throw new DataStorageException("CSV-запис " + (index + 1) + ": "
                        + exception.getMessage(), exception);
            }
        }
        return List.copyOf(records);
    }

    /* Перевіряє, що текст не null і не порожній. */
    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("поле «" + name + "» не може бути порожнім");
        }
        return value;
    }

    /* Перевіряє, що тривалість додатна. */
    private static int requirePositive(int value) {
        if (value <= 0) {
            throw new IllegalArgumentException("тривалість має бути додатною");
        }
        return value;
    }

    /* Перевіряє, що жанр задано. */
    private static TrackGenre requireGenre(TrackGenre value) {
        if (value == null) {
            throw new IllegalArgumentException("жанр не може бути null");
        }
        return value;
    }

    /** @return виконавець */
    public String performer() {
        return performer;
    }

    /** @return назва */
    public String title() {
        return title;
    }

    /** @return альбом */
    public String album() {
        return album;
    }

    /** @return тривалість, с */
    public int durationSeconds() {
        return durationSeconds;
    }

    /** @return жанр */
    public TrackGenre genre() {
        return genre;
    }

    /**
     * Перевіряє, чи збігається ключ round-trip: виконавець + назва.
     *
     * @param performerKey виконавець
     * @param titleKey     назва
     * @return true, якщо ключ збігається
     */
    public boolean hasKey(String performerKey, String titleKey) {
        return performer.equals(performerKey) && title.equals(titleKey);
    }

    /**
     * Порівнює записи за всіма полями (потрібно для доказу round-trip).
     *
     * @param other інший об'єкт
     * @return true, якщо всі поля рівні
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof TrackRecord record)) {
            return false;
        }
        return durationSeconds == record.durationSeconds
                && performer.equals(record.performer)
                && title.equals(record.title)
                && album.equals(record.album)
                && genre == record.genre;
    }

    /**
     * Повертає хеш-код, узгоджений із {@link #equals(Object)}.
     *
     * @return хеш-код
     */
    @Override
    public int hashCode() {
        return Objects.hash(performer, title, album, durationSeconds, genre);
    }

    /**
     * Формує текстове подання, наприклад {@code Скрябін – Кохана (Тихий океан), 215 с, рок}.
     *
     * @return текстове подання
     */
    @Override
    public String toString() {
        return performer + " – " + title + " (" + album + "), " + durationSeconds + " с, " + genre;
    }
}
