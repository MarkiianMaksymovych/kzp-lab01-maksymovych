package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Тести round-trip «об'єкт → CSV → об'єкт» і помилок читання файла. */
class RoundTripTest {

    @TempDir
    Path temporaryDirectory;

    /* Шість записів: звичайні, з комою, з лапками, з перенесенням рядка. */
    private static List<TrackRecord> sample() {
        return List.of(
                new TrackRecord("Океан Ельзи", "Відпусти", "Земля", 243, TrackGenre.ROCK),
                new TrackRecord("Скрябін", "Кохана", "Тихий океан", 215, TrackGenre.ROCK),
                new TrackRecord("ONUKA", "Вселенная", "ONUKA", 218, TrackGenre.ELECTRONIC),
                new TrackRecord("Гурт «Перевірка»", "Пісня, що має \"лапки\"", "Тестовий альбом", 201, TrackGenre.ROCK),
                new TrackRecord("Jamala", "1944", "1944", 180, TrackGenre.POP),
                new TrackRecord("Гурт «Перевірка»", "Перший рядок\nДругий рядок", "Тестовий альбом", 190, TrackGenre.FOLK));
    }

    /* Записані й прочитані списки рівні за equals, порядок збережено. */
    @Test
    void roundTripPreservesAllRecords() throws Exception {
        Path path = temporaryDirectory.resolve("tracks.csv");
        CsvExporter.write(path, TrackRecord.class, sample());
        assertEquals(sample(), TrackRecord.readAll(path));
    }

    /* 7 CSV-записів (заголовок + 6), але 8 фізичних рядків через multiline-поле. */
    @Test
    void countsPhysicalLinesAndRecords() throws Exception {
        Path path = temporaryDirectory.resolve("tracks.csv");
        CsvExporter.write(path, TrackRecord.class, sample());
        String csv = Files.readString(path, StandardCharsets.UTF_8);
        assertEquals(7, CsvParser.parseDocument(csv).size());
        assertEquals(8, csv.lines().count());
        assertTrue(csv.contains("\"Пісня, що має \"\"лапки\"\"\""));
    }

    /* Відновлення за ключем виконавець + назва через Repository.find. */
    @Test
    void restoresByKey() throws Exception {
        Path path = temporaryDirectory.resolve("tracks.csv");
        CsvExporter.write(path, TrackRecord.class, sample());
        Repository<TrackRecord> repository = new Repository<>();
        TrackRecord.readAll(path).forEach(repository::add);
        List<TrackRecord> found = repository.find(r -> r.hasKey("Скрябін", "Кохана"));
        assertEquals(List.of(sample().get(1)), found);
    }

    /* Файл лише із заголовком і порожній файл — порожній список. */
    @Test
    void headerOnlyAndEmptyFileGiveEmptyList() throws Exception {
        Path headerOnly = temporaryDirectory.resolve("header.csv");
        CsvExporter.write(headerOnly, TrackRecord.class, List.of());
        assertEquals(List.of(), TrackRecord.readAll(headerOnly));
        Path empty = temporaryDirectory.resolve("empty.csv");
        Files.writeString(empty, "", StandardCharsets.UTF_8);
        assertEquals(List.of(), TrackRecord.readAll(empty));
    }

    /* Пошкоджений рядок: повідомлення з номером запису, cause — початкова помилка. */
    @Test
    void brokenRowReportsRecordNumberAndCause() throws Exception {
        Path path = temporaryDirectory.resolve("broken.csv");
        Files.writeString(path, "альбом,тривалість,жанр,виконавець,назва\nЗемля,243,рок,Океан Ельзи,Відпусти\n"
                + "Шум,-200,електроніка,Go_A,Шум\n", StandardCharsets.UTF_8);
        DataStorageException exception = assertThrows(DataStorageException.class,
                () -> TrackRecord.readAll(path));
        assertTrue(exception.getMessage().startsWith("CSV-запис 3"));
        assertInstanceOf(DataStorageException.class, exception.getCause());
        assertInstanceOf(IllegalArgumentException.class, exception.getCause().getCause());
    }

    /* Чужий заголовок відхиляється. */
    @Test
    void foreignHeaderFails() throws Exception {
        Path path = temporaryDirectory.resolve("foreign.csv");
        Files.writeString(path, "Код,Тип,Назва,Рік\nA-01,ART,Місто,1960\n", StandardCharsets.UTF_8);
        assertThrows(DataStorageException.class, () -> TrackRecord.readAll(path));
    }

    /* Відсутній файл: cause — NoSuchFileException. */
    @Test
    void missingFileKeepsCause() {
        DataStorageException exception = assertThrows(DataStorageException.class,
                () -> TrackRecord.readAll(temporaryDirectory.resolve("nope.csv")));
        assertInstanceOf(NoSuchFileException.class, exception.getCause());
    }

    /* Інтеграція: Main експортує треки з data/input.csv і round-trip дає «так». */
    @Test
    void mainExportBlockReportsRoundTrip() throws Exception {
        List<Track> tracks = Main.parse(List.of(
                "Скрябін;Кохана;Тихий океан;215;рок",
                "Гурт «Перевірка»;Пісня, що має \"лапки\";Тестовий альбом;201;рок",
                "Океан Ельзи;Без бою;Live in Kyiv;300;рок;25")).tracks();
        String block = Main.exportCsv(tracks, temporaryDirectory.resolve("out.csv"));
        assertTrue(block.contains("Round-trip: так"));
        assertTrue(block.contains("знайдено 1"));
    }
}
