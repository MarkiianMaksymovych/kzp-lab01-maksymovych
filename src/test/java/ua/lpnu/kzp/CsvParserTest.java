package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Тести документного CSV-парсера. */
class CsvParserTest {

    /* Звичайний рядок без лапок. */
    @Test
    void parsesPlainRow() throws Exception {
        assertEquals(List.of("a", "b", "c"), CsvParser.parse("a,b,c"));
    }

    /* Кома в лапках є даними; split(",") тут помиляється. */
    @Test
    void commaInsideQuotesIsData() throws Exception {
        String line = "Альбом,201,рок,Гурт,\"Пісня, що має кому\"";
        assertEquals(5, CsvParser.parse(line).size());
        assertEquals("Пісня, що має кому", CsvParser.parse(line).get(4));
        assertEquals(6, line.split(",").length);
    }

    /* Подвоєна лапка всередині лапок — одна лапка в значенні. */
    @Test
    void doubledQuoteBecomesQuote() throws Exception {
        assertEquals(List.of("скажи \"так\""), CsvParser.parse("\"скажи \"\"так\"\"\""));
    }

    /* Перенесення рядка в лапках не розриває запис. */
    @Test
    void newlineInsideQuotesStaysInField() throws Exception {
        List<List<String>> rows = CsvParser.parseDocument("h1,h2\n\"рядок1\nрядок2\",x\n");
        assertEquals(2, rows.size());
        assertEquals("рядок1\nрядок2", rows.get(1).get(0));
    }

    /* Роздільники записів \r\n і \n дають однаковий результат. */
    @Test
    void crlfAndLfAreEquivalent() throws Exception {
        assertEquals(CsvParser.parseDocument("a,b\nc,d\n"), CsvParser.parseDocument("a,b\r\nc,d\r\n"));
    }

    /* Порожній текст — порожній список записів; порожнє поле зберігається. */
    @Test
    void emptyTextAndEmptyField() throws Exception {
        assertEquals(List.of(), CsvParser.parseDocument(""));
        assertEquals(List.of("a", "", "c"), CsvParser.parse("a,,c"));
    }

    /* Незакриті лапки і символ після закритих лапок — помилка формату. */
    @Test
    void rejectsBrokenQuotes() {
        assertThrows(DataStorageException.class, () -> CsvParser.parseDocument("\"не закрито"));
        assertThrows(DataStorageException.class, () -> CsvParser.parseDocument("\"a\"b,c"));
        assertThrows(DataStorageException.class, () -> CsvParser.parseDocument(null));
    }

    /* parse вимагає рівно один запис. */
    @Test
    void parseRequiresSingleRecord() {
        assertThrows(DataStorageException.class, () -> CsvParser.parse("a\nb"));
    }
}
