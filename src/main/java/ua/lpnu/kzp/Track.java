package ua.lpnu.kzp;

import java.util.Locale;
import java.util.Objects;

/**
 * Спільний абстрактний тип музичного треку фонотеки.
 *
 * <p>Містить поля та інваріанти, спільні для всіх підтипів:
 * виконавець, назва, альбом, жанр не порожні; тривалість більша за нуль;
 * категорія не {@code null}. Підтипи додають власні поля й реалізують
 * поліморфний метод {@link #netDurationSec()}.</p>
 */
public abstract class Track {
    private final String artist;
    private final String title;
    private final String album;
    private final int durationSec;
    private final String genre;
    private final TrackKind kind;

    /**
     * Створює трек із перевіреними спільними полями.
     *
     * @param artist      виконавець
     * @param title       назва треку
     * @param album       альбом
     * @param durationSec загальна тривалість у секундах, більша за 0
     * @param genre       жанр
     * @param kind        категорія підтипу
     * @throws NullPointerException     якщо текстове поле або категорія дорівнює null
     * @throws IllegalArgumentException якщо текст порожній або тривалість не додатна
     */
    protected Track(String artist, String title, String album,
                    int durationSec, String genre, TrackKind kind) {
        // Спочатку статичні методи перевіряють УСІ значення, і лише потім
        // приватний конструктор присвоює поля. Так некоректний об'єкт
        // не створюється навіть частково (SpotBugs CT_CONSTRUCTOR_THROW).
        this(requireText(artist), requireText(title), requireText(album),
                requirePositive(durationSec), requireText(genre),
                Objects.requireNonNull(kind, "категорія не може бути null"), true);
    }

    /* Присвоює вже перевірені значення; прапорець лише розрізняє сигнатури. */
    private Track(String artist, String title, String album, int durationSec,
                  String genre, TrackKind kind, boolean validated) {
        this.artist = artist;
        this.title = title;
        this.album = album;
        this.durationSec = durationSec;
        this.genre = genre;
        this.kind = kind;
    }

    /**
     * Створює трек потрібного підтипу з одного рядка CSV.
     *
     * <p>5 полів {@code artist;title;album;durationSec;genre} — студійний трек
     * (формат попередніх робіт не змінено). Необов'язкове 6-те поле
     * {@code applauseSec} означає концертний трек.</p>
     *
     * @param line рядок вхідного файла
     * @return об'єкт {@link StudioTrack} або {@link LiveTrack}
     * @throws IllegalArgumentException якщо рядок некоректний
     */
    public static Track fromCsv(String line) {
        if (line == null || line.isBlank()) {
            throw new IllegalArgumentException("порожній рядок");
        }
        String[] f = line.split(";", -1);
        if (f.length != 5 && f.length != 6) {
            throw new IllegalArgumentException("очікується 5 полів, знайдено " + f.length);
        }
        for (int i = 0; i < f.length; i++) {
            f[i] = f[i].trim();
            if (f[i].isEmpty()) {
                throw new IllegalArgumentException("порожнє обов'язкове поле");
            }
        }
        int duration = parseInt(f[3], "тривалість не є цілим числом");
        if (f.length == 5) {
            return new StudioTrack(f[0], f[1], f[2], duration, f[4]);
        }
        int applause = parseInt(f[5], "оплески не є цілим числом");
        return new LiveTrack(f[0], f[1], f[2], duration, f[4], applause);
    }

    /* Перетворює текст на int або кидає виняток із заданим повідомленням. */
    private static int parseInt(String text, String message) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(message, e);
        }
    }

    /* Перевіряє, що текст не null і не порожній. */
    private static String requireText(String value) {
        Objects.requireNonNull(value, "поле не може бути null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("порожнє обов'язкове поле");
        }
        return value;
    }

    /* Перевіряє, що тривалість додатна. */
    private static int requirePositive(int durationSec) {
        if (durationSec <= 0) {
            throw new IllegalArgumentException("тривалість має бути додатною");
        }
        return durationSec;
    }

    /**
     * Обчислює чисту тривалість звучання музики в секундах.
     * Кожен підтип рахує її по-своєму.
     *
     * @return чиста тривалість музики, с
     */
    public abstract int netDurationSec();

    /** @return виконавець */
    public final String getArtist() {
        return artist;
    }

    /** @return назва треку */
    public final String getTitle() {
        return title;
    }

    /** @return альбом */
    public final String getAlbum() {
        return album;
    }

    /** @return загальна тривалість, с */
    public final int getDurationSec() {
        return durationSec;
    }

    /** @return жанр */
    public final String getGenre() {
        return genre;
    }

    /** @return категорія треку */
    public final TrackKind getKind() {
        return kind;
    }

    /** @return рядок «виконавець – назва» для звіту */
    public final String displayName() {
        return artist + " – " + title;
    }

    /**
     * Порівнює треки за конкретним класом, виконавцем, назвою та альбомом.
     *
     * @param other інший об'єкт
     * @return true, якщо це той самий трек того самого підтипу
     */
    @Override
    public final boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        Track t = (Track) other;
        return artist.equals(t.artist) && title.equals(t.title) && album.equals(t.album);
    }

    /**
     * Повертає хеш-код, узгоджений із {@link #equals(Object)}.
     *
     * @return хеш-код
     */
    @Override
    public final int hashCode() {
        return Objects.hash(getClass(), artist, title, album);
    }

    /**
     * Формує текстове подання, наприклад
     * {@code Скрябін – Кохана (Тихий океан), 215 с, рок}.
     *
     * @return текстове подання треку
     */
    @Override
    public String toString() {
        return String.format(Locale.ROOT, "%s (%s), %d с, %s",
                displayName(), album, durationSec, genre);
    }
}