# Command line reference

```
scrum [OPTION] <filename>
```

| Command | Short | |
|---|---|---|
| `scrum app.scrum` | | Run a program |
| `scrum --validate app.scrum` | `-c` | Check the program without running. Does not ask an AI provider |
| `scrum --rehearse app.scrum` | | Run it with prepared answers and limits |
| `scrum --test app.scrum` | | Check its [acceptance criteria](LANGUAGE-REFERENCE.md#acceptance-criteria) |
| `scrum --refine app.scrum` | `-r` | Print the program with every `#INTENT` replaced by generated code |
| `scrum --debug app.scrum` | `-d` | Run, and show full Java stack traces on errors |
| `scrum --setup` | | Choose which AI providers may write code |
| `scrum --team` | `-t` | Show the AI providers, who is ready, and in which order they are asked |
| `scrum --examples` | | List the example programs |
| `scrum --version` | `-v` | Show the version of SCRUM and Java |
| `scrum --help` | `-h` | Show the options |

`--fresh` goes together with a run, `--rehearse`, `--test` or `--refine`, and asks the AI again for every `#INTENT`, also
when there is [remembered code](GETTING-STARTED-INTENTS.md#3-run-it-or-look-at-the-code-first).

A program with a mistake in its syntax, names or links does not run at all, not even the lines before the mistake.

The exit code is 0 when everything went well and 1 when there was an impediment. Programs, code and lists go to stdout;
impediments and progress go to stderr. That makes this work:

```bash
scrum --refine app.scrum > app-refined.scrum
```

## Rehearse

A rehearsal runs the program without questions, and always stops: after 1,000,000 steps, after 10 seconds, or when a text
or backlog gets longer than 1,000,000. Useful for code that you did not write yourself.

```bash
scrum --rehearse app.scrum age=30 name=Ann
scrum --rehearse app.scrum --steps 5000 --seconds 2
```

Put the options before or after the file. Answers can also be in a file next to the program: `app.answers` for `app.scrum`.
It is used when there are no answers on the command line. Is something asked more than once? Repeat the line. The last
answer stays valid.

```
# the answers for ASK age and ASK name
age IS 30
name IS Ann
```

At the end you see how many steps and answers were used, and which stories ran how often. `ASK` without a prepared answer
is an impediment. A rehearsal is no protection against software that attacks your computer: a SCRUM program can only
show text and ask questions, so it needs none.

## In a build pipeline

`--validate` finds mistakes in the syntax, names and links. `--test` also shows whether a program does what it should. It
uses the same limits as a rehearsal, and stops the build when a criterion is not met or when there are none:

```bash
for file in src/*.scrum; do scrum --test "$file" || exit 1; done
```

Commit the `.refined` files next to your programs. Then the pipeline needs no AI provider and always runs the same code.

## Environment variables

See [The SCRUM team](LLM-CONFIGURATION.md#all-settings).
