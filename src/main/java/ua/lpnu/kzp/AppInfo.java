package ua.lpnu.kzp;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Properties;

/**
 * Відомості про збірку, які Maven підставляє з {@code pom.xml}.
 *
 * <p>Файл {@code app.properties} лежить у {@code src/main/resources} і містить
 * лише заповнювачі {@code ${project.version}}, {@code ${project.artifactId}},
 * {@code ${build.number}}. Під час збирання Maven (resource filtering)
 * замінює їх значеннями з {@code pom.xml}. Тому версія задається в одному
 * місці — у {@code pom.xml} — і ніде в коді не записана вручну.</p>
 */
public final class AppInfo {
    private static final String RESOURCE = "/app.properties";
    private static final Properties PROPERTIES = load();

    /* Забороняє створення екземплярів службового класу. */
    private AppInfo() {
    }

    /** @return версія проєкту з {@code <version>} у pom.xml */
    public static String version() {
        return PROPERTIES.getProperty("app.version");
    }

    /** @return artifactId з pom.xml (також початок назви JAR-файла) */
    public static String name() {
        return PROPERTIES.getProperty("app.name");
    }

    /** @return номер збірки: {@code local} локально або номер запуску CI */
    public static String build() {
        return PROPERTIES.getProperty("app.build");
    }

    /** @return назва JAR-файла, яку створює Maven: artifactId-version.jar */
    public static String jarName() {
        return name() + "-" + version() + ".jar";
    }

    /** @return рядок для {@code --version} */
    public static String versionLine() {
        return name() + " " + version() + " (збірка " + build() + ")";
    }

    /* Читає app.properties із classpath у кодуванні UTF-8.
       Обидва потоки відкриваються в try-with-resources і гарантовано закриваються. */
    private static Properties load() {
        Properties properties = new Properties();
        try (InputStream in = Objects.requireNonNull(
                 AppInfo.class.getResourceAsStream(RESOURCE), "Не знайдено ресурс " + RESOURCE);
             Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return properties;
    }
}