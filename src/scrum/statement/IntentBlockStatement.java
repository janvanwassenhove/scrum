package scrum.statement;

/**
 * An #INTENT block that has not been refined. Programs are refined before they run, so this only shows up
 * when the source is parsed as it is written, for example by "scrum --validate".
 */
public record IntentBlockStatement(String rawIntent) implements Statement {

    @Override
    public void execute() {
        throw new IllegalStateException("#INTENT was not refined before execution: " + rawIntent);
    }
}
