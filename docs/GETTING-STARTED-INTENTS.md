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

`scrum --setup` helps you choose and remembers it. `scrum --team` shows who is ready. All providers are in [The SCRUM team](LLM-CONFIGURATION.md).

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

SCRUM remembers the code in a file next to the program: `birthyear.scrum.refined`. The next run uses it, without asking
anyone, until you change the intent. It is a text file:

```
=== intent 1f0c6f0f3a5d7e21 by claude on 2026-12-24
> Ask the user for their current age.
> Calculate and display their birth year based on the current year.
SAY "What is your age?"
ASK age
SAY "You were born in " AND 2026 - age
```

- **Read it** before you run the program for real. Better code? Change it there, below the lines with `>`.
- **Commit it** together with the program. Then everyone runs the same code, and nobody else needs an AI provider.
- **Not good?** `scrum --fresh birthyear.scrum` asks again for every intent.
- **Watch for dates.** Code such as `2026 - age` is right today and wrong next year. Ask for the current year in the intent,
  or use `--fresh` in the new year.

`scrum --refine birthyear.scrum > plain.scrum` still gives you one ordinary program without intents.

## 4. Try it safely

Generated code can be valid and still be wrong. [Rehearse](CLI-REFERENCE.md#rehearse) it with prepared answers and limits:

```bash
scrum --rehearse birthyear.scrum age=30
```

And write down when it is done. `scrum --test birthyear.scrum` checks it, also after the next `--fresh`:

```scrum
ACCEPTANCE CRITERIA "Someone of 30 was born 30 years ago"
    GIVEN ANSWER age IS 30
    AND calculator IS NEW BirthYearCalculator
    WHEN calculator::ComputeBirthYear USING []
    THEN SAYS "1996"
END OF CRITERIA
```

## Good intents

- An intent replaces statements, so it can be anywhere a statement can: in a story, an `IF`, an iteration or an endpoint.
- Name the variables it should use, for example "ask for the age in `age`". The provider only sees the intent, not the rest
  of your program. You can [share the story around it](LLM-CONFIGURATION.md#what-is-sent) too.
- Keep it small. Two short intents work better than one long one.
- Review the result with `--refine`. SCRUM checks the syntax, names and links, but only you and your
  acceptance criteria know what you meant.
