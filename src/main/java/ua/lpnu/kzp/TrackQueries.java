package ua.lpnu.kzp;

import java.util.Comparator;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Чисті потокові запити до колекції треків (ЛР4, варіант 13).
 *
 * <p>Кожен метод створює новий потік зі списку, не змінює вхідну колекцію
 * й повертає один результат. Підтипи {@link Track} обробляються через
 * спільний тип, без перевірок {@code instanceof}.</p>
 */
public final class TrackQueries {

    /** Поріг фільтра за варіантом: тривалість строго більша за 180 с. */
    public static final int LONG_TRACK_THRESHOLD_SEC = 180;

    /** N у запиті top-N за домовленістю курсу. */
    public static final int TOP_N = 5;

    /** Тривалість за спаданням, за однакової тривалості — назва за абеткою. */
    private static final Comparator<Track> BY_DURATION_DESC_THEN_TITLE =
            Comparator.comparingInt(Track::getDurationSec)
                    .reversed()
                    .thenComparing(Track::getTitle);

    /* Забороняє створення екземплярів класу статичних запитів. */
    private TrackQueries() {
    }

    /**
     * Запит 1 (filter): треки, довші за заданий поріг.
     *
     * @param tracks      треки
     * @param thresholdSec поріг, с; трек рівно на порозі не потрапляє в результат
     * @return незмінний список треків у початковому порядку
     */
    public static List<Track> longerThan(List<Track> tracks, int thresholdSec) {
        return streamOf(tracks)
                .filter(track -> track.getDurationSec() > thresholdSec)
                .toList();
    }

    /**
     * Запит 2 (map): унікальні назви треків за абеткою.
     *
     * @param tracks треки
     * @return незмінний список назв
     */
    public static List<String> titles(List<Track> tracks) {
        return streamOf(tracks)
                .map(Track::getTitle)
                .distinct()
                .sorted()
                .toList();
    }

    /**
     * Запит 3 (groupingBy): сумарна тривалість за виконавцем.
     *
     * @param tracks треки
     * @return карта «виконавець → сума тривалостей, с», ключі за абеткою
     */
    public static Map<String, Integer> durationByArtist(List<Track> tracks) {
        return streamOf(tracks)
                .collect(Collectors.groupingBy(
                        Track::getArtist,
                        TreeMap::new,
                        Collectors.summingInt(Track::getDurationSec)));
    }

    /**
     * Запит 4 (summarizingInt): статистика тривалості.
     * Для порожнього входу кількість і сума дорівнюють 0, а мінімум і
     * максимум мають службові значення, тому звіт перевіряє {@code getCount()}.
     *
     * @param tracks треки
     * @return кількість, сума, мінімум, максимум, середнє
     */
    public static IntSummaryStatistics durationStatistics(List<Track> tracks) {
        return streamOf(tracks)
                .collect(Collectors.summarizingInt(Track::getDurationSec));
    }

    /**
     * Запит 5 (sorted + limit): перші N треків за тривалістю спаданням,
     * потім за назвою.
     *
     * @param tracks треки
     * @param n      кількість; 0 дає порожній список, завелике N — усі треки
     * @return незмінний список не більше ніж із N треків
     * @throws IllegalArgumentException якщо N від'ємне
     */
    public static List<Track> topByDuration(List<Track> tracks, int n) {
        if (n < 0) {
            throw new IllegalArgumentException("N не може бути від'ємним");
        }
        return streamOf(tracks)
                .sorted(BY_DURATION_DESC_THEN_TITLE)
                .limit(n)
                .toList();
    }

    /**
     * Пошук (Optional): перший трек із заданою назвою в початковому порядку.
     *
     * @param tracks треки
     * @param title  назва для пошуку
     * @return знайдений трек або {@link Optional#empty()}
     * @throws NullPointerException якщо назва дорівнює null
     */
    public static Optional<Track> findByTitle(List<Track> tracks, String title) {
        Objects.requireNonNull(title, "назва не може бути null");
        return streamOf(tracks)
                .filter(track -> track.getTitle().equals(title))
                .findFirst();
    }

    /**
     * Найдовший трек; за однакової тривалості — перший у початковому порядку
     * (так само, як у цикловій реалізації ЛР1–ЛР3).
     *
     * @param tracks треки
     * @return найдовший трек або {@link Optional#empty()} для порожнього входу
     */
    public static Optional<Track> longest(List<Track> tracks) {
        return streamOf(tracks)
                .max(Comparator.comparingInt(Track::getDurationSec));
    }

    /* Перевіряє список і повертає його як потік спільного типу. */
    private static Stream<Track> streamOf(List<Track> tracks) {
        return Objects.requireNonNull(tracks, "список не може бути null").stream();
    }
}
