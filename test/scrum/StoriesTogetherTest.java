package scrum;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import scrum.exception.ImpedimentCode;
import scrum.exception.ImpedimentFormatter;
import scrum.exception.PlanningException;
import scrum.exception.ScrumRuntimeException;
import scrum.exception.SyntaxException;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.*;

/** The agreements between stories and epics, and sprint planning, which checks them before anything runs. */
class StoriesTogetherTest extends ProgramTest {

    private static final String BILLING = """
            EPIC "Billing" USING [ vat ]
                sent IS 0
                USER STORY "Create invoice" USING [ amount ]
                    RETURN ANSWER amount + amount * vat / 100
                END OF STORY
                USER STORY "Send" USING [ amount ]
                    sent IS sent + 1
                    RETURN ANSWER Create_invoice USING [ amount ]
                END OF STORY
                USER STORY "Sent"
                    RETURN ANSWER sent
                END OF STORY
            END OF EPIC
            billing IS NEW Billing USING [ 21 ]
            """;

    private PlanningException planning(String source) throws Exception {
        var program = program(source);
        String[] output = new String[1];
        PlanningException[] problem = new PlanningException[1];
        output[0] = outputOf(() -> problem[0] = assertThrows(PlanningException.class, () -> new ScrumLanguage().execute(program)));
        assertEquals("", output[0], "nothing runs");
        assertThrows(PlanningException.class, () -> new ScrumLanguage().validate(program), "--validate finds it too");
        return problem[0];
    }

    @Test
    void storySharesTheNamesOfItsEpic() throws Exception {
        assertEquals("121\n2", run(BILLING + """
                SAY billing::Send USING [ 100 ]
                billing::Send USING [ 100 ]
                SAY billing::Sent USING []
                """));
    }

    @Test
    void everyEpicHasItsOwnNames() throws Exception {
        assertEquals("106\n121", run(BILLING + """
                cheap IS NEW Billing [ 6 ]
                SAY cheap::"Create invoice" USING [ 100 ]
                SAY billing::"Create invoice" USING [ 100 ]
                """));
    }

    @Test
    void storyDoesNotSeeTheNamesOfItsCaller() throws Exception {
        PlanningException problem = planning("""
                total IS 5
                SAY "start"
                USER STORY "Show"
                    SAY total
                END OF STORY
                Show USING []
                """);
        assertEquals(4, problem.getLine());
        assertTrue(problem.getMessage().contains("USER STORY \"Show\" USING [ total ]"), problem.getMessage());
    }

    @Test
    void storyDoesNotChangeTheNamesOfItsCaller() throws Exception {
        assertEquals("1\n5", run("""
                total IS 5
                USER STORY "Count"
                    total IS 1
                    SAY total
                END OF STORY
                Count USING []
                SAY total
                """));
    }

    @Test
    void storyOutsideAnEpicDoesNotSeeTheEpicThatCallsIt() throws Exception {
        assertEquals(ImpedimentCode.SCRUM_RUNTIME_NAME_001, planning("""
                USER STORY "Spy"
                    SAY secret
                END OF STORY
                EPIC "Vault"
                    secret IS 42
                    USER STORY "Open"
                        Spy USING []
                    END OF STORY
                END OF EPIC
                vault IS NEW Vault
                vault::Open USING []
                """).getImpedimentCode());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "Add USING [ 1 ]              | asks for 2: a, b. It gets 1",
            "Add USING [ 1, 2, 3 ]        | asks for 2: a, b. It gets 3",
            "x IS NEW Point               | asks for 1: x. It gets 0",
            "x IS NEW Point USING [ 1, 2 ]| asks for 1: x. It gets 2",
            "p::Move USING []             | asks for 1: step. It gets 0",
    })
    void storyGetsExactlyWhatItAsksFor(String line, String message) throws Exception {
        PlanningException problem = planning("""
                USER STORY "Add" USING [ a, b ]
                    RETURN ANSWER a + b
                END OF STORY
                EPIC "Point" USING [ x ]
                    USER STORY "Move" USING [ step ]
                        x IS x + step
                    END OF STORY
                END OF EPIC
                p IS NEW Point USING [ 1 ]
                """ + line);
        assertEquals(ImpedimentCode.SCRUM_RUNTIME_LINK_001, problem.getImpedimentCode());
        assertEquals(10, problem.getLine());
        assertTrue(problem.getMessage().contains(message), problem.getMessage());
    }

    @Test
    void wrongAnswersThatPlanningCannotSeeAreFoundWhileRunning() {
        ScrumRuntimeException problem = impediment("""
                EPIC "A"
                    USER STORY "Go" USING [ x ]
                    END OF STORY
                END OF EPIC
                EPIC "B"
                    USER STORY "Go"
                    END OF STORY
                END OF EPIC
                USER STORY "Start" USING [ epic ]
                    epic::Go USING []
                END OF STORY
                b IS NEW B
                Start USING [ b ]
                a IS NEW A
                Start USING [ a ]
                """);
        assertFalse(problem instanceof PlanningException);
        assertEquals(ImpedimentCode.SCRUM_RUNTIME_LINK_001, problem.getImpedimentCode());
        assertEquals(10, problem.getLine());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "Shw USING []       | Did you mean Show?",
            "x IS NEW Peson     | There is no EPIC Peson. Did you mean Person?",
            "p::Welk USING []   | EPIC Person has no USER STORY Welk. Did you mean Walk?",
            "p::Show USING []   | EPIC Person has no USER STORY Show",
            "Walk USING []      | belongs to EPIC Person",
            "Show               | does nothing on its own",
            "SAY Show           | run it with Show USING []",
            "SAY this           | nothing",
            "break              | inside an iteration",
    })
    void linksAreChecked(String line, String message) throws Exception {
        String source = """
                EPIC "Person"
                    USER STORY "Walk"
                    END OF STORY
                END OF EPIC
                USER STORY "Show"
                END OF STORY
                p IS NEW Person
                """ + line;
        if (message.equals("nothing")) { // only known while running
            assertEquals(8, impediment(source).getLine());
        } else if (line.equals("Show")) {
            assertTrue(assertThrows(SyntaxException.class, () -> run(source)).getMessage().contains(message));
        } else {
            PlanningException problem = planning(source);
            assertEquals(8, problem.getLine());
            assertTrue(problem.getMessage().contains(message), problem.getMessage());
        }
    }

    @Test
    void planningReportsEverythingAtOnce() throws Exception {
        PlanningException problem = planning("SAY \"start\"\nSAY a\nMissing USING []\ntotal IS 1\nSAY totl\n");
        assertEquals(java.util.List.of(2, 3, 5), problem.getProblems().stream().map(ScrumRuntimeException::getLine).toList());
        String text = ImpedimentFormatter.formatRuntimeImpediment(problem);
        assertTrue(text.contains("There are 3 impediments in Test.scrum"), text);
        assertTrue(text.contains("Did you mean total?"), text);
    }

    @Test
    void planningAcceptsWhatWorks() throws Exception {
        assertEquals("3\n2\nred\n1\ndone\n9", run("""
                IF 1 = 1
                    later IS 3
                    SAY later
                END IF
                EPIC "Car"
                    doors IS 2
                    USER STORY "Paint" USING [ new_color ]
                        this::color IS new_color
                        Help USING []
                    END OF STORY
                    USER STORY "Help"
                        SAY color
                    END OF STORY
                END OF EPIC
                car IS NEW Car
                SAY car::doors
                car::Paint USING [ "red" ]
                count IS 0
                I WANT TO ITERATE count < 3
                    count IS count + 1
                    IF count = 2
                        break
                    END IF
                    SAY count
                END OF ITERATION
                USER STORY "Outer"
                    USER STORY "Inner"
                        SAY "done"
                    END OF STORY
                    Inner USING []
                END OF STORY
                Outer USING []
                thing IS NEW Car
                thing IS 9
                SAY thing
                """));
    }

    @Test
    void epicCanGiveItselfToAnother() throws Exception {
        assertEquals("Ann", run("""
                EPIC "Person" USING [ name ]
                    USER STORY "Join" USING [ team ]
                        team::Welcome USING [ this ]
                    END OF STORY
                END OF EPIC
                EPIC "Team"
                    USER STORY "Welcome" USING [ person ]
                        SAY person::name
                    END OF STORY
                END OF EPIC
                ann IS NEW Person USING [ "Ann" ]
                team IS NEW Team
                ann::Join USING [ team ]
                """));
    }

    @ParameterizedTest
    @ValueSource(strings = {"USER STORY \"A b\"\nEND OF STORY\nUSER STORY \"A_b\"\nEND OF STORY",
            "EPIC \"A\"\n\nEND OF EPIC\n\nEPIC \"A\"\nEND OF EPIC", "USER STORY \"A\" USING [ x, x ]\nEND OF STORY"})
    void namesAreUnique(String source) throws Exception {
        var program = program(source);
        SyntaxException problem = assertThrows(SyntaxException.class, () -> new ScrumLanguage().validate(program));
        assertTrue(problem.getMessage().contains("There already is") || problem.getMessage().contains("twice"));
        assertTrue(problem.getLine() > 0);
    }

    @Test
    void namesWithSpaces() throws Exception {
        assertEquals("Hi Ann\nHi Bob\nok", run("""
                USER STORY "Say hello" USING [ name ]
                    SAY "Hi " AND name
                END OF STORY
                "Say hello" USING [ "Ann" ]
                Say_hello USING [ "Bob" ]
                EPIC "Big customer"
                    USER STORY "Pay now"
                        RETURN ANSWER "ok"
                    END OF STORY
                END OF EPIC
                customer IS NEW "Big customer"
                SAY customer::"Pay now" USING []
                """));
    }

    @Test
    void programThatOnlyDescribesSaysSo() throws Exception {
        PrintStream console = System.err;
        ByteArrayOutputStream errors = new ByteArrayOutputStream();
        try {
            System.setErr(new PrintStream(errors, true));
            assertEquals("", run("EPIC \"Shop\" USING [ city ]\nUSER STORY \"Open\"\nSAY 1\nEND OF STORY\nEND OF EPIC"));
        } finally {
            System.setErr(console);
        }
        assertTrue(errors.toString().contains("work IS NEW Shop USING [ city ]"), errors.toString());
        assertTrue(errors.toString().contains("work::Open USING []"), errors.toString());
    }

    @Test
    void storyWithoutAnAnswerGivesNull() throws Exception {
        assertEquals("null!", run("USER STORY \"Quiet\"\nEND OF STORY\nx IS Quiet USING []\nSAY x AND \"!\""));
    }

    @Test
    void unrefinedIntentsDoNotBlockTheCheck() throws Exception {
        var program = program("USER STORY \"A\"\n#INTENT\nmake x\n#END INTENT\nSAY x\nEND OF STORY\nA USING []");
        assertDoesNotThrow(() -> new ScrumLanguage().validate(program));
        var wrong = program("#INTENT\nmake x\n#END INTENT\nB USING []");
        assertThrows(PlanningException.class, () -> new ScrumLanguage().validate(wrong));
    }
}
