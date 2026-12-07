package ua.lpnu.kzp;

import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Незмінні підсумки поліморфної моделі: кількість унікальних треків,
 * сумарна чиста тривалість та кількість треків кожної категорії.
 *
 * <p>ЛР4: обчислення переписано з циклу на Stream API.
 * Це композиція (has-a): клас містить мапу, а не успадковує її.</p>
 */
public final class CategoryStats {
    private final int uniqueCount;
    private final long netDurationSec;
    private final Map<TrackKind, Long> countByKind;

    /* Створюється лише через фабрику of(...). */
    private CategoryStats(int uniqueCount, long netDurationSec, Map<TrackKind, Long> countByKind) {
        this.uniqueCount = uniqueCount;
        this.netDurationSec = netDurationSec;
        this.countByKind = new EnumMap<>(countByKind);
    }

    /**
     * Обчислює підсумки для колекції треків спільного типу.
     * Метод не знає конкретних підтипів і не містить if/switch за типом.
     *
     * @param tracks коректні треки
     * @return підсумки
     */
    public static CategoryStats of(Collection<? extends Track> tracks) {
        long net = tracks.stream()
                .mapToLong(Track::netDurationSec)            // поліморфний виклик
                .sum();
        Map<TrackKind, Long> byKind = tracks.stream()
                .collect(Collectors.groupingBy(
                        Track::getKind,
                        () -> new EnumMap<>(TrackKind.class),
                        Collectors.counting()));
        // distinct використовує equals/hashCode: дублікати рахуються один раз.
        int unique = Math.toIntExact(tracks.stream().distinct().count());
        return new CategoryStats(unique, net, byKind);
    }

    /** @return кількість унікальних треків */
    public int uniqueCount() {
        return uniqueCount;
    }

    /** @return сума чистих тривалостей, с */
    public long netDurationSec() {
        return netDurationSec;
    }

    /**
     * Повертає кількість треків заданої категорії.
     *
     * @param kind категорія
     * @return кількість треків (0, якщо таких немає)
     */
    public int count(TrackKind kind) {
        return Math.toIntExact(countByKind.getOrDefault(kind, 0L));
    }
}
