package scrum;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import scrum.exception.SyntaxException;

import java.io.*;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test suite for the Scrum programming language implementation.
 * 
 * This class contains comprehensive integration tests that verify the execution
 * of various Scrum language example programs including:
 * - Basic console output and input handling
 * - Control flow and conditional logic
 * - Data structure operations and algorithms
 * - API definition and endpoint simulation
 * - Interactive user input scenarios
 * 
 * Each test executes a complete Scrum program file and validates the expected
 * output against actual execution results.
 */
class ScrumLanguageTest {

    public static final String BASE_PATH = "development/examples/";
    public static final String HELLO_WORLD_SCRUM = BASE_PATH + "HelloWorld.scrum";
    public static final String TEXT_INPUT_SCRUM = BASE_PATH + "TextInput.scrum";
    public static final String ODD_OR_NOT_SCRUM = BASE_PATH + "OddOrNot.scrum";
    public static final String SEARCH_BACKLOG_SCRUM = BASE_PATH + "SearchBacklog.scrum";
    public static final String API_EXAMPLE_SCRUM = BASE_PATH + "ApiExample.scrum";
    public static final String EXECUTABLE_API_EXAMPLE_SCRUM = BASE_PATH + "ExecutableApiExample.scrum";
    public static final String SIMPLE_AGE_API_SCRUM = BASE_PATH + "SimpleAgeApi.scrum";
    public static final String AGE_CALCULATOR_API_SCRUM = BASE_PATH + "AgeCalculatorApi.scrum";
    
    // Intent examples
    public static final String INTENT_COMPUTE_BIRTH_YEAR_SCRUM = BASE_PATH + "IntentComputeBirthYear.scrum";

    /**
     * Hello World example, will simply print out 'Hello world!' to the console.
     */
    @Test
    void helloWorldStoryTest() throws URISyntaxException, IOException {
        runScrumCodeWithoutInput(HELLO_WORLD_SCRUM, "Hello world!\r\n");
    }

    @Test
    void textInputTest() throws URISyntaxException, IOException {
        String input = "Writing Scrum!";
        String output =   "Enter \"textForInput\" >>> "+input+"\r\n";
        runScrumCodeWithInput(TEXT_INPUT_SCRUM,input, output);
    }

    @Test
    void oddOrNotTest() throws URISyntaxException, IOException {
        String input = "5";
        String output =   "Enter \"numberForInput\" >>> "+input+" is an odd number!\r\n";
        runScrumCodeWithInput(ODD_OR_NOT_SCRUM,input, output);

        input = "10";
        output =   "Enter \"numberForInput\" >>> "+input+" is an even number!\r\n";
        runScrumCodeWithInput(ODD_OR_NOT_SCRUM,input, output);
    }

    @Test
    void searchBacklogTest() throws URISyntaxException, IOException {
        runScrumCodeWithoutInput(SEARCH_BACKLOG_SCRUM, "[-1, 40, -3, 20]\r\n" +
                "false\r\n" +
                "[-3, -1, 20, 40]\r\n" +
                "true\r\n");
    }

    /**
     * API Example - Demonstrates API definitions with multiple endpoints
     */
    @Test
    void apiExampleTest() throws URISyntaxException, IOException {
        runScrumCodeWithoutInput(API_EXAMPLE_SCRUM, "API definitions loaded successfully!\r\n");
    }

    /**
     * Executable API Example - Demonstrates executable endpoints with WHEN REQUEST blocks
     */
    @Test
    void executableApiExampleTest() throws URISyntaxException, IOException {
        String expectedOutput = "Greeting API with executable endpoints defined successfully!\r\n" +
                "\r\n" +
                "The API has 2 endpoints with WHEN REQUEST blocks:\r\n" +
                "  1. GET /hello/{name}\r\n" +
                "  2. GET /welcome/{user}/{role}\r\n" +
                "\r\n" +
                "Each endpoint contains executable logic that runs when invoked.\r\n";
        runScrumCodeWithoutInput(EXECUTABLE_API_EXAMPLE_SCRUM, expectedOutput);
    }

    /**
     * Simple Age API - Interactive age calculator with formatted output
     */
    @Test
    void simpleAgeApiTest() throws URISyntaxException, IOException {
        String input = "1990";
        String expectedOutput = "┌─────────────────────────────────────┐\r\n" +
                "│   Age Calculator API v1.0           │\r\n" +
                "│   Endpoint: GET /api/age/{year}     │\r\n" +
                "└─────────────────────────────────────┘\r\n" +
                "\r\n" +
                "Please enter your birth year:\r\n" +
                "Enter \"birthYear\" >>> \r\n" +
                "Calling API endpoint...\r\n" +
                "   GET /api/age/1990\r\n" +
                "\r\n" +
                "API Response received!\r\n" +
                "\r\n" +
                "┌─────────────────────────┐\r\n" +
                "│                         │\r\n" +
                "│      Your Age: 34       │\r\n" +
                "│                         │\r\n" +
                "└─────────────────────────┘\r\n";
        runScrumCodeWithInput(SIMPLE_AGE_API_SCRUM, input, expectedOutput);
    }

    /**
     * Age Calculator API - Full demo with age calculation and life stage determination
     */
    @Test
    void ageCalculatorApiTest() throws URISyntaxException, IOException {
        String input = "1990\n2024";
        String expectedOutput = "=== Age Calculator API Demo ===\r\n" +
                "\r\n" +
                "Enter your birth year:\r\n" +
                "Enter \"userBirthYear\" >>> Enter current year (e.g., 2024):\r\n" +
                "Enter \"userCurrentYear\" >>> \r\n" +
                "--- Simulating API Call: GET /api/calculator/age/\r\n" +
                "1990\r\n" +
                "?currentYear=\r\n" +
                "2024\r\n" +
                "---\r\n" +
                "\r\n" +
                "Birth Year: \r\n" +
                "1990\r\n" +
                "Current Year: \r\n" +
                "2024\r\n" +
                "Calculated Age: \r\n" +
                "34\r\n" +
                "\r\n" +
                "--- Simulating API Call: GET /api/calculator/lifestage/\r\n" +
                "34\r\n" +
                "---\r\n" +
                "\r\n" +
                "\r\n" +
                "=== API Response ===\r\n" +
                "Age: \r\n" +
                "34\r\n" +
                "Life Stage: \r\n" +
                "Adult\r\n" +
                "\r\n" +
                "Thank you for using the Age Calculator API!\r\n";
        runScrumCodeWithInput(AGE_CALCULATOR_API_SCRUM, input, expectedOutput);
    }

    /**
     * Age Calculator API - Test child life stage
     */
    @Test
    void ageCalculatorApiChildTest() throws URISyntaxException, IOException {
        String input = "2015\n2024";
        runScrumCodeExpectingLifeStage(AGE_CALCULATOR_API_SCRUM, input, "Child");
    }

    /**
     * Age Calculator API - Test teenager life stage
     */
    @Test
    void ageCalculatorApiTeenagerTest() throws URISyntaxException, IOException {
        String input = "2010\n2024";
        runScrumCodeExpectingLifeStage(AGE_CALCULATOR_API_SCRUM, input, "Teenager");
    }

    /**
     * Age Calculator API - Test senior life stage
     */
    @Test
    void ageCalculatorApiSeniorTest() throws URISyntaxException, IOException {
        String input = "1950\n2024";
        runScrumCodeExpectingLifeStage(AGE_CALCULATOR_API_SCRUM, input, "Senior");
    }

    private void runScrumCodeExpectingLifeStage(String scrumCodeFile, String input, String expectedLifeStage) throws URISyntaxException, IOException {
        Path path = Paths.get(scrumCodeFile);

        try (InputStream in = new ByteArrayInputStream(input.getBytes());
             ByteArrayOutputStream baos = new ByteArrayOutputStream();
             PrintStream out = new PrintStream(baos)) {

            System.setIn(in);
            System.setOut(out);

            ScrumLanguage lang = new ScrumLanguage();
            lang.execute(path);

            String output = baos.toString();
            assertEquals(true, normalize(output).contains("Life Stage: \n" + expectedLifeStage),
                    "Expected life stage '" + expectedLifeStage + "' but got output: " + output);
        }
    }

    /** SAY uses the line ending of the operating system. */
    private static String normalize(String text) {
        return text.replace("\r\n", "\n");
    }

    private void runScrumCodeWithInput(String scrumCodeFile, String input, String output) throws URISyntaxException, IOException {
        Path path = Paths.get(scrumCodeFile);

        try (InputStream in = new ByteArrayInputStream(input.getBytes());
             ByteArrayOutputStream baos = new ByteArrayOutputStream();
             PrintStream out = new PrintStream(baos)) {

            System.setIn(in);
            System.setOut(out);

            ScrumLanguage lang = new ScrumLanguage();
            lang.execute(path);

            assertEquals(normalize(output), normalize(baos.toString()));
        }
    }

    private void runScrumCodeWithoutInput(String scrumCodeFile, String output) throws URISyntaxException, IOException {
        Path path = Paths.get(scrumCodeFile);

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PrintStream out = new PrintStream(baos)) {
            System.setOut(out);

            ScrumLanguage lang = new ScrumLanguage();
            lang.execute(path);

            assertEquals(normalize(output), normalize(baos.toString()));
        }
    }

    /** Documented operators that used to crash or do nothing. */
    @Test
    void notEqualsNotAndAddingTest(@TempDir Path folder) throws Exception {
        Path program = folder.resolve("Operators.scrum");
        Files.writeString(program, """
                a IS 1
                IF a != 2
                    SAY "not equal"
                END IF
                IF !false
                    SAY "not"
                END IF
                items IS { 1 }
                items ADDING 2
                SAY items
                """);
        runScrumCodeWithoutInput(program.toString(), "not equal\nnot\n[1, 2]\n");
    }

    @Test
    void invoiceExampleMeetsItsCriteria() throws Exception {
        runScrumCodeWithoutInput(BASE_PATH + "Invoice.scrum", "Invoice for Ann: 121\nInvoice for José: 60.5\nRevenue: 181.5\n");
        var results = new ScrumLanguage().test(Path.of(BASE_PATH + "Invoice.scrum"), 10_000, java.time.Duration.ofSeconds(5));
        assertEquals(2, results.size());
        results.forEach(result -> assertEquals(null, result.impediment(), result.name()));
    }

    @Test
    void teamLineIsAComment(@TempDir Path folder) throws Exception {
        Path program = folder.resolve("Team.scrum");
        Files.writeString(program, "#TEAM claude, ollama\nSAY \"no AI needed\"\n");
        runScrumCodeWithoutInput(program.toString(), "no AI needed\n");
    }

    @Test
    void unknownOperatorIsASyntaxError(@TempDir Path folder) throws Exception {
        Path program = folder.resolve("Unknown.scrum");
        Files.writeString(program, "SAY 1 == 1\n");
        assertThrows(SyntaxException.class, () -> new ScrumLanguage().execute(program));
    }

    @Test
    void validateFindsWhatExecutionSilentlySkips(@TempDir Path folder) throws Exception {
        Path program = folder.resolve("Trailing.scrum");
        Files.writeString(program, "SAY 1\n\"left over\"\nSAY 2\n");
        assertThrows(SyntaxException.class, () -> new ScrumLanguage().validate(program));
    }

    @Test
    void allExamplesAreValid() throws Exception {
        try (var files = Files.list(Path.of(BASE_PATH))) {
            for (Path file : files.filter(f -> f.toString().endsWith(".scrum")).toList()) {
                assertDoesNotThrow(() -> new ScrumLanguage().validate(file), file.toString());
            }
        }
    }

    /** Needs a running Ollama; asks a real model, so it only runs with SCRUM_LIVE_TESTS=true. */
    @Test
    @EnabledIfEnvironmentVariable(named = "SCRUM_LIVE_TESTS", matches = "true")
    void intentWithRealModelTest(@TempDir Path directory) throws Exception {
        // A copy: the generated code is remembered next to the program, and the next test has to ask again.
        Path program = Files.copy(Paths.get(INTENT_COMPUTE_BIRTH_YEAR_SCRUM), directory.resolve("age.scrum"));
        try (InputStream in = new ByteArrayInputStream("30\n".getBytes());
             ByteArrayOutputStream baos = new ByteArrayOutputStream();
             PrintStream out = new PrintStream(baos)) {
            System.setIn(in);
            System.setOut(out);
            new ScrumLanguage().execute(program);
            String birthYear = String.valueOf(java.time.LocalDate.now().getYear() - 30);
            assertTrue(baos.toString().contains(birthYear), baos.toString());
        }
    }

    /** A harder one: an existing variable, iteration, condition and total, with the intent inside an IF. */
    @Test
    @EnabledIfEnvironmentVariable(named = "SCRUM_LIVE_TESTS", matches = "true")
    void nestedIntentWithRealModelTest(@TempDir Path directory) throws Exception {
        Path program = Files.writeString(directory.resolve("nested.scrum"), """
                numbers IS { 4, 7, 10 }
                IF numbers{0} = 4
                    #INTENT
                    The variable numbers is an existing backlog with 3 numbers.
                    Go over it and say "even" or "odd" for each number. At the end, say the total of the numbers.
                    #END INTENT
                END IF
                """);
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             PrintStream out = new PrintStream(baos)) {
            System.setOut(out);
            new ScrumLanguage().execute(program);
            String output = baos.toString();
            assertTrue(output.contains("even") && output.contains("odd") && output.contains("21"), output);
        }
    }
}
