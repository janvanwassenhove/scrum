package scrum;

import org.junit.jupiter.api.io.TempDir;
import scrum.exception.ScrumRuntimeException;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertThrows;

/** Runs small programs. */
abstract class ProgramTest {

    @TempDir
    Path folder;

    interface Action {
        void run() throws Exception;
    }

    Path program(String source) throws Exception {
        return Files.writeString(folder.resolve("Test.scrum"), source);
    }

    String run(String source) throws Exception {
        Path program = program(source);
        return outputOf(() -> new ScrumLanguage().execute(program));
    }

    ScrumRuntimeException impediment(String source) {
        return assertThrows(ScrumRuntimeException.class, () -> run(source));
    }

    static String outputOf(Action action) throws Exception {
        PrintStream console = System.out;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            System.setOut(out);
            action.run();
        } finally {
            System.setOut(console);
        }
        return output.toString(StandardCharsets.UTF_8).replace("\r\n", "\n").strip();
    }
}
