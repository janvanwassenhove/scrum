package scrum;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import scrum.context.Rehearsal;
import scrum.exception.ImpedimentCode;
import scrum.exception.ScrumRuntimeException;
import scrum.exception.SyntaxException;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** "scrum --rehearse" and "scrum --test". */
class RehearsalTest extends ProgramTest {

    private String rehearse(String source, Rehearsal rehearsal) throws Exception {
        var program = program(source);
        return outputOf(() -> new ScrumLanguage().rehearse(program, rehearsal));
    }

    private static Rehearsal rehearsal() {
        return new Rehearsal(10_000, Duration.ofSeconds(5));
    }

    private List<ScrumLanguage.Result> test(String source) throws Exception {
        return new ScrumLanguage().test(program(source), 10_000, Duration.ofSeconds(5));
    }

    private ScrumRuntimeException notDone(String source) throws Exception {
        List<ScrumLanguage.Result> results = test(source);
        assertEquals(1, results.size());
        assertNotNull(results.getFirst().impediment());
        return results.getFirst().impediment();
    }

    @Test
    void answersArePrepared() throws Exception {
        Rehearsal rehearsal = rehearsal();
        rehearsal.prepareAnswer("age", "30");
        rehearsal.prepareAnswer("age", "31");
        assertEquals("Enter \"age\" >>> 30\n31\nEnter \"age\" >>> 31\n32", rehearse("""
                USER STORY "Next"
                    ASK age
                    SAY age + 1
                END OF STORY
                Next USING []
                Next USING []
                """, rehearsal));
        assertEquals(Map.of("Next", 2), rehearsal.getStories());
        assertEquals(2, rehearsal.getQuestions());
        assertNull(Rehearsal.current(), "the next run is for real");
    }

    @Test
    void missingAnswer() {
        ScrumRuntimeException problem = assertThrows(ScrumRuntimeException.class, () -> rehearse("SAY 1\nASK age", rehearsal()));
        assertEquals(ImpedimentCode.SCRUM_RUNTIME_ANSWER_001, problem.getImpedimentCode());
        assertEquals(2, problem.getLine());
        assertNull(Rehearsal.current());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "I WANT TO ITERATE true\nEND OF ITERATION",
            "x IS 0\nI WANT TO ITERATE x < 1\nx IS x * 1\nEND OF ITERATION",
            "x IS \"ab\"\nI WANT TO ITERATE true\nx IS x AND x\nEND OF ITERATION",
            "x IS { 1 }\nI WANT TO ITERATE true\nx IS x + x\nEND OF ITERATION",
            "x IS \"ab\" * 900000000",
    })
    void limits(String source) {
        assertEquals(ImpedimentCode.SCRUM_RUNTIME_LIMIT_001,
                assertThrows(ScrumRuntimeException.class, () -> rehearse(source, rehearsal())).getImpedimentCode());
    }

    @Test
    void timeLimit() {
        Rehearsal rehearsal = new Rehearsal(Long.MAX_VALUE, Duration.ofMillis(50));
        assertTrue(assertThrows(ScrumRuntimeException.class, () -> rehearse("I WANT TO ITERATE true\nEND OF ITERATION", rehearsal))
                .getMessage().contains("seconds"));
    }

    @Test
    void timeBeforeTheRunDoesNotCount() throws Exception {
        Rehearsal rehearsal = new Rehearsal(100, Duration.ofMillis(400));
        Thread.sleep(500);
        assertEquals("1", rehearse("SAY 1", rehearsal));
    }

    private static final String INVOICE = """
            USER STORY "Total" USING [ amount, vat ]
                RETURN ANSWER amount + amount * vat / 100
            END OF STORY
            USER STORY "Greet"
                ASK name
                SAY "Hello " AND name
            END OF STORY
            SAY "the program itself"
            """;

    @Test
    void criteriaThatAreMet() throws Exception {
        String source = INVOICE + """
                ACCEPTANCE CRITERIA "21% is added"
                    GIVEN amount IS 100
                    AND vat IS 21
                    WHEN total IS Total USING [ amount, vat ]
                    THEN total = 121
                    AND total > amount AND !(total = 5)
                END OF CRITERIA

                ACCEPTANCE CRITERIA "It greets by name"
                    GIVEN ANSWER name IS "Ann"
                    WHEN Greet USING []
                    THEN SAYS "Hello Ann"
                END OF CRITERIA
                """;
        String output = outputOf(() -> {
            List<ScrumLanguage.Result> results = test(source);
            assertEquals(List.of("21% is added", "It greets by name"), results.stream().map(ScrumLanguage.Result::name).toList());
            results.forEach(result -> assertNull(result.impediment(), result.name()));
        });
        assertEquals("", output, "a test only shows its results");
        assertEquals("the program itself", run(source), "a normal run skips the criteria");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "THEN 1 + 1 = 3            | One side is `2` and the other is `3`",
            "THEN true = false         | One side is `true` and the other is `false`",
            "THEN 1 = 1 AND 1 = 2      | The answer is false",
            "THEN SAYS \"hi\"          | Nothing was said",
            "THEN 5                    | true or false",
            "THEN 1 / 0 = 1            | Division by zero",
    })
    void criteriaThatAreNotMet(String line, String message) throws Exception {
        ScrumRuntimeException problem = notDone("ACCEPTANCE CRITERIA \"A\"\n    " + line + "\nEND OF CRITERIA");
        assertEquals(2, problem.getLine());
        assertTrue(problem.getMessage().contains(message), problem.getMessage());
    }

    @Test
    void oneFailureDoesNotStopTheOthersAndNothingIsShared() throws Exception {
        List<ScrumLanguage.Result> results = test("""
                ACCEPTANCE CRITERIA "never ends"
                    GIVEN x IS 1
                    WHEN I WANT TO ITERATE true
                    END OF ITERATION
                    THEN x = 1
                END OF CRITERIA
                ACCEPTANCE CRITERIA "fine"
                    GIVEN x IS 2
                    THEN x = 2
                END OF CRITERIA
                """);
        assertEquals(ImpedimentCode.SCRUM_RUNTIME_LIMIT_001, results.get(0).impediment().getImpedimentCode());
        assertNull(results.get(1).impediment());
    }

    @Test
    void criteriaDoNotSeeTheProgram() throws Exception {
        var program = program("x IS 1\nACCEPTANCE CRITERIA \"A\"\nTHEN x = 1\nEND OF CRITERIA");
        assertEquals(3, assertThrows(ScrumRuntimeException.class, () -> new ScrumLanguage().validate(program)).getLine());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "ACCEPTANCE CRITERIA \"A\"~GIVEN x IS 1~END OF CRITERIA                                | has no THEN",
            "ACCEPTANCE CRITERIA \"A\"~GIVEN x IS 1                                                | has no END OF CRITERIA",
            "ACCEPTANCE CRITERIA \"A\"~GIVN x IS 1~THEN true~END OF CRITERIA                       | not with `GIVN`",
            "ACCEPTANCE CRITERIA \"A\"~GIVEN~THEN true~END OF CRITERIA                             | GIVEN",
            "EPIC \"E\"~ACCEPTANCE CRITERIA \"A\"~THEN true~END OF CRITERIA~END OF EPIC            | belong outside",
    })
    void unfinishedCriteria(String source, String message) throws Exception {
        var program = program(source.replace('~', '\n'));
        SyntaxException problem = assertThrows(SyntaxException.class, () -> new ScrumLanguage().validate(program));
        assertTrue(problem.getMessage().contains(message), problem.getMessage());
    }

    @Test
    void theWordsAreStillNames() throws Exception {
        assertEquals("1\n2\n3\n4", run("GIVEN IS 1\nTHEN IS 2\nSAYS IS 3\nANSWER IS 4\nSAY GIVEN\nSAY THEN\nSAY SAYS\nSAY ANSWER"));
        test("""
                ACCEPTANCE CRITERIA "names"
                    GIVEN ANSWER IS 1
                    AND SAYS IS 2
                    THEN ANSWER + 1 = SAYS
                    AND SAYS = 2
                END OF CRITERIA
                """).forEach(result -> assertNull(result.impediment()));
    }
}
