package scrum.preprocessor;

import org.junit.jupiter.api.Test;
import scrum.LexicalParser;
import scrum.exception.TokenException;
import scrum.preprocessor.llm.LLMException;
import scrum.preprocessor.llm.LLMProvider;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class IntentPreprocessorTest {

    private static final String PROGRAM = """
            USER STORY "Greeting"
                #INTENT
                Say hello, 100% friendly
                #END INTENT
            END OF STORY
            Greeting USING []
            """;

    /** Gives the prepared answers one by one; a null answer is a failure. */
    private static class Stub implements LLMProvider {
        final Deque<String> answers = new ArrayDeque<>();
        final List<String> prompts = new ArrayList<>();
        final boolean broken;

        Stub(String... answers) {
            this.answers.addAll(List.of(answers));
            this.broken = answers.length == 0;
        }

        @Override
        public String generate(String prompt) throws LLMException {
            prompts.add(prompt);
            if (broken) {
                throw new LLMException("stub is out of quota");
            }
            return answers.size() > 1 ? answers.pop() : answers.peek();
        }

        @Override
        public String getProviderName() {
            return "stub";
        }
    }

    private static String refine(String source, LLMProvider... team) throws IntentPreprocessorException {
        return new IntentPreprocessor(List.of(team)).refine(source);
    }

    @Test
    void replacesIntentWithGeneratedCodeAndKeepsIndentation() throws Exception {
        assertEquals("""
                USER STORY "Greeting"
                    SAY "Hello"
                    SAY "World"
                END OF STORY
                Greeting USING []
                """, refine(PROGRAM, new Stub("SAY \"Hello\"\nSAY \"World\"")));
    }

    @Test
    void worksInsideConditionsAndEndpoints() throws Exception {
        String refined = refine("""
                IF 1 = 1
                    #INTENT
                    one
                    #END INTENT
                END IF
                I WANT TO DEFINE API "A"
                    I WANT TO DEFINE ENDPOINT "E"
                        WHEN REQUEST
                            #INTENT
                            two
                            #END INTENT
                        END WHEN
                    END OF ENDPOINT
                END OF API
                """, new Stub("SAY 1", "SAY 2"));
        assertTrue(refined.contains("    SAY 1\nEND IF"), refined);
        assertTrue(refined.contains("            SAY 2\n        END WHEN"), refined);
    }

    @Test
    void ignoresIntentInCommentsAndTexts() throws Exception {
        String source = "#REVIEW an #INTENT is explained here\nSAY \"#INTENT x #END INTENT\"\n";
        assertFalse(IntentPreprocessor.hasIntents(source));
        assertEquals(source, refine(source));
    }

    @Test
    void emptyIntentNeedsNoProvider() throws Exception {
        assertEquals("SAY 1\n\n", refine("SAY 1\n#INTENT\n#END INTENT\n"));
    }

    @Test
    void removesReasoningMarkdownAndStoryWrapper() {
        assertEquals("SAY 1\nSAY 2", IntentPreprocessor.clean("""
                <think>SAY nothing</think>
                Here you go:
                ```scrum
                USER STORY "Wrapped"
                    SAY 1
                    SAY 2
                END OF STORY
                ```
                Enjoy!"""));
    }

    @Test
    void retriesWithFeedbackWhenTheCodeIsInvalid() throws Exception {
        Stub provider = new Stub("ASK \"Your age?\" AS age", "ASK age");
        assertTrue(refine(PROGRAM, provider).contains("ASK age\n"));
        assertEquals(2, provider.prompts.size());
        assertTrue(provider.prompts.get(1).contains("Problem: "), provider.prompts.get(1));
    }

    @Test
    void fallsBackWhenAProviderFailsAndDoesNotAskItAgain() throws Exception {
        Stub broken = new Stub();
        String refined = refine(PROGRAM + PROGRAM, broken, new Stub("SAY \"backup\""));
        assertEquals(2, refined.split("SAY \"backup\"", -1).length - 1);
        assertEquals(1, broken.prompts.size());
    }

    @Test
    void fallsBackWhenAProviderKeepsWritingInvalidCode() throws Exception {
        Stub confused = new Stub("print('hello')");
        assertTrue(refine(PROGRAM, confused, new Stub("SAY \"backup\"")).contains("backup"));
        assertEquals(3, confused.prompts.size());
    }

    @Test
    void explainsWhyNobodyCouldRefineTheIntent() {
        var ex = assertThrows(IntentPreprocessorException.class, () -> refine(PROGRAM, new Stub(), new Stub("oops(")));
        assertTrue(ex.getMessage().contains("out of quota"), ex.getMessage());
        assertTrue(ex.getMessage().contains("no valid SCRUM after 3 attempts"), ex.getMessage());
    }

    @Test
    void rejectsCodeThatWouldNotRunInsideAStory() {
        for (String code : List.of("", "SAY 1\n\"left over\"", "EPIC \"X\"\nEND OF EPIC", "SAY 1 +", "SAY (1", "IF true\nSAY 1",
                "END OF STORY", "SAY 1 == 1")) {
            assertTrue(IntentPreprocessor.findProblem(code).isPresent(), code);
        }
    }

    @Test
    void everyExampleInThePromptIsValidScrum() {
        Matcher example = Pattern.compile("(?s)```scrum\\R(.*?)```").matcher(IntentPreprocessor.buildPrompt("x"));
        int count = 0;
        while (example.find()) {
            count++;
            assertEquals(java.util.Optional.empty(), IntentPreprocessor.findProblem(example.group(1)), example.group(1));
        }
        assertEquals(3, count);
    }

    @Test
    void promptContainsTheIntentLiterally() {
        String prompt = IntentPreprocessor.buildPrompt("50% off, costs $1 \\ %s");
        assertTrue(prompt.contains("50% off, costs $1 \\ %s"));
        assertFalse(prompt.contains("{{"));
    }

    @Test
    void readsTheTeamLine() {
        assertEquals("claude, ollama", IntentPreprocessor.teamOf("#SPRINTGOAL x\r\n#TEAM claude, ollama\r\n").trim());
        assertNull(IntentPreprocessor.teamOf("#INTENT\n#TEAM claude\n#END INTENT"));
    }

    @Test
    void missingEndIntentIsReported() {
        assertThrows(TokenException.class, () -> new LexicalParser("#INTENT\nSome text").parse());
    }

    @Test
    void shippedIntentExamplesHaveIntents() throws Exception {
        for (String name : List.of("IntentComputeBirthYear", "IntentBirthYearApi")) {
            assertTrue(IntentPreprocessor.hasIntents(Files.readString(Path.of("development/examples", name + ".scrum"))));
        }
    }
}
