package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Тести п'яти Stream-запитів, Optional-пошуку та крайових випадків (ЛР4). */
class TrackQueriesTest {

    /* Контрольний набір: 8 коректних треків із data/input.csv у тому самому порядку. */
    private final List<Track> tracks = List.of(
            new StudioTrack("Океан Ельзи", "Відпусти", "Земля", 243, "рок"),
            new StudioTrack("Скрябін", "Кохана", "Тихий океан", 215, "рок"),
            new StudioTrack("ONUKA", "Вселенная", "ONUKA", 218, "електроніка"),
            new LiveTrack("Океан Ельзи", "Без бою", "Live in Kyiv", 300, "рок", 25),
            new StudioTrack("Скрябін", "Кохана", "Тихий океан", 215, "рок"),
            new StudioTrack("KAZKA", "Плакала", "NIRVANA", 218, "поп"),
            new StudioTrack("Jamala", "1944", "1944", 180, "поп"),
            new LiveTrack("Скрябін", "Кохана", "Live у Львові", 230, "рок", 15));

    // ---------- 1. filter ----------

    /* Трек рівно 180 с не проходить фільтр, решта 7 проходять. */
    @Test
    void filterExcludesTrackExactlyOnThreshold() {
        List<Track> result = TrackQueries.longerThan(tracks, 180);
        assertEquals(7, result.size());
        assertTrue(result.stream().noneMatch(t -> t.getDurationSec() == 180));
    }

    /* Трек 181 с проходить фільтр (значення одразу після порога). */
    @Test
    void filterIncludesTrackJustAboveThreshold() {
        List<Track> one = List.of(new StudioTrack("a", "t", "al", 181, "рок"));
        assertEquals(1, TrackQueries.longerThan(one, 180).size());
    }

    // ---------- 2. map ----------

    /* Назви унікальні й за абеткою; дубльована «Кохана» одна. */
    @Test
    void titlesAreDistinctAndSorted() {
        assertEquals(List.of("1944", "Без бою", "Вселенная", "Відпусти", "Кохана", "Плакала"),
                TrackQueries.titles(tracks));
    }

    // ---------- 3. groupingBy ----------

    /* Сума тривалостей за виконавцем, ключі за абеткою. */
    @Test
    void groupsDurationByArtist() {
        Map<String, Integer> result = TrackQueries.durationByArtist(tracks);
        assertEquals(List.of("Jamala", "KAZKA", "ONUKA", "Океан Ельзи", "Скрябін"),
                List.copyOf(result.keySet()));
        assertEquals(543, result.get("Океан Ельзи"));
        assertEquals(660, result.get("Скрябін"));
        assertEquals(180, result.get("Jamala"));
    }

    // ---------- 4. summarizingInt ----------

    /* Статистика тривалості на контрольному наборі. */
    @Test
    void statisticsOnControlSet() {
        IntSummaryStatistics s = TrackQueries.durationStatistics(tracks);
        assertEquals(8, s.getCount());
        assertEquals(1819, s.getSum());
        assertEquals(180, s.getMin());
        assertEquals(300, s.getMax());
        assertEquals(227.375, s.getAverage(), 1e-9);
    }

    /* Stream-статистика збігається з цикловою реалізацією попередніх робіт. */
    @Test
    void statisticsMatchLegacyLoop() {
        long total = 0;
        Track longest = null;
        for (Track t : tracks) {
            total += t.getDurationSec();
            if (longest == null || t.getDurationSec() > longest.getDurationSec()) {
                longest = t;
            }
        }
        assertEquals(total, TrackQueries.durationStatistics(tracks).getSum());
        assertEquals(Optional.of(longest), TrackQueries.longest(tracks));
    }

    // ---------- 5. sorted + limit ----------

    /* Топ-5: тривалість спаданням, за рівності (218) — назва за абеткою. */
    @Test
    void topFiveByDurationThenTitle() {
        List<String> titles = TrackQueries.topByDuration(tracks, 5).stream()
                .map(Track::getTitle)
                .toList();
        assertEquals(List.of("Без бою", "Відпусти", "Кохана", "Вселенная", "Плакала"), titles);
    }

    /* N = 0 дає порожній список, завелике N — усі 8 треків. */
    @Test
    void topHandlesZeroAndTooLargeN() {
        assertTrue(TrackQueries.topByDuration(tracks, 0).isEmpty());
        assertEquals(8, TrackQueries.topByDuration(tracks, 100).size());
    }

    /* Від'ємне N відхиляється. */
    @Test
    void topRejectsNegativeN() {
        assertThrows(IllegalArgumentException.class, () -> TrackQueries.topByDuration(tracks, -1));
    }

    // ---------- Optional ----------

    /* За дубльованим ключем повертається перший запис у початковому порядку. */
    @Test
    void findReturnsFirstOfDuplicates() {
        Optional<Track> found = TrackQueries.findByTitle(tracks, "Кохана");
        assertTrue(found.isPresent());
        assertEquals("Тихий океан", found.get().getAlbum());
        assertInstanceOf(StudioTrack.class, found.get());
    }

    /* Відсутня назва дає Optional.empty(). */
    @Test
    void findReturnsEmptyForMissingTitle() {
        assertTrue(TrackQueries.findByTitle(tracks, "Стефанія").isEmpty());
    }

    /* null замість назви відхиляється. */
    @Test
    void findRejectsNullTitle() {
        assertThrows(NullPointerException.class, () -> TrackQueries.findByTitle(tracks, null));
    }

    // ---------- порожній вхід і мутація ----------

    /* Усі запити коректно працюють на порожньому списку. */
    @Test
    void handlesEmptyInput() {
        List<Track> empty = List.of();
        assertTrue(TrackQueries.longerThan(empty, 180).isEmpty());
        assertTrue(TrackQueries.titles(empty).isEmpty());
        assertTrue(TrackQueries.durationByArtist(empty).isEmpty());
        assertEquals(0, TrackQueries.durationStatistics(empty).getCount());
        assertEquals(0, TrackQueries.durationStatistics(empty).getSum());
        assertTrue(TrackQueries.topByDuration(empty, 5).isEmpty());
        assertTrue(TrackQueries.findByTitle(empty, "Кохана").isEmpty());
        assertTrue(TrackQueries.longest(empty).isEmpty());
    }

    /* Запити не змінюють склад і порядок вхідної колекції. */
    @Test
    void queriesDoNotMutateInput() {
        List<Track> source = new ArrayList<>(tracks);
        List<Track> before = List.copyOf(source);
        TrackQueries.longerThan(source, 180);
        TrackQueries.titles(source);
        TrackQueries.durationByArtist(source);
        TrackQueries.durationStatistics(source);
        TrackQueries.topByDuration(source, 5);
        TrackQueries.findByTitle(source, "Кохана");
        assertEquals(before, source);
        for (int i = 0; i < before.size(); i++) {
            assertTrue(before.get(i) == source.get(i));
        }
    }

    /* null замість списку відхиляється. */
    @Test
    void rejectsNullList() {
        assertThrows(NullPointerException.class, () -> TrackQueries.titles(null));
    }

    /* Результати запитів незмінні (toList()). */
    @Test
    void resultsAreUnmodifiable() {
        List<Track> result = TrackQueries.longerThan(tracks, 180);
        assertThrows(UnsupportedOperationException.class, () -> result.add(tracks.get(0)));
        assertFalse(result.isEmpty());
    }
}
