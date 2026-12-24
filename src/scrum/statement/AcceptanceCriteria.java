package scrum.statement;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** An example of what a story has to do: GIVEN, WHEN and THEN. Only "scrum --test" runs it. */
@Getter
@RequiredArgsConstructor
public class AcceptanceCriteria extends CompositeStatement {
    private final String name;
    private final int line;
}
