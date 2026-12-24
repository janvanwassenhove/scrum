package scrum.exception;

import java.nio.charset.Charset;
import java.util.List;

/**
 * Formats Scrum-inspired impediment messages for user-friendly error reporting.
 * Transforms technical exceptions into narrative-style blockers using Scrum terminology.
 */
public class ImpedimentFormatter {

    private static final int WIDTH = 64;

    /** The title of an impediment, with plain characters where the console cannot show lines. */
    public static String box(String title) {
        Charset charset = System.err.charset();
        boolean lines = charset.canEncode() && charset.newEncoder().canEncode("╔═╗║╚╝");
        String edge = (lines ? "═" : "-").repeat(WIDTH);
        String side = lines ? "║" : "|";
        return "\n" + (lines ? "╔" + edge + "╗" : "+" + edge + "+") + "\n"
                + side + String.format("  %-" + (WIDTH - 2) + "s", title) + side + "\n"
                + (lines ? "╚" + edge + "╝" : "+" + edge + "+") + "\n\n";
    }
    
    /**
     * Format a runtime impediment (story execution blocker).
     */
    public static String formatRuntimeImpediment(ScrumRuntimeException ex) {
        if (ex instanceof PlanningException planning)
            return formatPlanning(planning);
        StringBuilder sb = new StringBuilder();
        
        sb.append(box("SCRUM IMPEDIMENT - USER STORY COULD NOT BE COMPLETED"));
        
        // EPIC and USER STORY context
        if (ex.getEpicName() != null) {
            sb.append(String.format("EPIC       \"%s\"\n", ex.getEpicName()));
        }
        if (ex.getStoryName() != null) {
            sb.append(String.format("USER STORY \"%s\"\n", ex.getStoryName()));
        }
        
        // File location
        String fileName = ex.getFileName() != null ? ex.getFileName() : "<unknown>";
        String location = String.format("FILE %s", fileName);
        if (ex.getLine() > 0) {
            location += String.format(", LINE %d", ex.getLine());
        }
        if (ex.getColumn() > 0) {
            location += String.format(", COLUMN %d", ex.getColumn());
        }
        sb.append(location).append("\n\n");
        
        // What was being attempted
        sb.append("DURING EXECUTION OF THIS STORY I TRIED TO:\n");
        String snippet = ex.getSnippet() != null ? ex.getSnippet() : "<code not available>";
        sb.append("    ").append(snippet).append("\n\n");
        
        // The blocker
        sb.append("BUT I ENCOUNTERED A BLOCKER:\n");
        String message = ex.getMessage() != null ? ex.getMessage() : "An unexpected impediment occurred.";
        sb.append("    ").append(message).append("\n\n");
        
        // Impediment code
        sb.append(String.format("IMPEDIMENT CODE: %s\n", ex.getImpedimentCode()));
        
        // Root cause (if available)
        if (ex.getCause() != null) {
            sb.append(String.format("ROOT CAUSE: %s: %s\n", 
                ex.getCause().getClass().getSimpleName(), 
                ex.getCause().getMessage()));
        }
        
        sb.append("\n");
        return sb.toString();
    }
    
    /** Everything that is wrong in a program that did not start. */
    private static String formatPlanning(PlanningException planning) {
        List<ScrumRuntimeException> problems = planning.getProblems();
        StringBuilder sb = new StringBuilder(box("SCRUM IMPEDIMENT - SPRINT PLANNING IS NOT READY"));
        sb.append("Nothing has run yet. ").append(problems.size() == 1 ? "There is 1 impediment" : "There are " + problems.size()
                + " impediments").append(" in ").append(planning.getFileName()).append(":\n\n");
        for (ScrumRuntimeException problem : problems) {
            sb.append("LINE ").append(problem.getLine());
            if (problem.getEpicName() != null)
                sb.append(", EPIC \"").append(problem.getEpicName()).append("\"");
            if (problem.getStoryName() != null)
                sb.append(", USER STORY \"").append(problem.getStoryName()).append("\"");
            sb.append("\n    ").append(problem.getSnippet()).append("\n")
                    .append(problem.getMessage()).append("\n")
                    .append("IMPEDIMENT CODE: ").append(problem.getImpedimentCode()).append("\n\n");
        }
        return sb.toString();
    }

    /**
     * Format a syntax impediment (backlog refinement blocker).
     */
    public static String formatSyntaxImpediment(SyntaxException ex) {
        StringBuilder sb = new StringBuilder();
        
        sb.append(box("SCRUM IMPEDIMENT - BACKLOG ITEM NOT READY"));
        
        // File location
        String fileName = ex.getFileName() != null ? ex.getFileName() : "<unknown>";
        String location = String.format("FILE %s", fileName);
        if (ex.getLine() > 0) {
            location += String.format(", LINE %d", ex.getLine());
        }
        if (ex.getColumn() > 0) {
            location += String.format(", COLUMN %d", ex.getColumn());
        }
        sb.append(location).append("\n\n");
        
        // Problematic code
        sb.append("DURING BACKLOG REFINEMENT I COULD NOT UNDERSTAND THIS PART:\n");
        String snippet = ex.getSnippet() != null ? ex.getSnippet() : "<code not available>";
        sb.append("    ").append(snippet).append("\n\n");
        
        // Explanation
        sb.append("BECAUSE:\n");
        String explanation = ex.getExplanation() != null ? ex.getExplanation() : "Syntax error.";
        sb.append("    ").append(explanation).append("\n\n");
        
        // Impediment code
        sb.append(String.format("IMPEDIMENT CODE: %s\n", ex.getImpedimentCode()));
        
        sb.append("\n");
        return sb.toString();
    }
    
    /**
     * Format a token impediment (lexical analysis blocker).
     */
    public static String formatTokenImpediment(TokenException ex) {
        StringBuilder sb = new StringBuilder();
        
        sb.append(box("SCRUM IMPEDIMENT - BACKLOG ITEM NOT READY"));
        
        // File location
        String fileName = ex.getFileName() != null ? ex.getFileName() : "<unknown>";
        String location = String.format("FILE %s", fileName);
        if (ex.getLine() > 0) {
            location += String.format(", LINE %d", ex.getLine());
        }
        if (ex.getColumn() > 0) {
            location += String.format(", COLUMN %d", ex.getColumn());
        }
        sb.append(location).append("\n\n");
        
        // Problematic code
        sb.append("DURING BACKLOG REFINEMENT I COULD NOT UNDERSTAND THIS PART:\n");
        String snippet = ex.getSnippet() != null ? ex.getSnippet() : "<code not available>";
        sb.append("    ").append(snippet).append("\n\n");
        
        // Explanation
        sb.append("BECAUSE:\n");
        String explanation = ex.getExplanation() != null ? ex.getExplanation() : "Unrecognized token.";
        sb.append("    ").append(explanation).append("\n\n");
        
        // Impediment code
        sb.append(String.format("IMPEDIMENT CODE: %s\n", ex.getImpedimentCode()));
        
        sb.append("\n");
        return sb.toString();
    }
}
