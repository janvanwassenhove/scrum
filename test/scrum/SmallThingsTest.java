package scrum;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import scrum.exception.SyntaxException;

import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** Exact decimals, names with accents, double quotes in a text, and lists over more than one line. */
class SmallThingsTest extends ProgramTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "0.1 + 0.2                | 0.3",
            "0.1 + 0.2 = 0.3          | true",
            "0.3 - 0.1                | 0.2",
            "1.1 * 3                  | 3.3",
            "19.99 * 100              | 1999",
            "1 / 3                    | 0.333333333333333",
            "1 / 3 * 3                | 1",
            "1 / 3 * 3 = 1            | true",
            "2 / 3 + 1 / 3 >= 1       | true",
            "10 / 3 * 3 // 1          | 10",
            "1 // 0.1                 | 10",
            "1 % 0.1                  | 0",
            "-7 // 2                  | -4",
            "-7 % 3                   | -1",
            "2.50                     | 2.5",
            "2.50 = 2.5               | true",
            "100                      | 100",
            "0.0                      | 0",
            "0.1 - 0.1                | 0",
            "1234567890123456 + 0.5   | 1234567890123456",
            "123456789.123456 + 0.1   | 123456789.223456",
            "{ 1.0, { 2 } } = { 1, { 2.0 } } | true",
            "\"ab\" * 2               | abab",
    })
    void decimals(String expression, String answer) throws Exception {
        assertEquals(answer, run("SAY " + expression));
    }

    @Test
    void iterationWithDecimalsCountsRight() throws Exception {
        assertEquals("10", run("x IS 0\nn IS 0\nI WANT TO ITERATE x < 1\nx IS x + 0.1\nn IS n + 1\nEND OF ITERATION\nSAY n"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"SAY \"a\" * -1", "SAY \"a\" * 1.5"})
    void textIsRepeatedAWholeNumberOfTimes(String line) {
        assertEquals(1, impediment(line).getLine());
    }

    @Test
    void namesWithAccents() throws Exception {
        assertEquals("5\nJosé\nËlse", run("""
                prijs_in_€ung IS 5
                SAY prijs_in_€ung
                """.replace("€ung", "één") + """
                USER STORY "Begroet_José" USING [ naäm ]
                    SAY naäm
                END OF STORY
                Begroet_José USING [ "José" ]
                ISë IS "Ëlse"
                SAY ISë
                """));
        assertEquals("1", run("caf\u00e9 IS 1\nSAY cafe\u0301"), "both ways to write é are the same name");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '\0', value = {
            "SAY \"She said \"\"yes\"\".\" | She said \"yes\".",
            "SAY \"\"\"\"                  | \"",
            "SAY \"\" AND \"a\"            | a",
            "SAY \"\"\"a\"\"\" AND \"b\"   | \"a\"b",
    })
    void doubleQuoteInAText(String line, String answer) throws Exception {
        assertEquals(answer, run(line));
    }

    @Test
    void trueNullAndThisNeedNoSpaces() throws Exception {
        assertEquals("[true, null]\ntrue\n1", run("""
                SAY {true,null}
                SAY (true)
                EPIC "A"
                    USER STORY "B"
                        this::x IS 1
                        RETURN ANSWER this::x
                    END OF STORY
                END OF EPIC
                a IS NEW A
                SAY a::B USING []
                """));
        assertEquals("5", run("truest IS 5\nSAY truest"));
    }

    @Test
    void longTextDoesNotBreakTheReader() throws Exception {
        String text = "a\"\"b".repeat(20_000);
        assertEquals(text.replace("\"\"", "\""), run("SAY \"" + text + "\""));
    }

    @Test
    void listsOverMoreLines() throws Exception {
        assertEquals("[1, 2, [3, 4]]\n6", run("""
                items IS {
                    1, #REVIEW the first
                    2,

                    {
                        3, 4
                    }
                }
                SAY items
                USER STORY "Add" USING [
                    a,
                    b
                ]
                    RETURN ANSWER a + b
                END OF STORY
                SAY Add USING [
                    1 + 1,
                    4
                ]
                """));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {"x IS {~1~2~}|2", "x IS { 1,~2|2", "x IS {|1", "x IS { 1~SAY 2|1"})
    void unfinishedList(String source, int line) throws Exception {
        var program = program(source.replace('~', '\n'));
        SyntaxException problem = assertThrows(SyntaxException.class, () -> new ScrumLanguage().validate(program));
        assertEquals(line, problem.getLine(), problem.getMessage());
    }

    @Test
    void conditionOfAnIterationHasToBeTrueOrFalse() {
        assertEquals(1, impediment("I WANT TO ITERATE 1 + 1\nSAY 1\nEND OF ITERATION").getLine());
        assertTrue(Pattern.matches("(?s).*true or false.*", impediment("I WANT TO ITERATE 1 + 1\nEND OF ITERATION").getMessage()));
    }
}
