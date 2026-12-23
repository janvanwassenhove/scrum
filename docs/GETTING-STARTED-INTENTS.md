# Getting started with #INTENT

Describe what you want in plain language, and SCRUM turns it into code before the program runs.

## 1. Choose who writes the code

Free and on your own computer, with [Ollama](https://ollama.com). SCRUM finds it by itself:

```bash
ollama pull qwen3:8b
```

Or a cloud provider, for example:

```bash
export ANTHROPIC_API_KEY=...      # PowerShell: $env:ANTHROPIC_API_KEY = "..."
export SCRUM_TEAM=claude          # PowerShell: $env:SCRUM_TEAM = "claude"
```

`scrum --team` shows who is ready. All providers are in [The SCRUM team](LLM-CONFIGURATION.md).

## 2. Write an intent

```scrum
EPIC "BirthYearCalculator"
    USER STORY "ComputeBirthYear"
        #INTENT
        Ask the user for their current age.
        Calculate and display their birth year based on the current year.
        #END INTENT
    END OF STORY
END OF EPIC

calculator IS NEW BirthYearCalculator
calculator::ComputeBirthYear USING []
```

## 3. Run it, or look at the code first

```bash
scrum birthyear.scrum             # write the code and run it
scrum --refine birthyear.scrum    # only show the program with the code filled in
```

Save the refined program, and you have ordinary SCRUM that runs the same way every time, without any AI:

```bash
scrum --refine birthyear.scrum > birthyear-refined.scrum
scrum birthyear-refined.scrum
```

Do this for everything you keep or share. Without it, the code is written again on every run and can differ.

## Good intents

- An intent replaces statements, so it can be anywhere a statement can: in a story, an `IF`, an iteration or an endpoint.
- Name the variables it should use. The provider only sees the intent, not the rest of your program.
- Keep it small. Two short intents work better than one long one.
- Review the result with `--refine`. SCRUM checks the syntax, but not whether the code does what you meant.
