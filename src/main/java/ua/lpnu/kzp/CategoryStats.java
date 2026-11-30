package ua.lpnu.kzp;

import java.util.Collection;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;

/**
 * Незмінні підсумки поліморфної моделі: кількість унікальних треків,
 * сумарна чиста тривалість та кількість треків кожної категорії.
 *
 * <p>Це композиція (has-a): клас МІСТИТЬ мапу, а не успадковує її,
 * тому назовні не відкриваються методи put/remove.</p>
 */
public final class CategoryStats {
    private final int uniqueCount;
    private final long netDurationSec;
    private final Map<TrackKind, Integer> countByKind;

    /* Створюється лише через фабрику of(...). */
    private CategoryStats(int uniqueCount, long netDurationSec, Map<TrackKind, Integer> countByKind) {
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
        long net = 0;
        Map<TrackKind, Integer> byKind = new EnumMap<>(TrackKind.class);
        for (Track t : tracks) {
            net += t.netDurationSec();                     // поліморфний виклик
            byKind.merge(t.getKind(), 1, Integer::sum);    // enum як ключ
        }
        // HashSet використовує equals/hashCode: дублікати рахуються один раз.
        return new CategoryStats(new HashSet<>(tracks).size(), net, byKind);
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
        return countByKind.getOrDefault(kind, 0);
    }
}