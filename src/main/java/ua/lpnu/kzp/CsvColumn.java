package ua.lpnu.kzp;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Позначає поле, яке експортується як CSV-стовпець.
 *
 * <p>{@code RUNTIME} залишає анотацію доступною під час виконання, тому
 * {@link CsvExporter} читає її рефлексією. {@code FIELD} дозволяє ставити
 * анотацію лише над полями.</p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface CsvColumn {

    /**
     * Повертає заголовок CSV-стовпця.
     *
     * @return назва стовпця
     */
    String value();
}
