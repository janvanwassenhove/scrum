package scrum.preprocessor;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import scrum.preprocessor.llm.LLMProvider;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The code of an intent is kept next to the program. */
class IntentMemoryTest {

    private static final String PROGRAM = "USER STORY \"A\" USING [ name ]\n    #INTENT\n    Say hello\n    #END INTENT\nEND OF STORY\n";

    @TempDir
    Path folder;
    private Path program;
    private final List<String> prompts = new ArrayList<>();
    private String answer = "SAY \"Hello\"\nSAY 2";

    private final LLMProvider provider = new LLMProvider() {
        @Override
        public String generate(String prompt) {
            prompts.add(prompt);
            return answer;
        }

        @Override
        public String getProviderName() {
            return "stub";
        }
    };

    @BeforeEach
    void setUp() {
        program = folder.resolve("app.scrum");
    }

    private String refine(String source) throws Exception {
        return new IntentPreprocessor(List.of(provider), IntentMemory.of(program), false).refine(source);
    }

    private String remembered() throws Exception {
        return Files.readString(folder.resolve("app.scrum.refined"));
    }

    @Test
    void asksOnlyOnce() throws Exception {
        String first = refine(PROGRAM);
        answer = "SAY \"something else\"";
        assertEquals(first, refine(PROGRAM));
        assertEquals(first, refine(PROGRAM.replace("    Say hello", "  Say\n  hello")), "layout does not count");
        assertEquals(1, prompts.size());
        assertTrue(remembered().contains("> Say hello\nSAY \"Hello\"\nSAY 2\n"), remembered());
        assertTrue(remembered().contains(" by stub on "), remembered());
    }

    @Test
    void rememberedCodeNeedsNoProvider() throws Exception {
        String first = refine(PROGRAM);
        assertEquals(first, IntentPreprocessor.refineWithConfiguredTeam(PROGRAM, IntentMemory.of(program), false));
        assertEquals(first, IntentPreprocessor.refineFromMemory(PROGRAM, IntentMemory.of(program)));
    }

    @Test
    void withoutMemoryTheIntentStaysWhenNobodyMayBeAsked() {
        assertEquals(PROGRAM, IntentPreprocessor.refineFromMemory(PROGRAM, IntentMemory.of(program)));
        assertFalse(Files.exists(folder.resolve("app.scrum.refined")));
    }

    @Test
    void changedIntentIsAskedAgainAndTheOldOneIsDropped() throws Exception {
        refine(PROGRAM);
        answer = "SAY \"Bye\"";
        assertTrue(refine(PROGRAM.replace("hello", "goodbye")).contains("Bye"));
        assertEquals(2, prompts.size());
        assertFalse(remembered().contains("Hello"), remembered());
    }

    @Test
    void onlyTheNewIntentIsAsked() throws Exception {
        refine(PROGRAM);
        answer = "SAY 3";
        String refined = refine(PROGRAM + "#INTENT\nSay three\n#END INTENT\n");
        assertTrue(refined.contains("Hello") && refined.contains("\nSAY 3\n"), refined);
        assertEquals(2, prompts.size());
    }

    @Test
    void sameIntentTwiceIsOneQuestion() throws Exception {
        refine(PROGRAM + PROGRAM);
        assertEquals(1, prompts.size());
    }

    @Test
    void yourOwnChangesAreUsed() throws Exception {
        refine(PROGRAM);
        Files.writeString(folder.resolve("app.scrum.refined"), remembered().replace("SAY 2", "SAY \"mine\"").replace("\n", "\r\n"));
        assertTrue(refine(PROGRAM).contains("    SAY \"mine\"\n"));
        assertEquals(1, prompts.size());
    }

    @Test
    void codeThatIsNoLongerValidIsAskedAgain() throws Exception {
        refine(PROGRAM);
        Files.writeString(folder.resolve("app.scrum.refined"), remembered().replace("SAY 2", "SAY ("));
        assertTrue(refine(PROGRAM).contains("SAY 2"));
        assertEquals(2, prompts.size());
    }

    @Test
    void contextIsTheStoryAroundTheIntentAndOnlyOnRequest() throws Exception {
        String source = "secret IS 1\n" + PROGRAM + "SAY secret\n";
        refine(source);
        assertFalse(prompts.getFirst().contains("USING [ name ]"), "not without permission");
        assertFalse(prompts.getFirst().contains("{{"));
        new IntentPreprocessor(List.of(provider), IntentMemory.of(program), true).refine(source);
        assertEquals(2, prompts.size());
        String prompt = prompts.getLast();
        assertTrue(prompt.contains("USER STORY \"A\" USING [ name ]\n    <<HERE>>\nEND OF STORY"), prompt);
        assertFalse(prompt.contains("secret"), prompt);
    }
}
