# Command line reference

```
scrum [OPTION] <filename>
```

| Command | Short | |
|---|---|---|
| `scrum app.scrum` | | Run a program |
| `scrum --validate app.scrum` | `-c` | Check the syntax without running. Does not ask an AI provider |
| `scrum --refine app.scrum` | `-r` | Print the program with every `#INTENT` replaced by generated code |
| `scrum --debug app.scrum` | `-d` | Run, and show full Java stack traces on errors |
| `scrum --team` | `-t` | Show the AI providers, who is ready, and in which order they are asked |
| `scrum --examples` | | List the example programs |
| `scrum --version` | `-v` | Show the version of SCRUM and Java |
| `scrum --help` | `-h` | Show the options |

A program with a syntax error does not run at all, not even the lines before the error.

The exit code is 0 when everything went well and 1 when there was an impediment. Programs, code and lists go to stdout;
impediments and progress go to stderr. That makes this work:

```bash
scrum --refine app.scrum > app-refined.scrum
```

## In a build pipeline

`--validate` stops the build when a program has a syntax error, with the same checks as a run. It cannot find mistakes
that only show up while running, such as a name without a value:

```bash
for file in src/*.scrum; do scrum --validate "$file" || exit 1; done
```

A pipeline should run refined programs. Then it needs no AI provider and always runs the same code.

## Environment variables

See [The SCRUM team](LLM-CONFIGURATION.md#all-settings).
