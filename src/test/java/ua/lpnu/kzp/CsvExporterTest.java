package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Тести анотації @CsvColumn і універсального експортера на сторонніх класах. */
class CsvExporterTest {

    @TempDir
    Path temporaryDirectory;

    /** Сторонній клас: експортер про нього нічого не знає. */
    static class Sample {
        @CsvColumn("b-стовпець")
        private final int beta;
        @CsvColumn("a-стовпець")
        private final String alpha;
        private final String notExported = "приховано";

        Sample(String alpha, int beta) {
            this.alpha = alpha;
            this.beta = beta;
        }
    }

    /** Підклас: поля предка теж експортуються. */
    static final class ChildSample extends Sample {
        @CsvColumn("c-стовпець")
        private final double gamma;

        ChildSample(String alpha, int beta, double gamma) {
            super(alpha, beta);
            this.gamma = gamma;
        }
    }

    /** Клас без анотованих полів. */
    static final class NoColumns {
        private final int value = 1;
    }

    // ---------- анотація ----------

    /* @CsvColumn доступна під час виконання й лише для полів. */
    @Test
    void annotationHasRuntimeRetentionAndFieldTarget() {
        assertEquals(RetentionPolicy.RUNTIME, CsvColumn.class.getAnnotation(Retention.class).value());
        assertEquals(List.of(ElementType.FIELD),
                Arrays.asList(CsvColumn.class.getAnnotation(Target.class).value()));
    }

    // ---------- експортер ----------

    /* Експортер працює зі стороннім класом: заголовок і значення. */
    @Test
    void exportsArbitraryClass() throws Exception {
        Path path = temporaryDirectory.resolve("sample.csv");
        CsvExporter.write(path, Sample.class, List.of(new Sample("x", 1), new Sample("y", 2)));
        List<List<String>> rows = CsvParser.parseDocument(Files.readString(path, StandardCharsets.UTF_8));
        assertEquals(List.of(List.of("a-стовпець", "b-стовпець"), List.of("x", "1"), List.of("y", "2")), rows);
    }

    /* Поля предка теж потрапляють у CSV, порядок усе одно за іменем. */
    @Test
    void exportsInheritedFields() throws Exception {
        assertEquals(List.of("a-стовпець", "b-стовпець", "c-стовпець"), CsvExporter.header(ChildSample.class));
    }

    /* Порожній список дає файл лише із заголовком (клас передається окремо). */
    @Test
    void emptyListWritesHeaderOnly() throws Exception {
        Path path = temporaryDirectory.resolve("empty.csv");
        CsvExporter.write(path, Sample.class, List.of());
        assertEquals(List.of(List.of("a-стовпець", "b-стовпець")),
                CsvParser.parseDocument(Files.readString(path, StandardCharsets.UTF_8)));
    }

    /* Кома, лапка й перенесення рядка екрануються; null дає порожнє поле. */
    @Test
    void escapesSpecialCharacters() {
        assertEquals("просто", CsvExporter.escape("просто"));
        assertEquals("\"а, б\"", CsvExporter.escape("а, б"));
        assertEquals("\"він сказав \"\"так\"\"\"", CsvExporter.escape("він сказав \"так\""));
        assertEquals("\"рядок1\nрядок2\"", CsvExporter.escape("рядок1\nрядок2"));
        assertEquals("", CsvExporter.escape(null));
    }

    /* Клас без @CsvColumn — власний виняток із поясненням. */
    @Test
    void classWithoutColumnsFails() {
        DataStorageException exception = assertThrows(DataStorageException.class,
                () -> CsvExporter.write(temporaryDirectory.resolve("x.csv"), NoColumns.class, List.of()));
        assertTrue(exception.getMessage().contains("не має CSV-полів"));
        assertNull(exception.getCause());
    }

    /* Помилка файлової системи загортається з IOException як cause. */
    @Test
    void fileErrorKeepsIoExceptionCause() throws Exception {
        Path directory = temporaryDirectory.resolve("not-a-file");
        Files.createDirectory(directory);
        DataStorageException exception = assertThrows(DataStorageException.class,
                () -> CsvExporter.write(directory, Sample.class, List.of()));
        assertInstanceOf(IOException.class, exception.getCause());
    }

    /* Коротший повторний експорт повністю перезаписує файл (TRUNCATE_EXISTING). */
    @Test
    void secondExportTruncatesFile() throws Exception {
        Path path = temporaryDirectory.resolve("twice.csv");
        CsvExporter.write(path, Sample.class, List.of(new Sample("a", 1), new Sample("b", 2), new Sample("c", 3)));
        CsvExporter.write(path, Sample.class, List.of(new Sample("z", 9)));
        assertEquals(2, CsvParser.parseDocument(Files.readString(path, StandardCharsets.UTF_8)).size());
    }

    /* null-запис у списку відхиляється. */
    @Test
    void nullRecordIsRejected() {
        List<Sample> withNull = Arrays.asList(new Sample("a", 1), null);
        assertThrows(DataStorageException.class,
                () -> CsvExporter.write(temporaryDirectory.resolve("n.csv"), Sample.class, withNull));
    }

    /* Неанотоване поле не експортується. */
    @Test
    void notAnnotatedFieldIsSkipped() throws Exception {
        Field hidden = Sample.class.getDeclaredField("notExported");
        assertTrue(!hidden.isAnnotationPresent(CsvColumn.class));
        assertTrue(!CsvExporter.header(Sample.class).contains("notExported"));
    }
}
