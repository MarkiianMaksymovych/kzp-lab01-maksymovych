package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

/** Тести параметризованого сховища Repository&lt;T&gt;. */
class RepositoryTest {

    /* Сховище зберігає записи в порядку додавання. */
    @Test
    void addAndAllKeepOrder() {
        Repository<String> repository = new Repository<>();
        repository.add("перший");
        repository.add("другий");
        assertEquals(List.of("перший", "другий"), repository.all());
        assertEquals(2, repository.size());
    }

    /* find приймає предикат для супертипу (Predicate<? super T>). */
    @Test
    void findAcceptsPredicateOfSupertype() {
        Repository<StudioTrack> repository = new Repository<>();
        repository.add(new StudioTrack("Скрябін", "Кохана", "Тихий океан", 215, "рок"));
        repository.add(new StudioTrack("ONUKA", "Вселенная", "ONUKA", 218, "електроніка"));
        Predicate<Track> longerThan216 = track -> track.getDurationSec() > 216;
        assertEquals(1, repository.find(longerThan216).size());
        assertEquals("Вселенная", repository.find(longerThan216).get(0).getTitle());
    }

    /* Знімок незмінний і не змінюється після нових add. */
    @Test
    void snapshotIsUnmodifiableAndDetached() {
        Repository<String> repository = new Repository<>();
        repository.add("а");
        List<String> snapshot = repository.all();
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add("б"));
        repository.add("в");
        assertEquals(1, snapshot.size());
        assertEquals(2, repository.all().size());
    }

    /* null-запис і null-умова відхиляються. */
    @Test
    void rejectsNullItemAndCondition() {
        Repository<String> repository = new Repository<>();
        assertThrows(NullPointerException.class, () -> repository.add(null));
        assertThrows(NullPointerException.class, () -> repository.find(null));
    }

    /* Порожнє сховище повертає порожні списки. */
    @Test
    void emptyRepository() {
        Repository<String> repository = new Repository<>();
        assertEquals(List.of(), repository.all());
        assertEquals(List.of(), repository.find(text -> true));
    }
}
