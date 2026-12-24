package scrum;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import scrum.exception.ImpedimentCode;
import scrum.exception.ImpedimentFormatter;
import scrum.exception.ScrumRuntimeException;
import scrum.exception.SyntaxException;
import scrum.exception.TokenException;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** A program gives the right answer or an impediment that says where and why, never a silent wrong answer. */
class NoSilentFailuresTest {

    @TempDir
    Path folder;

    private Path program(String source) throws Exception {
        return Files.writeString(folder.resolve("Test.scrum"), source);
    }

    private String run(String source) throws Exception {
        PrintStream console = System.out;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            System.setOut(out);
            new ScrumLanguage().execute(program(source));
        } finally {
            System.setOut(console);
        }
        return output.toString(StandardCharsets.UTF_8).replace("\r\n", "\n").strip();
    }

    private ScrumRuntimeException impediment(String source) {
        return assertThrows(ScrumRuntimeException.class, () -> run(source));
    }

    private SyntaxException syntaxError(String source) throws Exception {
        Path program = program(source);
        SyntaxException error = assertThrows(SyntaxException.class, () -> new ScrumLanguage().execute(program));
        assertThrows(SyntaxException.class, () -> new ScrumLanguage().validate(program), "--validate finds it too");
        return error;
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "1000000 * 1000000   | 1000000000000",
            "9007199254740991    | 9007199254740991",
            "0 - 3000000000      | -3000000000",
            "10 / 4              | 2.5",
            "1 / 100000          | 0.00001",
            "7 // 2              | 3",
            "\"a.b\" - \".\"     | ab",
    })
    void calculations(String expression, String answer) throws Exception {
        assertEquals(answer, run("SAY " + expression));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "a-1          | 4",
            "a -1         | 4",
            "(a)-1        | 4",
            "items{0}-1   | 6",
            "a - -1       | 6",
            "-1 + a       | 4",
            "a * -1       | -5",
    })
    void minusWithAndWithoutSpaces(String expression, String answer) throws Exception {
        assertEquals(answer, run("a IS 5\nitems IS { 7, -8 }\nSAY " + expression));
    }

    @Test
    void numbersThatCannotBeExactAreAnImpediment() throws Exception {
        assertEquals(ImpedimentCode.SCRUM_RUNTIME_ARITH_001,
                impediment("a IS 9007199254740991\nSAY a + 1").getImpedimentCode());
        assertEquals(1, syntaxError("SAY 9007199254740993").getLine());
    }

    @ParameterizedTest
    @ValueSource(strings = {"5 / 0", "5 // 0", "5 % 0"})
    void divisionByZero(String expression) {
        ScrumRuntimeException impediment = impediment("SAY \"start\"\nx IS " + expression);
        assertEquals(ImpedimentCode.SCRUM_RUNTIME_ARITH_001, impediment.getImpedimentCode());
        assertEquals(2, impediment.getLine());
        assertEquals("x IS " + expression, impediment.getSnippet());
        assertEquals("Test.scrum", impediment.getFileName());
    }

    @Test
    void unknownName() {
        ScrumRuntimeException impediment = impediment("a IS 1\nSAY a + c");
        assertEquals(ImpedimentCode.SCRUM_RUNTIME_NAME_001, impediment.getImpedimentCode());
        assertEquals(2, impediment.getLine());
        assertTrue(impediment.getMessage().contains("`c`"));
    }

    @Test
    void nameFromInsideAnIfIsUnknownOutside() {
        assertEquals(4, impediment("IF 1 = 1\n    message IS 5\nEND IF\nSAY message").getLine());
    }

    @Test
    void nullIsStillAValue() throws Exception {
        assertEquals("null\ntrue", run("a IS null\nSAY a\nSAY a = null"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"SAY a{2}", "SAY a{-1}", "a{2} IS 5", "SAY a{0 - 1}"})
    void itemThatIsNotInTheBacklog(String line) {
        ScrumRuntimeException impediment = impediment("a IS { 1, 2 }\n" + line);
        assertEquals(ImpedimentCode.SCRUM_RUNTIME_ITEM_001, impediment.getImpedimentCode());
        assertEquals(2, impediment.getLine());
    }

    @ParameterizedTest
    @ValueSource(strings = {"SAY a{0}", "a{0} IS 1", "a ADDING 1", "a::b IS 1", "SAY a::b"})
    void numberIsNotABacklogOrEpic(String line) {
        assertEquals(ImpedimentCode.SCRUM_RUNTIME_TYPE_001, impediment("a IS 5\n" + line).getImpedimentCode());
    }

    @ParameterizedTest
    @ValueSource(strings = {"SYA \"two\"", "SAY \"a\" \"b\"", "a = 5", "a", "a + 1", "5 IS 6", "a IS 5 +", "SAY", "SAY * 2",
            "SAY (1 + 2", "\"left over\"", "END IF", "a IS { 1,"})
    void lineThatIsNotAStatement(String line) throws Exception {
        SyntaxException error = syntaxError("a IS 1\n\n" + line + "\nSAY \"end\"");
        assertEquals(3, error.getLine(), error.getMessage());
        assertEquals(line, error.getSnippet());
        assertEquals("Test.scrum", error.getFileName());
    }

    @Test
    void typoGetsASuggestion() throws Exception {
        assertTrue(syntaxError("SYA \"two\"").getMessage().contains("Did you mean SAY?"));
    }

    @ParameterizedTest
    @CsvSource({"IF 1 = 1, END IF", "USER STORY \"A\", END OF STORY", "EPIC \"A\", END OF EPIC",
            "I WANT TO ITERATE i FOR RANGE 0 TILL 2, END OF ITERATION"})
    void blockWithoutAnEnd(String start, String end) throws Exception {
        SyntaxException error = syntaxError("SAY 1\n" + start + "\nSAY 2\n");
        assertEquals(2, error.getLine());
        assertTrue(error.getMessage().contains("has no " + end), error.getMessage());
    }

    @Test
    void unknownCharacterAndOpenText() throws Exception {
        Path unknown = program("SAY 1\nSAY ?");
        assertEquals(2, assertThrows(TokenException.class, () -> new ScrumLanguage().validate(unknown)).getLine());
        Path open = program("SAY \"hello");
        assertTrue(assertThrows(TokenException.class, () -> new ScrumLanguage().validate(open))
                .getMessage().contains("closing quote"));
    }

    @Test
    void ifTrueDoesNotRunTheElse() throws Exception {
        assertEquals("if", run("IF true\nSAY \"if\"\nELSE\nSAY \"else\"\nEND IF"));
    }

    @Test
    void nameMayStartWithIs() throws Exception {
        assertEquals("3", run("ISSUES IS 3\nSAY ISSUES"));
    }

    @Test
    void impedimentKnowsEpicStoryAndLine() {
        ScrumRuntimeException impediment = impediment("""
                EPIC "Billing"
                    USER STORY "Help"
                    END OF STORY
                    USER STORY "Pay"
                        Help USING []
                        SAY 5 / 0
                    END OF STORY
                END OF EPIC
                billing IS NEW Billing
                billing::Pay USING []
                """);
        assertEquals("Billing", impediment.getEpicName());
        assertEquals("Pay", impediment.getStoryName());
        assertEquals(6, impediment.getLine());
    }

    @Test
    void storyMayCallItself() throws Exception {
        String sum = """
                USER STORY "Sum" USING [ n ]
                    IF n = 0
                        RETURN ANSWER 0
                    END IF
                    RETURN ANSWER n + Sum USING [ n - 1 ]
                END OF STORY
                SAY Sum USING [ 5000 ]
                """;
        assertEquals("12502500", run(sum));
        String endless = "USER STORY \"Loop\"\n    Loop USING []\nEND OF STORY\nLoop USING []";
        assertEquals(ImpedimentCode.SCRUM_RUNTIME_RECURSION_001, impediment(endless).getImpedimentCode());
        assertEquals("12502500", run(sum), "the depth starts at zero again");
    }

    @Test
    void impedimentsAreReadableForPeople() {
        String text = ImpedimentFormatter.formatRuntimeImpediment(impediment("SAY 5 / 0"));
        assertTrue(text.contains("FILE Test.scrum, LINE 1"), text);
        assertTrue(text.contains("SAY 5 / 0"), text);
        assertFalse(text.contains("scrum.expression"), text);
        assertFalse(text.contains("?"), text);
        assertEquals(1, text.strip().lines().limit(3).mapToInt(String::length).distinct().count(), "a straight box");
    }

    @Test
    void errorExamplesFailWhereTheyShould() {
        for (var example : java.util.Map.of("DivisionByZero", 3, "DivisionInStory", 7, "StoryWithImpediment", 9,
                "UndefinedVariable", 1).entrySet()) {
            Path file = Path.of("development/examples/test-errors/" + example.getKey() + ".scrum");
            ScrumRuntimeException impediment = assertThrows(ScrumRuntimeException.class,
                    () -> new ScrumLanguage().execute(file), example.getKey());
            assertEquals(example.getValue(), impediment.getLine(), example.getKey());
        }
    }
}
