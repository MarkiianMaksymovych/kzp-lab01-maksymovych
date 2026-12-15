package ua.lpnu.kzp;

import java.util.Arrays;
import java.util.Objects;

/**
 * Жанр треку для CSV-запису. У CSV записується українська назва жанру.
 */
public enum TrackGenre {
    /** Рок. */
    ROCK("рок"),
    /** Поп. */
    POP("поп"),
    /** Електроніка. */
    ELECTRONIC("електроніка"),
    /** Фолк. */
    FOLK("фолк"),
    /** Етно. */
    ETHNO("етно"),
    /** Реп. */
    RAP("реп");

    private final String label;

    /* Конструктор enum викликає JVM один раз для кожної константи. */
    TrackGenre(String label) {
        this.label = label;
    }

    /** @return українська назва жанру */
    public String label() {
        return label;
    }

    /**
     * Знаходить жанр за українською назвою.
     *
     * @param label назва жанру
     * @return жанр
     * @throws IllegalArgumentException якщо такого жанру немає
     */
    public static TrackGenre fromLabel(String label) {
        Objects.requireNonNull(label, "жанр не може бути null");
        return Arrays.stream(values())
                .filter(genre -> genre.label.equals(label))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("невідомий жанр: " + label));
    }

    /**
     * Повертає українську назву: саме вона потрапляє в CSV через String.valueOf.
     *
     * @return назва жанру
     */
    @Override
    public String toString() {
        return label;
    }
}
