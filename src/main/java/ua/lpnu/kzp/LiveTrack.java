package ua.lpnu.kzp;

import java.util.Locale;

/**
 * Концертний трек: частину тривалості займають оплески публіки.
 */
public final class LiveTrack extends Track {
    private final int applauseSec;

    /**
     * Створює концертний трек.
     *
     * @param artist      виконавець
     * @param title       назва
     * @param album       альбом
     * @param durationSec загальна тривалість, с (більша за 0)
     * @param genre       жанр
     * @param applauseSec тривалість оплесків, с: від 0 до durationSec - 1
     * @throws IllegalArgumentException якщо оплески від'ємні або не коротші за трек
     */
    public LiveTrack(String artist, String title, String album,
                     int durationSec, String genre, int applauseSec) {
        super(artist, title, album, durationSec, genre, TrackKind.LIVE);
        if (applauseSec < 0) {
            throw new IllegalArgumentException("оплески не можуть бути від'ємними");
        }
        if (applauseSec >= durationSec) {
            throw new IllegalArgumentException("оплески мають бути коротшими за трек");
        }
        this.applauseSec = applauseSec;
    }

    /** @return тривалість оплесків, с */
    public int getApplauseSec() {
        return applauseSec;
    }

    /**
     * Чиста тривалість = загальна тривалість мінус оплески.
     *
     * @return тривалість музики без оплесків, с
     */
    @Override
    public int netDurationSec() {
        return getDurationSec() - applauseSec;
    }

    /**
     * Доповнює базове подання інформацією про концертний запис.
     *
     * @return текстове подання треку
     */
    @Override
    public String toString() {
        return super.toString()
                + String.format(Locale.ROOT, ", наживо, оплески %d с", applauseSec);
    }
}