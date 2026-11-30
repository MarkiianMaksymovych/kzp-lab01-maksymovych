package ua.lpnu.kzp;

/**
 * Категорія музичного треку: спосіб, у який його записано.
 */
public enum TrackKind {
    /** Запис, зроблений у студії. */
    STUDIO("студійний"),
    /** Запис із концерту (наживо). */
    LIVE("концертний");

    private final String label;

    /* Конструктор enum викликає JVM один раз для кожної константи. */
    TrackKind(String label) {
        this.label = label;
    }

    /**
     * Повертає українську назву категорії для звіту.
     *
     * @return підпис категорії
     */
    public String label() {
        return label;
    }
}