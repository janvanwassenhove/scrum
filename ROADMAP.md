# SCRUM product backlog

SCRUM releases twice a year, shortly after each new Java. This is the plan, not a promise. Every item is open for
contributions: say so in an [issue](https://github.com/janvanwassenhove/scrum/issues) before you start on a big one.

**Product goal:** a language that business and developers can both read, where AI helps to write the code and nobody
depends on one vendor to run it.

**Definition of done:** tests, documentation, an example program, and it reads like something a Scrum team would say.

## Done: 2.1 (December 2026)

- AI providers are data instead of Java code: Claude, Grok, OpenCode, OpenAI, Mistral, Gemini, local models and more
- `#TEAM`, `scrum --team` and `scrum --refine`
- `#INTENT` works again. In 2.0 every intent failed, and the fallback to another provider never happened
- `!=`, `!` and `ADDING` work as documented
- An installer without Java, administrator rights or manual steps
- Built for Java 25 LTS

## Done: 2.1.1

- No silent failures: a typing error, an unknown name, an item that does not exist or a number that is too large now
  gives an impediment instead of a wrong answer
- Every impediment shows the file, the line and the code, and says what to do
- `--validate` finds the same mistakes as a run

## Done: 2.2 (December 2026)

EPIC "Stories that belong together"
- A story sees what it gets, its own names and what its epic shares, and gets exactly the answers it asks for
- `NEW Epic USING [ ... ]`, names with spaces, and an impediment for two stories with the same name
- Sprint planning: every name, story, epic and link is checked before the first line runs, and everything is reported at once

EPIC "Trustworthy intents"
- Generated code is remembered next to the program. An unchanged intent gives the same code without asking again
- Optionally the provider sees the story around the intent, so that it knows the names
- `scrum --rehearse`: prepared answers, and limits on steps, time and size
- `ACCEPTANCE CRITERIA` with `GIVEN`, `WHEN` and `THEN`, checked by `scrum --test`

EPIC "A real installer kit"
- A setup wizard for Windows, a `.pkg` for macOS, and a `.deb` and `.rpm` for Linux
- `scrum --setup` to choose AI providers, and running `.scrum` files with a double click on Windows
- Files for `winget` and Homebrew with every release. Sending them in is next

EPIC "Small things that annoy"
- Names with accents, double quotes inside a text, and backlogs over more than one line
- Exact decimals, so that `0.1 + 0.2` is `0.3`

### Moving to 2.2

Some programs relied on things that were never agreed. `scrum --validate` finds nearly all of them:

- A story that used a name of the program or of the story that ran it: pass it with `USING`
- A story or epic that got too few or too many answers: give exactly what it asks for
- Two stories or epics with the same name: rename one

## Next: 2.3 (spring 2027, Java 28)

- Tested on Java 28. The CI already runs on an early version, and everything works
- New default models, checked shortly before the release
- SCRUM in Homebrew (done)
- A signed setup wizard for Windows, and then SCRUM in `winget`. Without a signature, Windows stops `winget install`.
  The [code signing policy](docs/CODE-SIGNING.md) is ready, the application to the SignPath Foundation is next
- Packages stop when the signature of the Java inside is not right
- What users of 2.2 run into

## Later: 3.0 (autumn 2027, Java 29 LTS)

EPIC "The API that answers"
- `scrum --serve app.scrum` starts a real web server for the APIs a program defines. Today they can only be described
- `RESPOND WITH` in a `WHEN REQUEST` block. The words are reserved, but do nothing yet
- Read path and query parameters inside an endpoint

EPIC "SCRUM Workbench"
- Our own small IDE in the browser, running on your own computer: write, rehearse and go through a story line by line
- An `#INTENT` and its generated code side by side, to accept or reject
- One language server for the workbench, VS Code, IntelliJ and other editors: errors while typing and completion
- The extensions in the VS Code and JetBrains marketplaces, and a playground on the website

EPIC "The whole backlog"
- `DEPENDS ON` between stories and epics, also from another file, and `scrum --backlog` to show how they connect
- A `SPRINT` block that says where a program starts, and a review of what ran
- Read and write files, JSON and web services, always with explicit permission from whoever runs the program

EPIC "Installed everywhere"
- Signed Windows and macOS packages, a package repository for Linux, and SDKMAN
- A smaller, faster start with an ahead-of-time cache or a native executable

## Ideas without a sprint

- `RETROSPECTIVE`: catch and handle an impediment in the language itself
- `DAILY STANDUP`: run stories at the same time, on Java's virtual threads
- Keywords in other languages, starting with Dutch

## Good first issues

- Add an AI provider in [team.properties](resources/scrum/team.properties): four lines, no Java
- Improve [the prompt](resources/scrum/intent-prompt.md) for a model that struggles with SCRUM
- Write an example program
