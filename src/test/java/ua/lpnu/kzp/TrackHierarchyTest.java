package ua.lpnu.kzp;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

/** Тести ієрархії Track → StudioTrack / LiveTrack, enum і рівності. */
class TrackHierarchyTest {

    private static StudioTrack studio() {
        return new StudioTrack("Скрябін", "Кохана", "Тихий океан", 215, "рок");
    }

    private static LiveTrack live(int applause) {
        return new LiveTrack("Океан Ельзи", "Без бою", "Live in Kyiv", 300, "рок", applause);
    }

    // ---------- базовий тип ----------

    /* Базовий тип відхиляє порожній спільний текст навіть для підтипу. */
    @Test
    void baseRejectsBlankArtist() {
        assertThrows(IllegalArgumentException.class,
                () -> new LiveTrack(" ", "t", "a", 100, "рок", 10));
    }

    /* Базовий тип відхиляє нульову тривалість (граничний випадок). */
    @Test
    void baseRejectsZeroDuration() {
        assertThrows(IllegalArgumentException.class,
                () -> new StudioTrack("a", "t", "al", 0, "рок"));
    }

    /* Базовий тип відхиляє null. */
    @Test
    void baseRejectsNull() {
        assertThrows(NullPointerException.class,
                () -> new StudioTrack(null, "t", "al", 10, "рок"));
    }

    // ---------- підтипи ----------

    /* Студійний трек приймає коректні поля й має категорію STUDIO. */
    @Test
    void studioTrackAcceptsValidFields() {
        StudioTrack t = studio();
        assertEquals("Скрябін", t.getArtist());
        assertEquals(215, t.getDurationSec());
        assertSame(TrackKind.STUDIO, t.getKind());
    }

    /* Концертний трек приймає коректні поля й має категорію LIVE. */
    @Test
    void liveTrackAcceptsValidFields() {
        LiveTrack t = live(25);
        assertEquals(25, t.getApplauseSec());
        assertSame(TrackKind.LIVE, t.getKind());
    }

    /* Граничні значення оплесків: 0 і durationSec - 1 допустимі. */
    @Test
    void liveTrackAcceptsBoundaryApplause() {
        assertEquals(300, live(0).netDurationSec());
        assertEquals(1, live(299).netDurationSec());
    }

    /* Концертний трек відхиляє від'ємні оплески. */
    @Test
    void liveTrackRejectsNegativeApplause() {
        assertThrows(IllegalArgumentException.class, () -> live(-1));
    }

    /* Концертний трек відхиляє оплески, не коротші за трек. */
    @Test
    void liveTrackRejectsApplauseNotShorterThanTrack() {
        assertThrows(IllegalArgumentException.class, () -> live(300));
    }

    // ---------- поліморфізм ----------

    /* Однаковий виклик через базовий тип дає різну поведінку. */
    @Test
    void netDurationIsPolymorphic() {
        Track s = new StudioTrack("a", "t", "al", 300, "рок");
        Track l = new LiveTrack("a", "t", "al", 300, "рок", 40);
        assertEquals(300, s.netDurationSec());
        assertEquals(260, l.netDurationSec());
        assertNotEquals(s.netDurationSec(), l.netDurationSec());
    }

    /* Підсумок по колекції спільного типу. */
    @Test
    void categoryStatsSumsPolymorphically() {
        List<Track> tracks = List.of(studio(), live(25), studio());
        CategoryStats c = CategoryStats.of(tracks);
        assertEquals(215 + 275 + 215, c.netDurationSec());
        assertEquals(2, c.count(TrackKind.STUDIO));
        assertEquals(1, c.count(TrackKind.LIVE));
        assertEquals(2, c.uniqueCount());
    }

    /* Порожня колекція дає нулі для всіх категорій. */
    @Test
    void categoryStatsForEmptyList() {
        CategoryStats c = CategoryStats.of(List.of());
        assertEquals(0, c.uniqueCount());
        assertEquals(0, c.netDurationSec());
        assertEquals(0, c.count(TrackKind.LIVE));
    }

    // ---------- fromCsv ----------

    /* 5 полів → студійний трек (сумісність із ЛР1–2). */
    @Test
    void fromCsvFiveFieldsCreatesStudio() {
        assertInstanceOf(StudioTrack.class, Track.fromCsv("Скрябін;Кохана;Тихий океан;215;рок"));
    }

    /* 6 полів → концертний трек. */
    @Test
    void fromCsvSixFieldsCreatesLive() {
        Track t = Track.fromCsv("Океан Ельзи;Без бою;Live in Kyiv;300;рок;25");
        assertInstanceOf(LiveTrack.class, t);
        assertEquals(275, t.netDurationSec());
    }

    /* Нечислові оплески відхиляються з окремим повідомленням. */
    @Test
    void fromCsvRejectsNonNumericApplause() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> Track.fromCsv("a;t;al;300;рок;багато"));
        assertEquals("оплески не є цілим числом", e.getMessage());
    }

    /* 7 полів — помилка з попереднім текстом повідомлення. */
    @Test
    void fromCsvRejectsSevenFields() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> Track.fromCsv("a;t;al;300;рок;1;2"));
        assertEquals("очікується 5 полів, знайдено 7", e.getMessage());
    }

    // ---------- enum ----------

    /* enum має рівно дві категорії з підписами. */
    @Test
    void enumHasLabels() {
        assertEquals(2, TrackKind.values().length);
        assertEquals("студійний", TrackKind.STUDIO.label());
        assertEquals("концертний", TrackKind.LIVE.label());
        assertSame(TrackKind.LIVE, TrackKind.valueOf("LIVE"));
    }

    // ---------- equals / hashCode ----------

    /* Рівні треки мають однаковий hashCode. */
    @Test
    void equalTracksHaveSameHashCode() {
        assertEquals(studio(), studio());
        assertEquals(studio().hashCode(), studio().hashCode());
    }

    /* HashSet не дублює логічно рівні треки. */
    @Test
    void hashSetKeepsOneEqualTrack() {
        Set<Track> set = new HashSet<>();
        set.add(studio());
        set.add(studio());
        assertEquals(1, set.size());
    }

    /* HashMap знаходить значення за рівним, але іншим об'єктом-ключем. */
    @Test
    void hashMapFindsByEqualKey() {
        Map<Track, Integer> plays = new HashMap<>();
        plays.put(studio(), 5);
        assertEquals(5, plays.get(studio()));
    }

    /* Студійна та концертна версії з однаковими полями — різні треки. */
    @Test
    void differentSubtypesAreNotEqual() {
        Track s = new StudioTrack("a", "t", "al", 300, "рок");
        Track l = new LiveTrack("a", "t", "al", 300, "рок", 10);
        assertNotEquals(s, l);
        Set<Track> set = new HashSet<>(List.of(s, l));
        assertEquals(2, set.size());
    }

    /* equals не падає на null і чужому типі. */
    @Test
    void equalsHandlesNullAndOtherType() {
        assertFalse(studio().equals(null));
        assertFalse(studio().equals("Кохана"));
        Track t = studio();
        assertTrue(t.equals(t));
    }

    /* toString концертного треку доповнює базовий формат. */
    @Test
    void liveToStringExtendsBase() {
        assertEquals("Океан Ельзи – Без бою (Live in Kyiv), 300 с, рок, наживо, оплески 25 с",
                live(25).toString());
        assertEquals("Скрябін – Кохана (Тихий океан), 215 с, рок", studio().toString());
    }
}
