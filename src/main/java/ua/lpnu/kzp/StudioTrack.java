package ua.lpnu.kzp;

/**
 * Студійний трек: уся тривалість — це музика.
 */
public final class StudioTrack extends Track {

    /**
     * Створює студійний трек.
     *
     * @param artist      виконавець
     * @param title       назва
     * @param album       альбом
     * @param durationSec тривалість, с (більша за 0)
     * @param genre       жанр
     */
    public StudioTrack(String artist, String title, String album,
                       int durationSec, String genre) {
        super(artist, title, album, durationSec, genre, TrackKind.STUDIO);
    }

    /**
     * У студійному записі немає оплесків, тому чиста тривалість дорівнює загальній.
     *
     * @return тривалість треку, с
     */
    @Override
    public int netDurationSec() {
        return getDurationSec();
    }
}