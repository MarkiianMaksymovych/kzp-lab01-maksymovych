package ua.lpnu.kzp;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Консольна програма аналізу музичної фонотеки (варіант 13).
 *
 * <p>Формат запису: {@code artist;title;album;durationSec;genre[;applauseSec]}.
 * Порядок роботи: прочитати → розібрати у треки ({@link #parse}) →
 * покласти у {@link Repository} → обчислити показники ЛР2 ({@link #summarize}),
 * поліморфні підсумки ЛР3 ({@link CategoryStats}), Stream-запити ЛР4
 * ({@link TrackQueries}) → експортувати в CSV і прочитати назад (ЛР5) → вивести.
 */
public final class Main {

    static {
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));
    }

    /** Назва для пошуку, яка є у контрольному наборі (ключ дубльований). */
    static final String SEARCH_PRESENT = "Кохана";

    /** Назва для пошуку, якої немає серед коректних записів. */
    static final String SEARCH_MISSING = "Стефанія";

    /** Ключ round-trip (виконавець + назва), за яким звіт показує відновлення. */
    static final String KEY_PERFORMER = "Скрябін";

    /** Друга частина ключа round-trip. */
    static final String KEY_TITLE = "Кохана";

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
        Path csv = Path.of("out", "tracks.csv");
        for (int i = 0; i < args.length - 1; i++) {
            if ("--input".equals(args[i])) {
                input = Path.of(args[i + 1]);
            } else if ("--output".equals(args[i])) {
                output = Path.of(args[i + 1]);
            } else if ("--csv".equals(args[i])) {
                csv = Path.of(args[i + 1]);
            }
        }
        try {
            List<String> lines = FileReport.readLines(input);
            ParseResult parsed = parse(lines);
            // ЛР5: коректні треки зберігаються в параметризованому сховищі.
            Repository<Track> repository = new Repository<>();
            parsed.tracks().forEach(repository::add);
            List<Track> tracks = repository.all();
            // Звіт ЛР2 без змін + блоки ЛР3, ЛР4 і ЛР5.
            String report = format(summarize(parsed))
                + formatCategories(CategoryStats.of(tracks))
                + formatQueries(tracks)
                + exportCsv(tracks, csv);
            System.out.print(report);
            FileReport.writeReport(output, report);
        } catch (IOException exception) {
            System.err.printf("Помилка роботи з файлом: %s%n", exception.getMessage());
        } catch (DataStorageException exception) {
            System.err.printf("Помилка збереження CSV: %s%n", exception.getMessage());
            if (exception.getCause() != null) {
                System.err.printf("Причина: %s%n", exception.getCause());
            }
        }
    }

    /**
     * Повертає довідку; назва JAR-файла береться з pom.xml через {@link AppInfo}.
     *
     * @return текст довідки
     */
    static String usage() {
        return "Використання: java -jar " + AppInfo.jarName()
            + " [--help] [--version] [--input <файл>] [--output <файл>] [--csv <файл>]";
    }

    /**
     * Перетворює рядки на об'єкти підтипів {@link Track}.
     * Тут свідомо залишено цикл: потрібен номер рядка й перехоплення винятку
     * для кожного рядка окремо, а це не є запитом до колекції.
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
     * ЛР4: цикл замінено на {@link TrackQueries#durationStatistics} і
     * {@link TrackQueries#longest}; значення не змінились.
     *
     * @param parsed результат розбору
     * @return показники та повідомлення про помилки
     */
    static TrackSummary summarize(ParseResult parsed) {
        IntSummaryStatistics stats = TrackQueries.durationStatistics(parsed.tracks());
        Optional<Track> longest = TrackQueries.longest(parsed.tracks());
        String errors = parsed.errors().stream()
            .map(error -> error + System.lineSeparator())
            .collect(Collectors.joining());
        // getAverage() для порожнього набору дає 0.0, як і попередня перевірка count == 0.
        return new TrackSummary((int) stats.getCount(), stats.getSum(), stats.getAverage(),
            longest.map(Track::getDurationSec).orElse(0),
            longest.map(Track::displayName).orElse(""),
            parsed.errors().size(), errors);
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
     * Формує блок звіту ЛР3; дописується після звіту ЛР2.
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

    /**
     * Формує блок звіту ЛР4 з результатами п'яти Stream-запитів і пошуку.
     * Запити виконує {@link TrackQueries}; тут лише форматування.
     *
     * @param tracks коректні треки
     * @return текст блоку
     */
    static String formatQueries(List<Track> tracks) {
        String nl = System.lineSeparator();
        StringBuilder report = new StringBuilder();
        report.append("--- Stream-запити (ЛР4) ---").append(nl);

        List<Track> longTracks = TrackQueries.longerThan(tracks, TrackQueries.LONG_TRACK_THRESHOLD_SEC);
        report.append(String.format(Locale.ROOT, "%-30s %10d%n",
            "Треків понад " + TrackQueries.LONG_TRACK_THRESHOLD_SEC + " с", longTracks.size()));

        List<String> titles = TrackQueries.titles(tracks);
        report.append("Назви: ")
            .append(titles.isEmpty() ? "немає" : String.join(", ", titles)).append(nl);

        report.append("Тривалість за виконавцем, с:").append(nl);
        Map<String, Integer> byArtist = TrackQueries.durationByArtist(tracks);
        report.append(byArtist.entrySet().stream()
            .map(e -> String.format(Locale.ROOT, "  %-28s %10d%n", e.getKey(), e.getValue()))
            .collect(Collectors.joining()));

        IntSummaryStatistics stats = TrackQueries.durationStatistics(tracks);
        if (stats.getCount() == 0) {
            report.append("Статистика тривалості: немає даних").append(nl);
        } else {
            report.append(String.format(Locale.ROOT,
                "Статистика тривалості, с: кількість=%d, мін=%d, макс=%d, сума=%d, середня=%.2f%n",
                stats.getCount(), stats.getMin(), stats.getMax(), stats.getSum(), stats.getAverage()));
        }

        List<Track> top = TrackQueries.topByDuration(tracks, TrackQueries.TOP_N);
        report.append("Топ-").append(TrackQueries.TOP_N).append(" за тривалістю:").append(nl);
        report.append(IntStream.range(0, top.size())
            .mapToObj(i -> String.format(Locale.ROOT, "  %d. %s, %d с%n",
                i + 1, top.get(i).displayName(), top.get(i).getDurationSec()))
            .collect(Collectors.joining()));

        report.append(searchLine(tracks, SEARCH_PRESENT));
        report.append(searchLine(tracks, SEARCH_MISSING));
        return report.toString();
    }

    /**
     * Експортує треки в CSV, читає файл назад і формує блок звіту ЛР5.
     *
     * @param tracks треки зі сховища
     * @param csv    шлях до CSV-файла
     * @return текст блоку
     * @throws DataStorageException якщо експорт або читання не вдалися
     */
    static String exportCsv(List<Track> tracks, Path csv) throws DataStorageException {
        // Тут цикл, а не потік: TrackRecord.from кидає checked-виняток.
        List<TrackRecord> records = new ArrayList<>();
        for (Track track : tracks) {
            records.add(TrackRecord.from(track));
        }
        CsvExporter.write(csv, TrackRecord.class, records);
        Repository<TrackRecord> restored = new Repository<>();
        TrackRecord.readAll(csv).forEach(restored::add);
        List<TrackRecord> byKey = restored.find(r -> r.hasKey(KEY_PERFORMER, KEY_TITLE));

        StringBuilder report = new StringBuilder();
        report.append(String.format(Locale.ROOT, "--- CSV-експорт (ЛР5) ---%n"));
        report.append(String.format(Locale.ROOT, "Файл CSV: %s%n", csv));
        report.append(String.format(Locale.ROOT, "Заголовок: %s%n",
            String.join(",", CsvExporter.header(TrackRecord.class))));
        report.append(String.format(Locale.ROOT, "%-30s %10d%n", "Експортовано записів", records.size()));
        report.append(String.format(Locale.ROOT, "%-30s %10d%n", "Відновлено записів", restored.size()));
        report.append(String.format(Locale.ROOT, "Round-trip: %s%n",
            records.equals(restored.all()) ? "так" : "ні"));
        report.append(String.format(Locale.ROOT, "За ключем «%s» + «%s» знайдено %d: %s%n",
            KEY_PERFORMER, KEY_TITLE, byKey.size(),
            byKey.isEmpty() ? "-" : byKey.get(0)));
        return report.toString();
    }

    /* Форматує результат Optional-пошуку: знайдений трек або «не знайдено». */
    private static String searchLine(List<Track> tracks, String title) {
        String found = TrackQueries.findByTitle(tracks, title)
            .map(Track::toString)
            .orElse("не знайдено");
        return String.format(Locale.ROOT, "Пошук «%s»: %s%n", title, found);
    }
}
