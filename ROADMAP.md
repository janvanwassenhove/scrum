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

## Next: 2.2 (spring 2027, Java 28)

EPIC "The API that answers"
- `scrum --serve app.scrum` starts a real web server for the APIs a program defines. Today they can only be described
- `RESPOND WITH` in a `WHEN REQUEST` block. The words are reserved, but do nothing yet
- Read path and query parameters inside an endpoint

EPIC "Trustworthy intents"
- Remember generated code next to the program, so that an unchanged intent gives the same code without asking again
- Optionally give the provider the rest of the story as context, so that it knows the variables

EPIC "No silent failures"
- Report code that is not a statement when a program runs. Now only `--validate` does that, and a run stops quietly
- Line numbers in all impediments

## Later: 3.0 (autumn 2027, Java 29 LTS)

EPIC "Definition of Done"
- Tests in the language: `ACCEPTANCE CRITERIA` with `GIVEN`, `WHEN` and `THEN`, run by `scrum --test`

EPIC "Cross-team dependencies"
- Use stories from another file
- Read and write files, JSON and web services, always with explicit permission from whoever runs the program

EPIC "Installed everywhere"
- `winget install`, `brew install` and SDKMAN
- Signed Windows and macOS packages
- A smaller, faster start with an ahead-of-time cache or a native executable

EPIC "A better workplace"
- One language server for VS Code, IntelliJ and other editors: errors while typing, completion, and refining an
  intent in place
- The extensions in the VS Code and JetBrains marketplaces
- A playground in the browser

## Ideas without a sprint

- `RETROSPECTIVE`: catch and handle an impediment in the language itself
- `DAILY STANDUP`: run stories at the same time, on Java's virtual threads
- Keywords in other languages, starting with Dutch

## Good first issues

- Add an AI provider in [team.properties](resources/scrum/team.properties): four lines, no Java
- Improve [the prompt](resources/scrum/intent-prompt.md) for a model that struggles with SCRUM
- Write an example program
