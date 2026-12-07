package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Перевіряє, що версія береться з pom.xml, а не записана в коді. */
class AppInfoTest {

    /* Maven підставив значення: у версії немає заповнювача ${...}. */
    @Test
    void versionIsFilteredByMaven() {
        assertFalse(AppInfo.version().contains("${"));
        assertTrue(AppInfo.version().matches("\\d+\\.\\d+\\.\\d+(-SNAPSHOT)?"));
    }

    /* Версія збігається з project.version, яку surefire передає з pom.xml. */
    @Test
    void versionEqualsPomVersion() {
        String fromPom = System.getProperty("expected.version");
        if (fromPom != null) {
            assertEquals(fromPom, AppInfo.version());
        }
    }

    /* Назва JAR складається з artifactId і версії, як у Maven. */
    @Test
    void jarNameUsesArtifactIdAndVersion() {
        assertEquals(AppInfo.name() + "-" + AppInfo.version() + ".jar", AppInfo.jarName());
        assertFalse(AppInfo.name().contains("${"));
    }

    /* Рядок --version містить версію та номер збірки. */
    @Test
    void versionLineContainsVersionAndBuild() {
        assertTrue(AppInfo.versionLine().contains(AppInfo.version()));
        assertFalse(AppInfo.build().contains("${"));
    }

    /* Довідка використовує назву JAR із pom.xml. */
    @Test
    void usageMentionsJarFromPom() {
        assertTrue(Main.usage().contains(AppInfo.jarName()));
    }
}
