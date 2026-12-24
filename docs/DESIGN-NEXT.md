# Design notes for the next versions

These are proposals, not features. Nothing in the "proposed" examples works yet. They explain the choices behind the
[roadmap](../ROADMAP.md). Disagree? [Open an issue](https://github.com/janvanwassenhove/scrum/issues).

## Epics and stories

This is how version 2.1.1 behaves, found by running small programs:

| Program | What happens now |
|---|---|
| A story uses a name from the story that called it | It works, so whether a story runs depends on who calls it |
| A story gives a value to a name that also exists outside | The outside value changes |
| A story in an epic, called through `::`, uses a name from outside the epic | The name is unknown |
| A story gets too few answers after `USING` | The missing ones are `null`, without a message |
| A story gets too many | The extra ones are ignored, without a message |
| Two stories have the same name | The first one counts, without a message |
| `USER STORY "Say hello"` | It can be written, but not called |
| `NEW Person USING [ 5 ]` | An error. An epic is made with `NEW Person [ 5 ]`, a story is run with `USING [ 5 ]` |

**First: clear agreements.** A story sees what it gets after `USING`, its own names, and what its epic shares. It gets
exactly what it asks for. Names are unique, and epics and stories both use `USING`. The old way of writing `NEW` stays valid.

**Then: visible links.** A backlog is more than a list, so a story can say what it belongs to and what it needs:

```
EPIC "Billing"
    SHARES vat IS 21

    USER STORY "Create invoice" USING [ amount ]
        RETURN ANSWER amount + amount * vat / 100
    END OF STORY

    USER STORY "Send invoice" USING [ amount ]
        DEPENDS ON "Create invoice"
        ...
    END OF STORY
END OF EPIC
```

`DEPENDS ON` can also name a story of another epic, and later of another file. SCRUM checks the links before anything
runs: does every story exist, and do no two stories wait for each other? `scrum --backlog app.scrum` shows the result:
epics, their stories, what depends on what, and which stories nobody uses.

## Running a program

Today SCRUM reads the whole program, then runs every line that is not inside a story, from top to bottom. A program with
only epics and stories does nothing and does not say so. An unknown story is only noticed when that line is reached.

The proposal follows a sprint:

1. **Refinement:** read the program and turn each `#INTENT` into code. Generated code is kept next to the program.
2. **Planning:** check all names, links and the number of answers. Everything that is wrong is reported at once.
3. **Sprint:** run the program.
4. **Review:** optionally show which stories ran, how often and how long, and which acceptance criteria passed.

A `SPRINT` block says where the program starts. A file without one runs as it does today.

```
SPRINT "First release"
    billing IS NEW Billing
    billing::"Send invoice" USING [ 100 ]
END OF SPRINT
```

SCRUM stays an interpreter. A million iterations take a fraction of a second, and starting Java costs more than that.
A faster start comes first; compiling to Java bytecode only makes sense when real programs need it.

## A safe place to try code

Generated code deserves a look before it runs for real. A program can only print and ask questions today, so the main
risks are an endless iteration and a wrong answer. That changes when programs can serve APIs and read files.

| Step | What you get |
|---|---|
| `scrum --rehearse app.scrum` | Runs with prepared answers for `ASK`, a time limit and a maximum number of steps. Files, network and APIs are simulated, and the report shows what the program would have done |
| **SCRUM Workbench** | Our own small IDE. `scrum --workbench` opens it in the browser, from your own computer. Write, run in the rehearsal room, go through a story line by line and see the value of each name. An `#INTENT` and its code stand side by side, to accept or reject |
| Playground | The same editor on a website, without installing anything |

The rehearsal room is the foundation: the workbench, the playground and the tests in the language all use it. Its limits
are part of the interpreter: what is not allowed does not exist there. Programs from strangers also run in a separate
process, because a limit inside one process is not enough for those.

## A real installer kit

The current installer is one command in a terminal. The kit is for people who do not use one.

- **Windows:** a setup program (`.msi`) with a normal wizard. It is in "Installed apps", and can be repaired, upgraded and
  removed there. Also through `winget`.
- **macOS:** a `.pkg`, and Homebrew. **Linux:** `.deb` and `.rpm`.
- **Choices:** only for me or for everyone, examples, the editor extension, and opening `.scrum` files with a double click.
- **First start:** `scrum --setup` shows which AI providers work on this computer and helps to choose. It can be skipped:
  SCRUM works without AI.
- **Signed**, so that Windows and macOS do not warn about an unknown publisher. This needs paid certificates.
- **Offline:** one file with everything in it, for computers without internet access.

`jpackage`, which is part of Java, builds all of these formats from the bundle that the release already makes. The release
workflow installs, starts, upgrades and removes each one before it is published.
