package scrum.context;

import lombok.Getter;
import scrum.exception.ImpedimentCode;
import scrum.exception.ScrumRuntimeException;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A run in the rehearsal room: prepared answers instead of a keyboard, and limits on time, steps and size.
 * Without a rehearsal every check here does nothing.
 */
@Getter
public class Rehearsal {

    public static final int DEFAULT_STEPS = 1_000_000;
    public static final Duration DEFAULT_TIME = Duration.ofSeconds(10);
    private static final int LARGEST_TEXT = 1_000_000;

    private static Rehearsal current;

    private final long maxSteps;
    private final Duration maxTime;
    private long started = System.nanoTime();
    private long steps;
    private final Map<String, Deque<String>> answers = new HashMap<>();
    private final List<String> said = new ArrayList<>();
    private final Map<String, Integer> stories = new LinkedHashMap<>();
    private int questions;

    public Rehearsal(long maxSteps, Duration maxTime) {
        this.maxSteps = maxSteps;
        this.maxTime = maxTime;
    }

    /** The rehearsal that is going on, or null when the program runs for real. */
    public static Rehearsal current() {
        return current;
    }

    public void run(Runnable program) {
        current = this;
        started = System.nanoTime(); // waiting for an AI provider does not count
        try {
            program.run();
        } finally {
            current = null;
        }
    }

    /** Several answers for the same name are given one after the other. */
    public void prepareAnswer(String name, String answer) {
        answers.computeIfAbsent(name, key -> new ArrayDeque<>()).add(answer);
    }

    public String answer(String name) {
        Deque<String> prepared = answers.get(name);
        if (prepared == null || prepared.isEmpty())
            throw ScrumRuntimeException.of(ImpedimentCode.SCRUM_RUNTIME_ANSWER_001,
                    "There is no " + (prepared == null ? "" : "other ") + "prepared answer for `" + name + "`");
        questions++;
        return prepared.poll();
    }

    public static void step() {
        if (current != null)
            current.countStep();
    }

    private void countStep() {
        if (++steps > maxSteps)
            throw ScrumRuntimeException.of(ImpedimentCode.SCRUM_RUNTIME_LIMIT_001, "This rehearsal is stopped after "
                    + maxSteps + " steps. Is there an iteration that never ends?");
        if (elapsed().compareTo(maxTime) > 0)
            throw ScrumRuntimeException.of(ImpedimentCode.SCRUM_RUNTIME_LIMIT_001, "This rehearsal is stopped after "
                    + maxTime.toSeconds() + " seconds. Is there an iteration that never ends?");
    }

    public static void checkSize(double characters) {
        if (current != null && characters > LARGEST_TEXT)
            throw ScrumRuntimeException.of(ImpedimentCode.SCRUM_RUNTIME_LIMIT_001,
                    "This text or backlog is larger than a rehearsal allows (" + LARGEST_TEXT + ")");
    }

    public static void say(String text) {
        if (current != null)
            current.said.add(text);
    }

    public static void storyStarts(String name) {
        if (current != null)
            current.stories.merge(name, 1, Integer::sum);
    }

    public Duration elapsed() {
        return Duration.ofNanos(System.nanoTime() - started);
    }
}
