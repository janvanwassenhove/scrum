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

## Next: 2.2 (spring 2027, Java 28)

The thinking behind the larger items is in the [design notes](docs/DESIGN-NEXT.md).

EPIC "Stories that belong together"
- Clear agreements between stories: what a story can see, and exactly the answers it asks for after `USING`
- `NEW Epic USING [ ... ]`, names with spaces, and an impediment for two stories with the same name
- Check every story, epic and link before the first line runs, and say so when a program has nothing to run

EPIC "Trustworthy intents"
- Remember generated code next to the program, so that an unchanged intent gives the same code without asking again
- Optionally give the provider the rest of the story as context, so that it knows the variables
- `scrum --rehearse`: try a program in a safe, simulated environment with prepared answers and limits
- Tests in the language: `ACCEPTANCE CRITERIA` with `GIVEN`, `WHEN` and `THEN`, run by `scrum --test`

EPIC "A real installer kit"
- A setup program for Windows and packages for macOS and Linux, with a wizard, upgrade, repair and removal
- `scrum --setup` to choose AI providers, and opening `.scrum` files with a double click
- `winget install` and `brew install`

EPIC "Small things that annoy"
- Names with accents, double quotes inside a text, and backlogs over more than one line
- Exact decimals, so that `0.1 + 0.2` is `0.3`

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
- Signed Windows and macOS packages, `.deb`, `.rpm` and SDKMAN
- A smaller, faster start with an ahead-of-time cache or a native executable

## Ideas without a sprint

- `RETROSPECTIVE`: catch and handle an impediment in the language itself
- `DAILY STANDUP`: run stories at the same time, on Java's virtual threads
- Keywords in other languages, starting with Dutch

## Good first issues

- Add an AI provider in [team.properties](resources/scrum/team.properties): four lines, no Java
- Improve [the prompt](resources/scrum/intent-prompt.md) for a model that struggles with SCRUM
- Write an example program
