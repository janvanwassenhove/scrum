package scrum;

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
import java.util.List;
import java.util.Properties;
import java.util.stream.Stream;

public class Scrum {

    public static void main(String[] args) {
        if (args.length == 0) {
            printUsage();
            System.exit(1);
        }
        switch (args[0]) {
            case "--version", "-v" -> printVersion();
            case "--help", "-h" -> printHelp();
            case "--examples" -> showExamples();
            case "--team", "-t" -> showTeam();
            case "--debug", "-d" -> {
                System.setProperty("scrum.debug", "true");
                executeFile(fileArgument(args));
            }
            case "--validate", "--syntax-check", "-c" -> validateSyntaxOnly(fileArgument(args));
            case "--refine", "-r" -> refine(fileArgument(args));
            default -> {
                if (args[0].startsWith("-")) {
                    System.err.println("Error: unknown option " + args[0]);
                    printUsage();
                    System.exit(1);
                }
                executeFile(args[0]);
            }
        }
    }

    private static String fileArgument(String[] args) {
        if (args.length < 2) {
            System.err.println("Error: " + args[0] + " requires a filename argument");
            printUsage();
            System.exit(1);
        }
        return args[1];
    }

    private static void printUsage() {
        System.out.println("""
                Usage: scrum [OPTION] <filename>

                  scrum app.scrum               Run a program
                  scrum --validate app.scrum    Check the syntax without running            (-c)
                  scrum --refine app.scrum      Print the program with each #INTENT
                                                replaced by generated code                  (-r)
                  scrum --debug app.scrum       Run with full stack traces on errors        (-d)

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

    private static void refine(String filename) {
        try {
            System.out.print(new ScrumLanguage().refine(Path.of(filename)));
        } catch (Exception ex) {
            printIntentImpediment(ex);
            System.exit(1);
        }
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
        System.err.println("""

                ╔════════════════════════════════════════════════════════════════╗
                ║  SCRUM IMPEDIMENT - INTENT COULD NOT BE REFINED                ║
                ╚════════════════════════════════════════════════════════════════╝
                """);
        System.err.println(ex instanceof java.nio.file.NoSuchFileException
                ? "File not found: " + ex.getMessage() : ex.getMessage());
        System.err.println("\nIMPEDIMENT CODE: SCRUM-REFINEMENT-INTENT-001");
        if (System.getProperty("scrum.debug") != null) {
            ex.printStackTrace();
        }
    }

    /**
     * Execute a SCRUM file
     */
    private static void executeFile(String filename) {
        ScrumLanguage lang = new ScrumLanguage();
        
        try {
            lang.execute(Path.of(filename));
        } catch (ScrumRuntimeException ex) {
            // Scrum-style runtime impediment
            System.err.println(ImpedimentFormatter.formatRuntimeImpediment(ex));
            
            // Optional: print full stack trace if debug flag is set
            if (System.getProperty("scrum.debug") != null) {
                System.err.println("\n--- FULL STACK TRACE (DEBUG MODE) ---");
                ex.printStackTrace();
            }
            System.exit(1);
        } catch (SyntaxException ex) {
            // Scrum-style syntax impediment
            System.err.println(ImpedimentFormatter.formatSyntaxImpediment(ex));
            
            if (System.getProperty("scrum.debug") != null) {
                System.err.println("\n--- FULL STACK TRACE (DEBUG MODE) ---");
                ex.printStackTrace();
            }
            System.exit(1);
        } catch (TokenException ex) {
            // Scrum-style token impediment
            System.err.println(ImpedimentFormatter.formatTokenImpediment(ex));
            
            if (System.getProperty("scrum.debug") != null) {
                System.err.println("\n--- FULL STACK TRACE (DEBUG MODE) ---");
                ex.printStackTrace();
            }
            System.exit(1);
        } catch (Exception ex) {
            if (ex instanceof IntentPreprocessorException) {
                printIntentImpediment(ex);
                System.exit(1);
            }
            // Wrap unexpected exceptions
            System.err.println("\n╔════════════════════════════════════════════════════════════════╗");
            System.err.println("║  SCRUM IMPEDIMENT – UNEXPECTED TECHNICAL BLOCKER               ║");
            System.err.println("╚════════════════════════════════════════════════════════════════╝\n");
            System.err.println("This story was blocked by an unexpected technical impediment.\n");
            System.err.println("IMPEDIMENT CODE: SCRUM-RUNTIME-UNKNOWN-001");
            System.err.println("ROOT CAUSE: " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
            System.err.println();
            
            if (System.getProperty("scrum.debug") != null) {
                System.err.println("\n--- FULL STACK TRACE (DEBUG MODE) ---");
                ex.printStackTrace();
            }
            System.exit(1);
        }
    }
    
    /**
     * Validate syntax only, without execution and without asking an AI provider.
     */
    private static void validateSyntaxOnly(String filename) {
        try {
            new ScrumLanguage().validate(Path.of(filename));
            System.out.println("BACKLOG ITEM READY: no syntax errors in " + filename);
        } catch (SyntaxException ex) {
            System.err.println(ImpedimentFormatter.formatSyntaxImpediment(ex));
            System.exit(1);
        } catch (TokenException ex) {
            System.err.println(ImpedimentFormatter.formatTokenImpediment(ex));
            System.exit(1);
        } catch (Exception ex) {
            System.err.println("Validation error: " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
            System.exit(1);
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
