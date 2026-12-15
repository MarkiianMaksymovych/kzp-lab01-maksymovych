package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Тести моделі TrackRecord: валідація, розбір CSV, рівність. */
class TrackRecordTest {

    private static TrackRecord kohana() {
        return new TrackRecord("Скрябін", "Кохана", "Тихий океан", 215, TrackGenre.ROCK);
    }

    /* Усі п'ять полів TrackRecord позначено @CsvColumn. */
    @Test
    void allFieldsAreAnnotated() {
        long annotated = Arrays.stream(TrackRecord.class.getDeclaredFields())
                .filter(field -> field.isAnnotationPresent(CsvColumn.class))
                .count();
        assertEquals(5, annotated);
    }

    /* Заголовок: порядок за Java-іменами полів, текст — з анотації. */
    @Test
    void headerIsSortedByFieldName() throws Exception {
        assertEquals(List.of("альбом", "тривалість", "жанр", "виконавець", "назва"),
                CsvExporter.header(TrackRecord.class));
    }

    /* Поля у порядку експорту: альбом, тривалість, жанр, виконавець, назва. */
    @Test
    void fromFieldsCreatesRecord() throws Exception {
        assertEquals(kohana(), TrackRecord.fromFields(List.of("Тихий океан", "215", "рок", "Скрябін", "Кохана")));
    }

    /* fromCsv розбирає рядок з комою в лапках. */
    @Test
    void fromCsvHandlesQuotedComma() throws Exception {
        TrackRecord record = TrackRecord.fromCsv("Альбом,201,рок,Гурт,\"Пісня, що має \"\"лапки\"\"\"");
        assertEquals("Пісня, що має \"лапки\"", record.title());
    }

    /* Хибна кількість полів — помилка формату без cause. */
    @Test
    void wrongFieldCountFails() {
        DataStorageException exception = assertThrows(DataStorageException.class,
                () -> TrackRecord.fromCsv("Тихий океан,215,рок"));
        assertTrue(exception.getMessage().contains("знайдено 3"));
        assertNull(exception.getCause());
    }

    /* Хибне число — cause NumberFormatException. */
    @Test
    void badNumberKeepsCause() {
        DataStorageException exception = assertThrows(DataStorageException.class,
                () -> TrackRecord.fromFields(List.of("Альбом", "хвилина", "рок", "Гурт", "Пісня")));
        assertInstanceOf(NumberFormatException.class, exception.getCause());
    }

    /* Невідомий жанр (enum) — cause IllegalArgumentException. */
    @Test
    void unknownGenreKeepsCause() {
        DataStorageException exception = assertThrows(DataStorageException.class,
                () -> TrackRecord.fromFields(List.of("Альбом", "200", "джаз", "Гурт", "Пісня")));
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("джаз"));
    }

    /* Порушення інваріанта моделі: конструктор кидає IllegalArgumentException. */
    @Test
    void modelValidation() {
        assertThrows(IllegalArgumentException.class,
                () -> new TrackRecord(" ", "Кохана", "Тихий океан", 215, TrackGenre.ROCK));
        assertThrows(IllegalArgumentException.class,
                () -> new TrackRecord("Скрябін", "Кохана", "Тихий океан", 0, TrackGenre.ROCK));
        assertThrows(IllegalArgumentException.class,
                () -> new TrackRecord("Скрябін", "Кохана", "Тихий океан", 215, null));
    }

    /* Рівність за всіма полями, хеш-код узгоджений. */
    @Test
    void equalsAndHashCode() {
        assertEquals(kohana(), kohana());
        assertEquals(kohana().hashCode(), kohana().hashCode());
        assertNotEquals(kohana(), new TrackRecord("Скрябін", "Кохана", "Live у Львові", 230, TrackGenre.ROCK));
    }

    /* Перетворення з моделі ЛР3: підтип не має значення, жанр перевіряється. */
    @Test
    void fromTrackConvertsAnySubtype() throws Exception {
        Track live = new LiveTrack("Океан Ельзи", "Без бою", "Live in Kyiv", 300, "рок", 25);
        TrackRecord record = TrackRecord.from(live);
        assertEquals(300, record.durationSeconds());
        assertEquals(TrackGenre.ROCK, record.genre());
        DataStorageException exception = assertThrows(DataStorageException.class,
                () -> TrackRecord.from(new StudioTrack("a", "t", "al", 100, "джаз")));
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
    }

    /* Ключ round-trip: виконавець + назва. */
    @Test
    void keyMatchesPerformerAndTitle() {
        assertTrue(kohana().hasKey("Скрябін", "Кохана"));
        assertTrue(!kohana().hasKey("Скрябін", "Мовчати"));
    }
}
