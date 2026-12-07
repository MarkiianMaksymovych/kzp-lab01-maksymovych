# Музична фонотека (варіант 13)

Консольна Java-програма з курсу «Кросплатформні засоби програмування» (НУ «Львівська політехніка», кафедра ЕОМ, група КІ-303). Програма:
- читає записи про музичні треки з UTF-8 файла;
- пропускає некоректні рядки й пояснює причину;
- обчислює показники та формує звіт.

| Лабораторна | Тема |
|---|---|
| ЛР1 | Розгортання Java-проєкту та базова обробка даних |
| ЛР2 | Класи, record і інкапсуляція |
| ЛР3 | Спадкування, інтерфейси й поліморфізм |
| ЛР4 | Потокова обробка даних (Stream API) |

## Версія

Версія задається **лише** в `pom.xml` (`<version>`). Звідти її отримують:
- назва JAR-файла: `target/<artifactId>-<version>.jar`;
- файл `app.properties`: Maven підставляє `${project.version}` під час збирання (resource filtering);
- команда `--version` і довідка `--help` (клас `AppInfo`);
- тест `AppInfoTest`, який порівнює версію програми з версією з `pom.xml`.

Щоб випустити нову версію, змініть `<version>` у `pom.xml` і створіть Git-тег `v<версія>`. Більше ніде версію правити не потрібно.

## Вимоги

- Java 21 (JDK).
- Maven встановлювати не потрібно: використовується Maven Wrapper (`mvnw` / `mvnw.cmd`).

## Збірка та запуск

Windows (PowerShell):

```
.\mvnw.cmd clean verify
java -jar (Get-ChildItem target\lab01-*.jar).FullName
```

macOS / Ubuntu:

```
./mvnw clean verify
java -jar target/lab01-*.jar
```

Аргументи командного рядка:

| Аргумент | Призначення | За замовчуванням |
|---|---|---|
| `--help` | показати довідку | — |
| `--version` | показати версію та номер збірки | — |
| `--input <файл>` | вхідний CSV-файл | `data/input.csv` |
| `--output <файл>` | файл звіту | `out/report.txt` |

Якщо в консолі Windows замість українських літер видно інші символи, перед запуском виконайте `chcp 65001`.

| Команда | Що робить |
|---|---|
| `mvnw.cmd clean test` | компіляція і тести JUnit 5 |
| `mvnw.cmd clean verify` | тести, пакування JAR і статичний аналіз SpotBugs |
| `mvnw.cmd package` | лише виконуваний JAR у `target/` |

## Формат вхідних даних

Один запис займає один рядок, поля розділені `;`, кодування UTF-8.

| Формат | Тип треку |
|---|---|
| `artist;title;album;durationSec;genre` | студійний (`StudioTrack`) |
| `artist;title;album;durationSec;genre;applauseSec` | концертний (`LiveTrack`) |

Правила валідності:
- текстові поля не порожні;
- `durationSec` — ціле число, більше за 0;
- `applauseSec` — ціле число від 0 до `durationSec − 1`.

Некоректний рядок не зупиняє програму: у звіт потрапляє його номер і причина.

## Звіт

1. **Показники ЛР1–ЛР2** (формат не змінювався): кількість коректних записів, сумарна й середня тривалість, найдовший трек, пропущені рядки.
2. **Блок ЛР3:** унікальні треки, чиста тривалість музики, кількість за категоріями `TrackKind`.
3. **Блок ЛР4** — п'ять Stream-запитів і пошук.

| Запит | Операції | Результат |
|---|---|---|
| треки понад 180 с | `filter` | `List<Track>` |
| назви | `map`, `distinct`, `sorted` | `List<String>` |
| тривалість за виконавцем | `groupingBy` + `summingInt` | `Map<String, Integer>` (TreeMap) |
| статистика тривалості | `summarizingInt` | `IntSummaryStatistics` |
| топ-5 | `sorted` (тривалість ↓, назва ↑) + `limit` | `List<Track>` |
| пошук за назвою | `filter` + `findFirst` | `Optional<Track>` |

## Структура проєкту

```
├── pom.xml                 # єдине місце, де задано версію
├── mvnw, mvnw.cmd, .mvn/
├── README.md
├── REPORT.md
├── data/
│   └── input.csv
└── src/
    ├── main/
    │   ├── java/ua/lpnu/kzp/
    │   │   ├── Main.java          # аргументи, parse → summarize, формування звіту
    │   │   ├── AppInfo.java       # версія, назва, номер збірки з pom.xml
    │   │   ├── TrackQueries.java  # п'ять Stream-запитів і Optional-пошук (ЛР4)
    │   │   ├── FileReport.java    # читання і запис файлів (UTF-8)
    │   │   ├── Track.java         # абстрактний базовий тип
    │   │   ├── StudioTrack.java
    │   │   ├── LiveTrack.java
    │   │   ├── TrackKind.java     # enum STUDIO, LIVE
    │   │   ├── TrackSummary.java  # record з показниками ЛР2
    │   │   └── CategoryStats.java # підсумки ЛР3 (переписано на Stream API)
    │   └── resources/
    │       └── app.properties     # заповнювачі ${project.version} тощо
    └── test/java/ua/lpnu/kzp/
        ├── MainTest.java, FileReportTest.java, TrackTest.java
        ├── TrackHierarchyTest.java
        ├── TrackQueriesTest.java
        └── AppInfoTest.java
```

## Інфраструктура

- Maven Wrapper, Java 21, UTF-8
- JUnit 5
- SpotBugs у фазі `verify`
- maven-shade-plugin
- GitHub Issues і Pull Request

## Автор

Максимович М.М., група КІ-303. Викладач: Олексів М.В.
