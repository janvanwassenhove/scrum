![SCRUM language](asset/banner.png)

# SCRUM
The home of the SCRUM programming language.
Designed for being a language which is understandable for business as well as for developers 
and losely inspired by the Scrum (software development) framework (hence the name of course).

## Table of Contents

- [Meet Scrummy! 🎉](#meet-scrummy-)
- [Why?](#why)
- [Revolutionary #INTENT: Natural Language Programming 🚀](#revolutionary-intent-natural-language-programming-)
- [Hello World](#hello-world)
- [Running A Scrum Program](#running-a-scrum-program)
- [IDE Support](#ide-support)
- [Language Reference](#language-reference)
- [API Definitions](#api-definitions)
- [Error Handling](#error-handling)
- [Documentation](#documentation)
- [Code signing policy](#code-signing-policy)
- [Roadmap](ROADMAP.md)
- [Credits](#credits)

## Meet Scrummy! 🎉

<p align="center">
  <img src="asset/scrummy_transparant.png" alt="Scrummy - The SCRUM Mascot" width="300"/>
</p>

**Scrummy** is the official mascot of the SCRUM programming language! This friendly companion represents the approachable and collaborative spirit of SCRUM. With those big eyes and a cheerful smile, Scrummy is here to guide you through your journey of becoming a true SCRUM MASTER PROGRAMMER!


## Why?
So you can become an actual Master of SCRUM programming instead of being just a 'Scrum Master' (without even coding)!
Or in other words a SCRUM MASTER PROGRAMMER!

Inspired by being a Rockstar developer (the programming language developed by Dylan Beattie) 
and wanting to really comprehend the creation and work of an actual programming language I decided to develop my own.
As by origin being a Java Developer and because everyone has Java on his computer I used Java as base for the new language.

## Revolutionary #INTENT: Natural Language Programming 🚀

**SCRUM introduces a groundbreaking approach to programming:** the `#INTENT` construct that represents **a new level in programming languages**. Write natural language descriptions that are **automatically transformed into executable code** before the program runs, using Large Language Models (LLMs).

### Traditional Programming vs. SCRUM #INTENT

**Traditional approach:**
```java
// You write explicit implementation
Scanner scanner = new Scanner(System.in);
System.out.print("Enter your age: ");
int age = scanner.nextInt();
int birthYear = 2026 - age;
System.out.println("You were born in: " + birthYear);
```

**SCRUM #INTENT approach:**
```scrum
USER STORY "ComputeBirthYear"
    #INTENT
    I want to ask the user for their current age.
    The input will be used to calculate and display their birth year 
    based on the current year 2026.
    #END INTENT
END OF STORY
```

**The `#INTENT` block automatically becomes fully functional SCRUM code before the program runs!**

### How It Works

1. **Write Intent**: Describe what you want in natural language
2. **Refinement**: an LLM turns your intent into SCRUM code, and SCRUM checks that it is valid
3. **Remembered**: the code is kept next to your program, to read, change and commit. It is only asked again when the intent changes
4. **Rehearse and test**: try it with prepared answers and limits (`scrum --rehearse`), and check your acceptance criteria (`scrum --test`)

### Your team, your choice

SCRUM is not tied to an AI vendor. Run a model on your own computer, use a cloud provider, or let a coding agent do it:

**Ollama, LM Studio, llama.cpp, OpenCode, Claude, Grok, OpenAI, Mistral, Gemini, Groq, Cerebras, Together, DeepSeek,
OpenRouter**, or [your own](docs/LLM-CONFIGURATION.md#add-your-own) in four lines of configuration.

```bash
scrum --setup                                   # choose who may write code (from version 2.2)
scrum --team                                    # who is ready to work?
export SCRUM_TEAM=claude,ollama                 # ask Claude first, then a local model
scrum --refine examples/IntentComputeBirthYear.scrum   # see the generated code before you run it
```

📚 [Getting started with #INTENT](docs/GETTING-STARTED-INTENTS.md) | [The SCRUM team](docs/LLM-CONFIGURATION.md)

## Hello World

A glance of the scrum programming language using the 'Hello World' example:

```SCRUM
#SPRINTGOAL Deliver our first Scrum program

EPIC "SampleStories"

    USER STORY "HelloWorld"

        #REVIEW Our first Scrum Program
        SAY "Hello world!"

    END OF STORY

END OF EPIC

sample IS NEW SampleStories
sample::HelloWorld USING []
```

### When is it done?

Stories have acceptance criteria, and `scrum --test` checks them. See [Invoice.scrum](development/examples/Invoice.scrum).

```SCRUM
USER STORY "Total" USING [ amount, vat ]
    RETURN ANSWER amount + amount * vat / 100
END OF STORY

ACCEPTANCE CRITERIA "21% is added"
    GIVEN amount IS 100
    WHEN total IS Total USING [ amount, 21 ]
    THEN total = 121
END OF CRITERIA
```

### Hello World with #INTENT (AI-Powered)

Experience the future of programming with natural language:

```SCRUM
EPIC "HelloWorldApp"
    USER STORY "Greeting"
        #INTENT
        I want to create a simple greeting that displays "Hello from SCRUM!" to the user.
        #END INTENT
    END OF STORY
END OF EPIC

app IS NEW HelloWorldApp
app::Greeting USING []
```

**The `#INTENT` block becomes real executable code automatically!** 🤖✨

## Running A Scrum Program

### Install

**With a wizard** (from version 2.2): download the setup for Windows, macOS or Linux from the
[latest release](https://github.com/janvanwassenhove/scrum/releases/latest).

**With one command**: no Java or administrator rights needed. The same command upgrades an existing installation (from version 2.1).

**Windows** (PowerShell)
```powershell
irm https://github.com/janvanwassenhove/scrum/releases/latest/download/install.ps1 | iex
```

**Linux and macOS**
```sh
curl -fsSL https://github.com/janvanwassenhove/scrum/releases/latest/download/install.sh | sh
```

Then open a new terminal:

```bash
scrum --version
scrum --examples                 # where the examples are
scrum --validate myprogram.scrum # check it
scrum --test myprogram.scrum     # check its acceptance criteria
scrum myprogram.scrum            # run it
```

📚 [Installation guide](docs/SDK-INSTALLATION.md) | [All options](docs/CLI-REFERENCE.md)

### Running SCRUM code via unit test

Example code files can be found within [SCRUM Examples](development/examples).

The [SCRUM Examples](development/examples) can be executed and debugged using the [ScrumLanguageTest](test/scrum/ScrumLanguageTest.java).
The project is built for Java 25 (LTS) and tested on the newest Java.

### Running from a source checkout

Run `mvn package` once (JDK 25 or newer), and then:

```bash
development/scrum.sh development/examples/HelloWorld.scrum      # Linux, macOS
development\scrum.bat development\examples\HelloWorld.scrum     # Windows
```

## IDE Support

SCRUM language extensions are available for popular IDEs to provide syntax highlighting, code folding, and language support.

### VS Code Extension

Get syntax highlighting and language support in Visual Studio Code:

**Quick Install (Windows):**
```powershell
cd ide-extensions
.\install-vscode.ps1
```

Or double-click `ide-extensions\install-vscode.bat` and restart VS Code.

**Features:**
- Syntax highlighting for keywords, directives, and operators
- Code folding for Sprint/Story/API blocks
- Auto-closing brackets and quotes
- Comment toggling (Ctrl+/)
- Bracket matching

### IntelliJ IDEA Plugin

Get SCRUM language support in IntelliJ IDEA:

**Build and Install:**
```powershell
cd ide-extensions
.\install-intellij.ps1
```

Then install the generated plugin via **Settings → Plugins → Install Plugin from Disk**.

**Features:**
- File type recognition for `.scrum` files
- Syntax highlighting
- Code structure view
- Custom file icon
- Comment support

For detailed installation instructions, manual setup, and development guides, see [IDE Extensions Documentation](ide-extensions/README.md).

## Language Reference

### Core Features

**Traditional Programming Constructs:**
- Business-friendly syntax using Scrum terminology (EPIC, USER STORY, etc.)
- Variables, operators, control flow with intuitive keywords
- HTTP REST API definitions with declarative syntax
- Comprehensive error handling with "Scrum Impediment" reporting

**Revolutionary AI-Powered Programming:**
- **#INTENT blocks**: Write natural language that becomes executable code
- **Any provider**: local models, cloud providers or a coding agent, with fallback to the next one
- **Reviewable**: `scrum --refine` shows the generated code, and the remembered code runs without AI
- **Testable**: `ACCEPTANCE CRITERIA` with `GIVEN`, `WHEN` and `THEN`, part of the language

For complete syntax documentation including operators, keywords, control structures, and data types, see the [Language Reference](docs/LANGUAGE-REFERENCE.md).

## API Definitions

SCRUM can describe HTTP APIs with a declarative syntax. Serving them is on the [roadmap](ROADMAP.md). See the complete [API Definitions documentation](docs/API-DEFINITIONS.md) for detailed information on:
- Defining APIs with base paths
- Creating endpoints with HTTP methods
- Executable endpoints with WHEN REQUEST blocks
- Complete API examples

## Error Handling

SCRUM features Scrum-inspired error reporting that transforms technical exceptions into narrative-style impediment messages using familiar Scrum terminology.

### Runtime Impediments

When a USER STORY encounters an error during execution, SCRUM reports it as an **IMPEDIMENT** that blocked the story from completing:

```
╔════════════════════════════════════════════════════════════════╗
║  SCRUM IMPEDIMENT - USER STORY COULD NOT BE COMPLETED          ║
╚════════════════════════════════════════════════════════════════╝

FILE DivisionByZero.scrum, LINE 3

DURING EXECUTION OF THIS STORY I TRIED TO:
    result IS a / b

BUT I ENCOUNTERED A BLOCKER:
    Division by zero is not allowed

IMPEDIMENT CODE: SCRUM-RUNTIME-ARITH-001
```

### Syntax Impediments

Parse and syntax errors are reported as impediments discovered during **BACKLOG REFINEMENT**:

```
╔════════════════════════════════════════════════════════════════╗
║  SCRUM IMPEDIMENT - BACKLOG ITEM NOT READY                     ║
╚════════════════════════════════════════════════════════════════╝

FILE billing.scrum, LINE 8

DURING BACKLOG REFINEMENT I COULD NOT UNDERSTAND THIS PART:
    SYA "Invoice sent"

BECAUSE:
    There is no operator between `SYA` and `Invoice sent`. Did you mean SAY?

IMPEDIMENT CODE: SCRUM-SYNTAX-UNEXPECTED-001
```

### Sprint Planning

Before the first line runs, SCRUM checks all names, stories, epics and answers, and reports everything at once:

```
╔════════════════════════════════════════════════════════════════╗
║  SCRUM IMPEDIMENT - SPRINT PLANNING IS NOT READY               ║
╚════════════════════════════════════════════════════════════════╝

Nothing has run yet. There are 2 impediments in billing.scrum:

LINE 9
    Creat_invoice USING [ 100 ]
There is no USER STORY Creat_invoice. Did you mean Create_invoice?
IMPEDIMENT CODE: SCRUM-RUNTIME-NAME-001

LINE 12, USER STORY "Send"
    SAY total
`total` has no value here. ...
IMPEDIMENT CODE: SCRUM-RUNTIME-NAME-001
```

### Impediment Codes

SCRUM uses structured impediment codes for different error categories:

**Runtime Impediments:**
- `SCRUM-RUNTIME-ARITH-001` - Arithmetic errors (division by zero, a number that is too large)
- `SCRUM-RUNTIME-NAME-001` - A name without a value, or an EPIC, USER STORY or API that does not exist
- `SCRUM-RUNTIME-TYPE-001` - Type mismatch errors
- `SCRUM-RUNTIME-ITERATION-001` - Iteration errors (non-iterable values)
- `SCRUM-RUNTIME-ITEM-001` - An item that is not in the backlog
- `SCRUM-RUNTIME-RECURSION-001` - A USER STORY that keeps calling itself
- `SCRUM-RUNTIME-LINK-001` - A USER STORY or EPIC that gets more or fewer answers than it asks for
- `SCRUM-RUNTIME-LIMIT-001` - A limit of `--rehearse` or `--test` is reached
- `SCRUM-RUNTIME-ANSWER-001` - A rehearsal has no prepared answer for an `ASK`
- `SCRUM-ACCEPTANCE-001` - An acceptance criterion is not met
- `SCRUM-RUNTIME-PROPERTY-001` - Property access errors
- `SCRUM-RUNTIME-UNKNOWN-001` - Uncategorized runtime errors
- `SCRUM-REFINEMENT-INTENT-001` - An `#INTENT` could not be turned into code

**Syntax Impediments:**
- `SCRUM-SYNTAX-TOKEN-001` - Unrecognized tokens or characters
- `SCRUM-SYNTAX-STRUCTURE-001` - Misplaced or unfinished EPIC/USER STORY
- `SCRUM-SYNTAX-ENDPOINT-001` - Invalid API endpoint definition
- `SCRUM-SYNTAX-EXPRESSION-001` - Invalid expression or operator
- `SCRUM-SYNTAX-UNEXPECTED-001` - A line or block that is not complete, or not a statement
- `SCRUM-SYNTAX-UNKNOWN-001` - Uncategorized syntax errors

When a program contains an `#INTENT`, the line number is the line in the refined program. The impediment shows the code
of that line. `scrum --refine` shows the whole program.

### Debug Mode

For development and debugging, you can enable full Java stack traces alongside Scrum-style messages:

```bash
scrum --debug yourfile.scrum
```

## Documentation

Everything is in [docs](docs/README.md). What comes next, and how you can help, is in the [roadmap](ROADMAP.md).

## Code signing policy

The releases are not signed yet. SCRUM is applying for free code signing provided by [SignPath.io](https://about.signpath.io),
with a certificate by [SignPath Foundation](https://signpath.org). Who may sign what, and what SCRUM does with your data:
[code signing policy](docs/CODE-SIGNING.md).

## Credits
The base code started from a sample project of @alexandermakeev [toy-language](https://github.com/alexandermakeev/toy-language).
A very fine starting base to get a good comprehension of developing a new programming language.
The original version of the SCRUM programming language was developed and designed by @janvanwassenhove (aka [mITy.John](https://mityjohn.com) - follow **mITy.John** on Instagram).

Check out the blog post on [mITy.John](https://mityjohn.com) for more information on the development of the SCRUM programming language or other projects.


<p align="center">
  <img src="asset/scrummy_duke.png" alt="Scrummy and Duke - Java Friendship" width="400"/>
</p>

Since SCRUM is built on top of Java, Scrummy and Duke (Java's mascot) are best friends! This friendship symbolizes how SCRUM leverages the power and stability of the Java platform while bringing its own unique, business-friendly syntax to the world of programming.

---

**Copyright (c) 2023-2026 Jan Van Wassenhove**  
Licensed under terms specified in [LICENSE](LICENSE) file. The software of others in SCRUM is in [THIRD-PARTY.md](THIRD-PARTY.md).