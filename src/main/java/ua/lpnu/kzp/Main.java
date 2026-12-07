package ua.lpnu.kzp;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Консольна програма аналізу музичної фонотеки (варіант 13).
 *
 * <p>Формат запису: {@code artist;title;album;durationSec;genre[;applauseSec]}.
 * Порядок роботи: прочитати → розібрати у треки ({@link #parse}) →
 * обчислити показники ЛР2 ({@link #summarize}) і поліморфні підсумки ЛР3
 * ({@link CategoryStats}) → вивести. Версія програми береться з pom.xml
 * через {@link AppInfo}.
 */
public final class Main {

    static {
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));
    }

    /* Забороняє створення екземплярів службового класу. */
    private Main() {
    }

    /**
     * Результат розбору вхідного файла: коректні треки та повідомлення про помилки.
     *
     * @param tracks коректні треки (спільний тип {@link Track})
     * @param errors повідомлення у форматі «Рядок N: причина»
     */
    record ParseResult(List<Track> tracks, List<String> errors) {
        /** Робить незмінні копії списків, щоб результат не можна було змінити ззовні. */
        ParseResult {
            tracks = List.copyOf(tracks);
            errors = List.copyOf(errors);
        }
    }

    /**
     * Точка входу до програми.
     *
     * @param args аргументи командного рядка
     */
    public static void main(String[] args) {
        if (args.length > 0 && "--help".equals(args[0])) {
            System.out.printf("%s%n", usage());
            return;
        }
        if (args.length > 0 && "--version".equals(args[0])) {
            System.out.printf("%s%n", AppInfo.versionLine());
            return;
        }
        Path input = Path.of("data", "input.csv");
        Path output = Path.of("out", "report.txt");
        for (int i = 0; i < args.length - 1; i++) {
            if ("--input".equals(args[i])) {
                input = Path.of(args[i + 1]);
            } else if ("--output".equals(args[i])) {
                output = Path.of(args[i + 1]);
            }
        }
        try {
            List<String> lines = FileReport.readLines(input);
            ParseResult parsed = parse(lines);
            // Звіт ЛР2 без змін + новий блок ЛР3 після нього.
            String report = format(summarize(parsed))
                + formatCategories(CategoryStats.of(parsed.tracks()));
            System.out.print(report);
            FileReport.writeReport(output, report);
        } catch (IOException exception) {
            System.err.printf("Помилка роботи з файлом: %s%n", exception.getMessage());
        }
    }

    /**
     * Повертає довідку; назва JAR-файла береться з pom.xml через {@link AppInfo}.
     *
     * @return текст довідки
     */
    static String usage() {
        return "Використання: java -jar " + AppInfo.jarName()
            + " [--help] [--version] [--input <файл>] [--output <файл>]";
    }

    /**
     * Перетворює рядки на об'єкти підтипів {@link Track}.
     * Помилка одного рядка не зупиняє обробку: її номер і причина зберігаються.
     *
     * @param lines рядки вхідного файла
     * @return коректні треки та повідомлення про помилки
     */
    static ParseResult parse(List<String> lines) {
        List<Track> tracks = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        for (int index = 0; index < lines.size(); index++) {
            try {
                // Некоректний рядок не потрапляє до списку, тому не впливає на показники.
                tracks.add(Track.fromCsv(lines.get(index)));
            } catch (IllegalArgumentException exception) {
                errors.add("Рядок " + (index + 1) + ": " + exception.getMessage());
            }
        }
        return new ParseResult(tracks, errors);
    }

    /**
     * Перетворює рядки на треки й обчислює показники ЛР2.
     * Сигнатуру збережено, тому попередні тести не змінюються.
     *
     * @param lines рядки вхідного файла
     * @return показники та повідомлення про помилки
     */
    static TrackSummary analyze(List<String> lines) {
        return summarize(parse(lines));
    }

    /**
     * Обчислює показники ЛР2 за вже розібраними треками.
     *
     * @param parsed результат розбору
     * @return показники та повідомлення про помилки
     */
    static TrackSummary summarize(ParseResult parsed) {
        long total = 0;
        Track longest = null;
        for (Track track : parsed.tracks()) {
            total += track.getDurationSec();
            if (longest == null || track.getDurationSec() > longest.getDurationSec()) {
                longest = track;
            }
        }

        StringBuilder errors = new StringBuilder();
        for (String error : parsed.errors()) {
            errors.append(error).append(System.lineSeparator());
        }

        int count = parsed.tracks().size();
        // Порожній набір обробляємо окремо, щоб не ділити на нуль.
        double average = count == 0 ? 0.0 : (double) total / count;
        int longestSec = longest == null ? 0 : longest.getDurationSec();
        String longestTitle = longest == null ? "" : longest.displayName();
        return new TrackSummary(count, total, average, longestSec, longestTitle,
            parsed.errors().size(), errors.toString());
    }

    /**
     * Формує текст звіту з фіксованою кількістю знаків після крапки.
     *
     * @param result підсумкові показники
     * @return готовий текст звіту
     */
    static String format(TrackSummary result) {
        String longestInfo = result.count() == 0 ? "немає даних" : result.longestTitle();
        StringBuilder report = new StringBuilder();
        report.append(String.format(Locale.ROOT, "%-30s %10s%n", "Показник", "Значення"));
        report.append(String.format(Locale.ROOT, "%-30s %10d%n",
            "Коректних записів", result.count()));
        report.append(String.format(Locale.ROOT, "%-30s %10d%n",
            "Сумарна тривалість, с", result.totalSec()));
        report.append(String.format(Locale.ROOT, "%-30s %10.2f%n",
            "Середня тривалість, с", result.avgSec()));
        report.append(String.format(Locale.ROOT, "%-30s %10d%n",
            "Найдовший трек, с", result.longestSec()));
        report.append(String.format(Locale.ROOT, "Найдовший трек: %s%n", longestInfo));
        report.append(String.format(Locale.ROOT, "Пропущено рядків: %d%n", result.errorCount()));
        report.append(result.errorText());
        return report.toString();
    }

    /**
     * Формує новий блок звіту ЛР3; дописується після звіту ЛР2.
     * Категорії перебираються через {@code TrackKind.values()}, без switch за типом.
     *
     * @param stats поліморфні підсумки
     * @return текст блоку
     */
    static String formatCategories(CategoryStats stats) {
        StringBuilder report = new StringBuilder();
        report.append(String.format(Locale.ROOT, "--- Поліморфна модель (ЛР3) ---%n"));
        report.append(String.format(Locale.ROOT, "%-30s %10d%n",
            "Унікальних треків", stats.uniqueCount()));
        report.append(String.format(Locale.ROOT, "%-30s %10d%n",
            "Чиста тривалість музики, с", stats.netDurationSec()));
        for (TrackKind kind : TrackKind.values()) {
            report.append(String.format(Locale.ROOT, "%-30s %10d%n",
                "Треків (" + kind.label() + ")", stats.count(kind)));
        }
        return report.toString();
    }
}
