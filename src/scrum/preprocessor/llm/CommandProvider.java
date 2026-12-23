package scrum.preprocessor.llm;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Runs a program such as OpenCode: the prompt goes in on stdin, the answer comes back on stdout.
 * It runs in an empty temporary folder, because these programs tend to be agents that look around.
 */
class CommandProvider implements LLMProvider {

    private final TeamMember member;
    private final List<String> command;

    CommandProvider(TeamMember member) {
        this.member = member;
        this.command = new ArrayList<>(List.of(member.command().trim().split("\\s+")));
        if (member.model() != null && member.modelFlag() != null) {
            command.add(member.modelFlag());
            command.add(member.model());
        }
    }

    @Override
    public String getProviderName() {
        return member.toString();
    }

    @Override
    public Optional<String> impediment() {
        return findProgram(command.getFirst()).isPresent()
                ? Optional.empty()
                : Optional.of("the program '" + command.getFirst() + "' is not installed");
    }

    @Override
    public String generate(String prompt) throws LLMException {
        Path program = findProgram(command.getFirst())
                .orElseThrow(() -> new LLMException("the program '" + command.getFirst() + "' is not installed"));
        List<String> line = new ArrayList<>(command);
        line.set(0, program.toString());

        Path folder = null;
        Process process = null;
        try {
            folder = Files.createTempDirectory("scrum-intent");
            process = new ProcessBuilder(line).directory(folder.toFile()).start();
            Process running = process;
            CompletableFuture<String> answer = CompletableFuture.supplyAsync(() -> read(running.getInputStream()));
            CompletableFuture<String> errors = CompletableFuture.supplyAsync(() -> read(running.getErrorStream()));
            try (var in = process.getOutputStream()) {
                in.write(prompt.getBytes(StandardCharsets.UTF_8));
            } catch (IOException e) {
                // The program stopped before reading everything; its exit code tells why.
            }
            if (!process.waitFor(member.timeoutSeconds(), TimeUnit.SECONDS)) {
                throw new LLMException(member.name() + " did not answer in time. A higher SCRUM_LLM_TIMEOUT (seconds) may help.");
            }
            if (process.exitValue() != 0) {
                throw new LLMException(member.name() + " stopped with exit code " + process.exitValue() + ": " + errors.join().trim());
            }
            return answer.join();
        } catch (IOException e) {
            throw new LLMException("cannot run " + program + ": " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LLMException("interrupted while waiting for " + member.name(), e);
        } finally {
            if (process != null) {
                process.descendants().forEach(ProcessHandle::destroyForcibly);
                process.destroyForcibly();
            }
            if (folder != null) {
                folder.toFile().delete(); // only succeeds when empty, which is fine
            }
        }
    }

    private static String read(java.io.InputStream stream) {
        try (stream) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "";
        }
    }

    /** Look on the PATH ourselves: Java does not find scripts such as opencode.cmd on Windows. */
    private static Optional<Path> findProgram(String name) {
        boolean windows = File.separatorChar == '\\';
        List<String> endings = windows ? List.of(".exe", ".cmd", ".bat", "") : List.of("");
        List<String> folders = new ArrayList<>();
        if (new File(name).isAbsolute()) {
            folders.add("");
        } else {
            String path = System.getenv("PATH");
            folders.addAll(List.of((path == null ? "" : path).split(File.pathSeparator)));
        }
        for (String folder : folders) {
            for (String ending : endings) {
                File file = folder.isEmpty() ? new File(name + ending) : new File(folder, name + ending);
                if (file.isAbsolute() && file.isFile() && file.canExecute()) {
                    return Optional.of(file.toPath());
                }
            }
        }
        return Optional.empty();
    }
}
