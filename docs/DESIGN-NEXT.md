# Design notes for the next versions

These are proposals, not features. Nothing in the examples works yet, unless it says so. They explain the choices behind the
[roadmap](../ROADMAP.md). Disagree? [Open an issue](https://github.com/janvanwassenhove/scrum/issues).

## Epics and stories

**Ready in 2.2: clear agreements.** A story sees what it gets after `USING`, its own names, and what its epic shares. It gets
exactly what it asks for. Names are unique, and epics and stories both use `USING`. See the
[language reference](LANGUAGE-REFERENCE.md#what-a-story-can-see). Two choices behind it:

- No names for the whole program. A story that needs something from outside asks for it. Then it can be rehearsed,
  tested and generated on its own.
- An epic shares every name that it makes outside its stories. A separate word for that, such as `SHARES`, only adds typing.

**Next: visible links.** A backlog is more than a list, so a story can say what it belongs to and what it needs:

```
EPIC "Billing"
    vat IS 21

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

A run follows a sprint. The first three steps are ready in 2.2:

1. **Refinement:** read the program and turn each `#INTENT` into code. Generated code is kept next to the program.
2. **Planning:** check all names, links and the number of answers. Everything that is wrong is reported at once.
3. **Sprint:** run the program.
4. **Review:** show which stories ran, and which acceptance criteria passed. Only `--rehearse` and `--test` do this today.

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
| `scrum --rehearse app.scrum` | Ready in 2.2: prepared answers for `ASK`, and limits on steps, time and size. When programs can use files, network and APIs, those are simulated here |
| **SCRUM Workbench** | Our own small IDE. `scrum --workbench` opens it in the browser, from your own computer. Write, run in the rehearsal room, go through a story line by line and see the value of each name. An `#INTENT` and its code stand side by side, to accept or reject |
| Playground | The same editor on a website, without installing anything |

The rehearsal room is the foundation: the workbench, the playground and the tests in the language all use it. Its limits
are part of the interpreter: what is not allowed does not exist there. Programs from strangers also run in a separate
process, because a limit inside one process is not enough for those.

## A real installer kit

Ready in 2.2, see [the installation guide](SDK-INSTALLATION.md#with-a-wizard). The choices behind it:

- **Inno Setup instead of an `.msi`** for Windows. One file installs only for you or for everyone, without administrator
  rights when they are not needed. An `.msi` cannot do both well. It uses the same folder as the installer with one command.
- **The tools of each system instead of `jpackage`**. That is made for programs with a window. SCRUM is a command, and the
  same bundle now goes into every package.
- **Nothing is published before it was installed, started, upgraded and removed** by the workflow.

Still open: signing, which needs paid certificates, and the editor extensions as a choice in the wizard. Those follow when they are
in the marketplaces.
