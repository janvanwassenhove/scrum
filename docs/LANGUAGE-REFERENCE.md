# SCRUM Language Reference

Complete syntax and language features reference for the SCRUM programming language.

## File Formatting

Scrum programs are [UTF-8](https://en.wikipedia.org/wiki/UTF-8) files with the **_.scrum_** file extension.

## Programming Structure

SCRUM code is a structure based upon EPIC's containing multiple USER STORIES or for simple coding purposes on single/multiple USER STORIES.
An EPIC can be interpreted as a single class, whereas User stories can be seen as single functions. 
These User Stories are individual blocks of code logic which can be executed individually.
Multiple stories within an epic will fulfil a bigger goal all together.

```SCRUM
EPIC "nameOfTheEpic"
    USER STORY "nameOfTheUS"

        ... code logic ...

    END OF STORY
END OF EPIC
```

All code blocks (e.g. EPIC, USER STORY but also IF or ITERATIONS) are always closed by an END STATEMENT (combining the initial parent).
So for an "EPIC" block, this will be closed by "END OF EPIC".

An epic only describes something. To use it, make one with `NEW` and run its stories with `::`

```SCRUM
work IS NEW nameOfTheEpic
work::nameOfTheUS USING []
```

A story is run with `USING`, also when it needs nothing: `HelloWorld USING []`. A story may call itself, up to 10000 deep.
A program that has epics and stories but never runs one says so.

### Names

A name has letters (also `é` and `ñ`), digits and `_`, and does not start with a digit. The name of an epic or a story can
also have spaces. Write quotes around it, or use `_` for each space:

```SCRUM
USER STORY "Send invoice" USING [ amount ]
    SAY "Sent: " AND amount
END OF STORY

"Send invoice" USING [ 100 ]
Send_invoice USING [ 100 ]
billing IS NEW "Big customer"
billing::"Pay now" USING []
```

Two stories with the same name in one epic are an impediment. So are two epics with the same name.

### What a story gets, and what it gives back

A story asks for what it needs after `USING`, and gets exactly that: too few or too many answers is an impediment.
`RETURN ANSWER` gives something back. An epic asks in the same way:

```SCRUM
EPIC "Billing" USING [ vat ]
    sent IS 0

    USER STORY "Create invoice" USING [ amount ]
        sent IS sent + 1
        RETURN ANSWER amount + amount * vat / 100
    END OF STORY

    USER STORY "Sent"
        RETURN ANSWER sent
    END OF STORY
END OF EPIC

billing IS NEW Billing USING [ 21 ]
SAY billing::"Create invoice" USING [ 100 ]
SAY billing::Sent USING []
```

`NEW Billing [ 21 ]` means the same, and `NEW Billing` is enough for an epic that asks for nothing.

### What a story can see

| A story sees | Example above |
|---|---|
| What it gets after `USING` | `amount` |
| The names it makes itself | |
| What its epic shares: what the epic gets, and the names it makes outside its stories | `vat`, `sent` |

Nothing else. It does not see the names of the program or of the story that runs it, so it always does the same with the
same answers. Every `NEW` epic has its own values.

A story of an epic runs another story of that epic by its name. From anywhere else it needs an epic: `billing::Sent USING []`.
`this` is the epic that the story belongs to: `this::vat`.

### Sprint planning

Before the first line runs, SCRUM checks every name, epic, story and number of answers in the program, and reports
everything that is wrong at once. What depends on the answers of the user is checked while running.

## Variables and Data Types

### Plain Types

Assigning a variable:  
_variable name_ IS _expression_

```SCRUM
helloWorldText IS "Hello World!"
firstNumber IS 1
```

A name only has a value after `IS` or `ASK`. Using it earlier is an impediment. A name that is first used inside an `IF`,
an iteration or a story only exists there, so give it a value before the block when you need it afterwards:

```SCRUM
message IS ""
IF 1 = 1
    message IS "yes"
END IF
SAY message
```

`null` stands for "no value": `answer IS null`.

Whole numbers are exact up to 9007199254740991. A calculation that goes above that is an impediment. Numbers with
decimals are exact too: `0.1 + 0.2` is `0.3`. Shown and compared are 15 digits, so `1 / 3` is `0.333333333333333`, and
`1 / 3 * 3` is `1`.

### Text

Text stands between double quotes, on one line. Write a double quote inside a text twice:

```SCRUM
SAY "She said ""yes""."
```

### Arrays (Backlogs)

Arrays in SCRUM are called BACKLOGS:

```SCRUM
example_backlog IS { 1, 2, "three" }
empty_backlog IS {}
SAY example_backlog{0}
example_backlog{0} IS 5
example_backlog ADDING 4
```

The first item has number 0. Reading or writing an item that does not exist is an impediment. `ADDING` makes a backlog
longer. A backlog can take more lines, and so can the answers after `USING`:

```SCRUM
team IS {
    "Ann",
    "José"
}
```

## Operators

| Operator                 | Value        | Precedence | Example                         |
|--------------------------|--------------|------------|---------------------------------|
| Assignment               | ```IS```     | 1          | ```a IS 5```                    |
| Append value to array    | ```ADDING``` | 1          | ```array ADDING "value"```      |
| Logical OR               | ```OR```     | 2          | ```true OR false```             |
| Logical AND              | ```AND```    | 3          | ```true AND true``` or ```"Hello" AND " World"``` |
| Left side                | ```(```      | 4          |                                 |
| Right side               | ```)```      | 4          |                                 |
| Equals                   | ```=```      | 5          | ```a = 5```                     |
| Not Equals               | ```!=```     | 5          | ```a != 5```                    |
| Greater Than Or Equals   | ```>=```     | 5          | ```a >= 5```                    |
| Greater Than             | ```>```      | 5          | ```a > 5```                     |
| Less Than Or Equals      | ```<=```     | 5          | ```a <= 5```                    |
| Less Than                | ```<```      | 5          | ```a < 5```                     |
| Addition                 | ```+```      | 6          | ```a + 5```                     |
| Subtraction              | ```-```      | 6          | ```a - 5```                     |
| Multiplication           | ```*```      | 7          | ```a * 5```                     |
| Division                 | ```/```      | 7          | ```a / 5```                     |
| Floor Division           | ```//```     | 7          | ```a // 5```                    |
| Modulo                   | ```%```      | 7          | ```a % 5```                     |
| NOT                      | ```!```      | 8          | ```!false```                    |
| EPIC Instance            | ```NEW```    | 8          | ```a IS NEW epicName USING [ 5 ]``` |
| EPIC Property            | ```::```     | 8          | ```epicName :: storyName```     |

Spaces around `-` make no difference: `a-1` is the same as `a - 1`. Dividing by zero with `/`, `//` or `%` is an impediment.

Every line has to do something. `a = 5` on its own line compares and then forgets the answer, so it is an impediment; write
`a IS 5`. Two values next to each other need an operator: `SAY "Total: " AND total`.

## Keywords

### Case Sensitivity

Scrum keywords are case-sensitive.
All keywords are written uppercase for easy readability 
as user stories are written in a comprehensive way, we must make a distinction.

### Input/Output

#### Print to Console
```SCRUM
SAY something
```

#### Retrieve Input from Console
```SCRUM
SAY "What is your name?"
ASK name
```

`ASK` takes the name of a variable. The answer is stored in it.

## Control Structures

### Conditions

Example of condition statement:

```SCRUM
IF ..condition..
    ... DO SOMETHING ...
ELSEIF ..condition..
    ... DO SOMETHING ...
ELSE
    ... DO SOMETHING ...  
END IF
```

### Iterations

Example of iteration statement:

```SCRUM
I WANT TO ITERATE i FOR RANGE 0 TILL listLength 
    ... do something with i ...
END OF ITERATION
```

The end of the range is not included. `I WANT TO ITERATE name FOR RANGE backlog` goes through a backlog, and
`I WANT TO ITERATE total < 10` goes on as long as the condition is true. `break` stops an iteration and `next` goes to its
next round.

## Acceptance criteria

They say when a story is done. A normal run skips them; `scrum --test app.scrum` checks them.

```SCRUM
USER STORY "Total" USING [ amount, vat ]
    RETURN ANSWER amount + amount * vat / 100
END OF STORY

USER STORY "Greet"
    ASK name
    SAY "Hello " AND name
END OF STORY

ACCEPTANCE CRITERIA "21% is added"
    GIVEN amount IS 100
    WHEN total IS Total USING [ amount, 21 ]
    THEN total = 121
    AND total > amount
END OF CRITERIA

ACCEPTANCE CRITERIA "It greets by name"
    GIVEN ANSWER name IS "Ann"
    WHEN Greet USING []
    THEN SAYS "Hello Ann"
END OF CRITERIA
```

| Line | |
|---|---|
| `GIVEN`, `WHEN` | Any statement |
| `GIVEN ANSWER name IS "Ann"` | The answer to `ASK name`. Repeat the line for the next time it is asked |
| `THEN` | Something that has to be `true` |
| `THEN SAYS "text"` | One of the things that `SAY` showed has to contain this text |
| `AND` | The same as the line before it |

Criteria stand outside epics and stories, and need at least one `THEN`. Each one starts from nothing: it sees the epics and
stories, but not the names of the program or of other criteria.

## Intents

`#INTENT` holds a description in plain language. An AI provider replaces it with statements before the program runs. It
can be used wherever a statement can. See [Getting started with #INTENT](GETTING-STARTED-INTENTS.md).

```SCRUM
#INTENT
Ask for a name and greet that person.
#END INTENT
```

`#TEAM` lists the providers this program prefers, in order. The first `#TEAM` line counts, and `SCRUM_TEAM` on the
computer that runs the program wins. See [The SCRUM team](LLM-CONFIGURATION.md).

```SCRUM
#TEAM claude, ollama
```

The generated code is kept next to the program, so it stays the same until the intent changes.

## Comments

### Sprint Goal Comments
```SCRUM
#SPRINTGOAL Deliver our first Scrum program
```

### Review Comments
```SCRUM
#REVIEW Our first Scrum Program
```

## Complete Example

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
