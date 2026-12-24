package scrum;

import scrum.context.Rehearsal;
import scrum.exception.ImpedimentCode;
import scrum.exception.ImpedimentFormatter;
import scrum.exception.ScrumRuntimeException;
import scrum.exception.SyntaxException;
import scrum.exception.TokenException;
import scrum.preprocessor.IntentPreprocessorException;
import scrum.preprocessor.llm.LLMProvider;
import scrum.preprocessor.llm.Team;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Scanner;
import java.util.stream.Stream;

public class Scrum {

    /** The options that go together with a program, and what is left on the command line. */
    private record Options(String command, String file, boolean fresh, long steps, Duration time, List<String> answers) {
    }

    public static void main(String[] args) {
        if (args.length == 0) {
            printUsage();
            System.exit(1);
        }
        Options options = null;
        try {
            options = parse(args);
        } catch (IllegalArgumentException problem) {
            System.err.println("Error: " + problem.getMessage());
            printUsage();
            System.exit(1);
        }
        switch (options.command()) {
            case "--version" -> printVersion();
            case "--help" -> printHelp();
            case "--examples" -> showExamples();
            case "--team" -> showTeam();
            case "--setup" -> setup();
            default -> System.exit(work(options) ? 0 : 1);
        }
    }

    private static Options parse(String[] args) {
        String command = "";
        String file = null;
        boolean fresh = false;
        long steps = Rehearsal.DEFAULT_STEPS;
        Duration time = Rehearsal.DEFAULT_TIME;
        List<String> answers = new ArrayList<>();
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (file != null && !arg.startsWith("--")) {
                if (!command.equals("--rehearse") || !arg.contains("="))
                    throw new IllegalArgumentException("do not know what to do with " + arg);
                answers.add(arg);
                continue;
            }
            switch (arg) {
                case "--fresh" -> fresh = true;
                case "--steps" -> steps = number(args, ++i);
                case "--seconds" -> time = Duration.ofSeconds(Math.min(number(args, ++i), 86_400));
                case "--debug", "-d" -> System.setProperty("scrum.debug", "true");
                default -> {
                    if (!arg.startsWith("-")) {
                        file = arg;
                    } else {
                        if (!command.isEmpty())
                            throw new IllegalArgumentException("use " + command + " or " + arg + ", not both");
                        command = command(arg);
                    }
                }
            }
        }
        boolean needsFile = !List.of("--version", "--help", "--examples", "--team", "--setup").contains(command);
        if (needsFile && file == null)
            throw new IllegalArgumentException((command.isEmpty() ? args[0] : command) + " requires a filename argument");
        return new Options(command, file, fresh, steps, time, answers);
    }

    private static String command(String option) {
        return switch (option) {
            case "--version", "-v" -> "--version";
            case "--help", "-h" -> "--help";
            case "--team", "-t" -> "--team";
            case "--validate", "--syntax-check", "-c" -> "--validate";
            case "--refine", "-r" -> "--refine";
            case "--examples", "--setup", "--rehearse", "--test" -> option;
            default -> throw new IllegalArgumentException("unknown option " + option);
        };
    }

    private static long number(String[] args, int index) {
        if (index < args.length && args[index].matches("[1-9]\\d{0,11}"))
            return Long.parseLong(args[index]);
        throw new IllegalArgumentException(args[index - 1] + " needs a whole number above 0");
    }

    private static void printUsage() {
        System.out.println("""
                Usage: scrum [OPTION] <filename>

                  scrum app.scrum               Run a program
                  scrum --validate app.scrum    Check the program without running           (-c)
                  scrum --rehearse app.scrum    Run it with prepared answers and limits
                  scrum --test app.scrum        Check its ACCEPTANCE CRITERIA
                  scrum --refine app.scrum      Print the program with each #INTENT
                                                replaced by generated code                  (-r)

                  --fresh                       Ask the AI again for every #INTENT
                  --steps N, --seconds N        The limits of --rehearse and --test
                  --debug                       Show full stack traces on errors            (-d)

                  scrum --setup                 Choose the AI providers
                  scrum --team                  Show the AI providers and who is available  (-t)
                  scrum --examples              Show the example programs
                  scrum --version               Show version information                    (-v)
                  scrum --help                  Show this help                              (-h)""");
    }

    private static void printHelp() {
        System.out.println("SCRUM Programming Language\n");
        printUsage();
        System.out.println("""

                Choose who writes the code for an #INTENT with SCRUM_TEAM, for example:
                  SCRUM_TEAM=claude,ollama      ask Claude first, then a local model

                Documentation: https://github.com/janvanwassenhove/scrum/tree/master/docs
                Issues:        https://github.com/janvanwassenhove/scrum/issues""");
    }

    private static void showTeam() {
        try {
            Team team = new Team();
            System.out.println("The SCRUM team (AI providers for #INTENT)\n");
            for (String name : team.memberNames()) {
                LLMProvider provider = team.provider(name);
                System.out.printf("  %-45s %s%n", provider.getProviderName(), provider.impediment().orElse("READY"));
            }
            System.out.println("\nAsked for an #INTENT, in this order:");
            List<LLMProvider> order = team.assemble(null);
            for (LLMProvider provider : order) {
                System.out.printf("  %-45s %s%n", provider.getProviderName(), provider.impediment().orElse("READY"));
            }
            System.out.println("\nChange the order with " + Team.TEAM_ENV + "=name,name or in " + team.getUserFile());
        } catch (IllegalArgumentException ex) {
            printIntentImpediment(ex);
            System.exit(1);
        }
    }

    private static void setup() {
        try {
            Setup.run(new Team(), new Scanner(System.in));
        } catch (IllegalArgumentException | IOException ex) {
            System.err.println("SCRUM IMPEDIMENT: " + ex.getMessage());
            System.exit(1);
        }
    }

    /** Do something with a program. */
    private static boolean work(Options options) {
        Path file = Path.of(options.file());
        ScrumLanguage language = new ScrumLanguage();
        language.setFresh(options.fresh());
        try {
            switch (options.command()) {
                case "--validate" -> {
                    language.validate(file);
                    System.out.println("BACKLOG ITEM READY: no errors in " + options.file());
                }
                case "--refine" -> System.out.print(language.refine(file));
                case "--rehearse" -> rehearse(language, file, options);
                case "--test" -> {
                    return test(language, file, options);
                }
                default -> language.execute(file);
            }
            return true;
        } catch (Exception ex) {
            report(ex, options.file());
            return false;
        }
    }

    private static void rehearse(ScrumLanguage language, Path file, Options options) throws IOException {
        Rehearsal rehearsal = new Rehearsal(options.steps(), options.time());
        Path answers = file.resolveSibling(file.getFileName().toString().replaceFirst("\\.scrum$", "") + ".answers");
        for (String answer : options.answers())
            rehearsal.prepareAnswer(answer.substring(0, answer.indexOf('=')).strip(), answer.substring(answer.indexOf('=') + 1).strip());
        if (options.answers().isEmpty() && Files.isRegularFile(answers)) {
            int number = 0;
            for (String line : Files.readAllLines(answers)) {
                number++;
                if (line.isBlank() || line.strip().startsWith("#"))
                    continue;
                String[] parts = line.strip().split("\\s+IS\\s+", 2);
                if (parts.length < 2)
                    throw new IOException(answers + ", line " + number + ": write an answer as  age IS 30");
                rehearsal.prepareAnswer(parts[0], parts[1]);
            }
        }
        try {
            language.rehearse(file, rehearsal);
        } catch (ScrumRuntimeException impediment) {
            if (impediment.getImpedimentCode() == ImpedimentCode.SCRUM_RUNTIME_ANSWER_001)
                System.err.println("\nPrepare answers in " + answers + ", one on each line, such as  age IS 30\n"
                        + "or on the command line:  scrum --rehearse " + options.file() + " age=30");
            throw impediment;
        } finally {
            System.err.printf("%nREHEARSAL REVIEW: %d steps in %d ms, %d answers used%n", rehearsal.getSteps(),
                    rehearsal.elapsed().toMillis(), rehearsal.getQuestions());
            rehearsal.getStories().forEach((story, times) ->
                    System.err.println("  USER STORY " + story + " ran " + times + (times == 1 ? " time" : " times")));
        }
    }

    private static boolean test(ScrumLanguage language, Path file, Options options) {
        List<ScrumLanguage.Result> results = language.test(file, options.steps(), options.time());
        if (results.isEmpty()) {
            System.err.println("There are no ACCEPTANCE CRITERIA in " + options.file());
            return false;
        }
        long met = results.stream().filter(result -> result.impediment() == null).count();
        for (ScrumLanguage.Result result : results) {
            System.out.println((result.impediment() == null ? "DONE      " : "NOT DONE  ") + result.name());
            if (result.impediment() != null) {
                System.out.println("          line " + result.impediment().getLine() + ": " + result.impediment().getSnippet());
                System.out.println("          " + result.impediment().getMessage());
            }
        }
        System.out.println("\n" + met + " of " + results.size() + " acceptance criteria are met");
        return met == results.size();
    }

    private static void showExamples() {
        String home = System.getenv("SCRUM_HOME");
        Path folder = Path.of(home == null ? "." : home, "examples");
        if (!Files.isDirectory(folder)) {
            System.out.println("Examples: https://github.com/janvanwassenhove/scrum/tree/master/development/examples");
            return;
        }
        System.out.println("Example programs in " + folder.toAbsolutePath().normalize() + "\n");
        try (Stream<Path> files = Files.list(folder)) {
            files.map(file -> file.getFileName().toString()).filter(name -> name.endsWith(".scrum")).sorted()
                    .forEach(name -> System.out.println("  " + name));
        } catch (IOException ex) {
            System.err.println("Cannot read " + folder);
        }
        System.out.println("\nRun one:  scrum \"" + folder.toAbsolutePath().normalize().resolve("HelloWorld.scrum") + "\"");
    }

    private static void printIntentImpediment(Exception ex) {
        System.err.print(ImpedimentFormatter.box("SCRUM IMPEDIMENT - INTENT COULD NOT BE REFINED"));
        System.err.println(ex.getMessage());
        System.err.println("\nIMPEDIMENT CODE: SCRUM-REFINEMENT-INTENT-001");
        if (System.getProperty("scrum.debug") != null) {
            ex.printStackTrace();
        }
    }

    private static void report(Exception ex, String filename) {
        switch (ex) {
            case ScrumRuntimeException impediment -> {
                System.err.println(ImpedimentFormatter.formatRuntimeImpediment(impediment));
                if (String.valueOf(impediment.getFileName()).endsWith(ScrumLanguage.REFINED))
                    System.err.println("Is generated code the problem? See it with --refine, change it in " + filename
                            + ".refined, or ask again with --fresh.\n");
            }
            case SyntaxException impediment -> System.err.println(ImpedimentFormatter.formatSyntaxImpediment(impediment));
            case TokenException impediment -> System.err.println(ImpedimentFormatter.formatTokenImpediment(impediment));
            case IntentPreprocessorException impediment -> {
                printIntentImpediment(impediment);
                return; // it prints its own stack trace
            }
            case java.nio.file.NoSuchFileException missing -> System.err.println("Error: file not found: " + missing.getMessage());
            case IOException problem -> System.err.println("Error: cannot read " + filename + ": " + problem.getMessage());
            default -> {
                System.err.print(ImpedimentFormatter.box("SCRUM IMPEDIMENT - UNEXPECTED TECHNICAL BLOCKER"));
                System.err.println("This story was blocked by an unexpected technical impediment.\n");
                System.err.println("IMPEDIMENT CODE: SCRUM-RUNTIME-UNKNOWN-001");
                System.err.println("ROOT CAUSE: " + ex.getClass().getSimpleName() + ": " + ex.getMessage() + "\n");
            }
        }
        if (System.getProperty("scrum.debug") != null) {
            System.err.println("\n--- FULL STACK TRACE (DEBUG MODE) ---");
            ex.printStackTrace();
        }
    }

    private static void printVersion() {
        Properties build = new Properties();
        try (InputStream in = Scrum.class.getResourceAsStream("/scrum/version.properties")) {
            build.load(in);
        } catch (IOException ex) {
            // Not worth failing over: the version shows up as unknown.
        }
        System.out.println("SCRUM Programming Language " + build.getProperty("version", "(unknown version)"));
        System.out.println();
        System.out.println("Built:       " + build.getProperty("built", "unknown"));
        System.out.println("Java:        " + System.getProperty("java.version") + " (" + System.getProperty("java.vendor") + ")");
        System.out.println("Java home:   " + System.getProperty("java.home"));
        System.out.println("SCRUM home:  " + (System.getenv("SCRUM_HOME") == null ? "(not set)" : System.getenv("SCRUM_HOME")));
        System.out.println();
        System.out.println("Copyright (c) 2023-2026 Jan Van Wassenhove");
    }
}
