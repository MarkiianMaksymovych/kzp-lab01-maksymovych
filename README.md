# Музична фонотека (варіант 13)

Консольна Java-програма з курсу «Кросплатформні засоби програмування» (НУ «Львівська політехніка», кафедра ЕОМ, група КІ-303).
Програма читає записи про музичні треки з UTF-8 файла, пропускає некоректні рядки з поясненням причини, обчислює показники та формує звіт.

| Лабораторна | Тема | Гілка |
|---|---|---|
| ЛР1 | Розгортання Java-проєкту та базова обробка даних | `main` |
| ЛР2 | Класи, record і інкапсуляція | `main` |
| ЛР3 | Спадкування, інтерфейси й поліморфізм | `lab03` → `main` |

## Вимоги

- Java 21 (JDK)
- Maven встановлювати не потрібно: використовується Maven Wrapper (`mvnw` / `mvnw.cmd`)

## Збірка та запуск

Windows (PowerShell):

```
.\mvnw.cmd clean verify
java -jar target\lab01-1.4.0.jar
```

macOS / Ubuntu:

```
./mvnw clean verify
java -jar target/lab01-1.4.0.jar
```

Аргументи командного рядка:

| Аргумент | Призначення | За замовчуванням |
|---|---|---|
| `--help` | показати довідку | — |
| `--input <файл>` | вхідний CSV-файл | `data/input.csv` |
| `--output <файл>` | файл звіту | `out/report.txt` |

Якщо в консолі Windows замість українських літер видно інші символи, перед запуском виконайте `chcp 65001`.

Окремі команди Maven:

| Команда | Що робить |
|---|---|
| `mvnw.cmd clean test` | компіляція і тести JUnit 5 |
| `mvnw.cmd clean verify` | тести, пакування JAR і статичний аналіз SpotBugs |
| `mvnw.cmd package` | лише виконуваний JAR у `target/` |

## Формат вхідних даних

Один запис в одному рядку, поля розділені `;`, кодування UTF-8.

| Формат | Тип треку |
|---|---|
| `artist;title;album;durationSec;genre` | студійний (`StudioTrack`), формат ЛР1–ЛР2 |
| `artist;title;album;durationSec;genre;applauseSec` | концертний (`LiveTrack`), додано в ЛР3 |

Правила перевірки:

- рядок не порожній;
- 5 або 6 полів;
- текстові поля не порожні;
- `durationSec` — ціле число, більше за 0;
- `applauseSec` — ціле число від 0 до `durationSec − 1`.

Некоректний рядок не зупиняє програму: у звіт потрапляє його номер і причина.

Приклад:

```
Океан Ельзи;Відпусти;Земля;243;рок
Скрябін;Кохана;Тихий океан;215;рок
Океан Ельзи;Без бою;Live in Kyiv;300;рок;25
```

## Звіт

Показники ЛР1–ЛР2 (формат не змінювався):

- кількість коректних записів;
- сумарна та середня тривалість;
- найдовший трек;
- пропущені рядки з причинами.

Блок ЛР3 «Поліморфна модель»:

- кількість унікальних треків (через `HashSet`);
- чиста тривалість музики (сума `netDurationSec()`);
- кількість треків кожної категорії `TrackKind`.

## Структура проєкту

```
├── pom.xml
├── mvnw, mvnw.cmd, .mvn/
├── README.md
├── REPORT.md
├── data/
│   ├── input.csv          # робочі дані
│   └── control.csv        # контрольний файл ЛР2 для порівняння before/after
└── src/
    ├── main/java/ua/lpnu/kzp/
    │   ├── Main.java          # аргументи, parse → summarize, формування звіту
    │   ├── FileReport.java    # читання і запис файлів (UTF-8)
    │   ├── Track.java         # абстрактний базовий тип, fromCsv, equals/hashCode
    │   ├── StudioTrack.java   # студійний трек
    │   ├── LiveTrack.java     # концертний трек (applauseSec)
    │   ├── TrackKind.java     # enum категорій: STUDIO, LIVE
    │   ├── TrackSummary.java  # record з показниками ЛР2
    │   └── CategoryStats.java # підсумки поліморфної моделі
    └── test/java/ua/lpnu/kzp/
        ├── MainTest.java
        ├── FileReportTest.java
        ├── TrackTest.java
        └── TrackHierarchyTest.java
```

## Ієрархія класів (ЛР3)

```
              Track (abstract)
     спільні поля, перевірки, fromCsv,
     equals/hashCode, abstract netDurationSec()
              ▲                 ▲
              │ extends         │ extends
       StudioTrack          LiveTrack
   net = durationSec   net = durationSec − applauseSec
```

- `TrackKind` — категорія треку; кожен підтип передає свою категорію в `super(...)`.
- `CategoryStats` обробляє `List<Track>` через поліморфний виклик `netDurationSec()`, без `instanceof` і `switch`.
- Рівність треків визначає клас, виконавець, назва та альбом. Студійна й концертна версії однієї пісні вважаються різними треками.

## Інфраструктура

- Maven Wrapper, Java 21, кодування UTF-8
- JUnit 5
- SpotBugs у фазі `verify`
- maven-shade-plugin для виконуваного JAR
- робота через GitHub Issues і Pull Request

## Автор

Максимович М.М., група КІ-303. Викладач: Олексів М.В.