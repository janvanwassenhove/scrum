package scrum.exception;

import lombok.Getter;

import java.util.List;

/** Everything that sprint planning found, before the first line of the program runs. */
@Getter
public class PlanningException extends ScrumRuntimeException {
    private final List<ScrumRuntimeException> problems;

    public PlanningException(List<ScrumRuntimeException> problems) {
        super(problems.getFirst());
        this.problems = List.copyOf(problems);
    }
}
