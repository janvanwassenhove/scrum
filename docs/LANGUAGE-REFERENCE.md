# SCRUM Language Reference

Complete syntax and language features reference for the SCRUM programming language.

## File Formatting

Scrum programs are [UTF-8](https://en.wikipedia.org/wiki/UTF-8) files with the **_.scrum_** file extension.

## Programming Structure

SCRUM code is a structure based upon EPIC's containing multiple USER STORIES or for simple coding purposes on single/multiple USER STORIES.
An EPIC can be interpreted as a single class, whereas User stories can be seen as single functions. 
These User Stories are individual blocks of code logic which can be executed individually.
Multiple stories within an epic will fulfil a bigger goal all together.

EPICS an USER STORIES have a name, defined between quotes (without spaces).
These epics can be called afterwards (without the spaces).

```SCRUM
EPIC "nameOfTheEpic"
    USER STORY "nameOfTheUS"
    
        ... code logic ...
        
    END OF STORY
END OF EPIC
```

All code blocks (e.g. EPIC, USER STORY but also IF or ITERATIONS) are always closed by an END STATEMENT (combinining the initial parent).
So for an "EPIC" block, this will be closed by "END OF EPIC".

Initialising a new EPIC and calling an EPICs User Story:
```SCRUM
SampleStoriesEpic IS NEW nameOfTheEpic
SampleStoriesEpic::nameOfTheUS USING []
```

A story is run with `USING`, also when it needs nothing: `HelloWorld USING []`. A story may call itself, up to 10000 deep.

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
decimals can have a small rounding difference: `0.1 + 0.2` is `0.30000000000000004`.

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
longer.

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
| EPIC Instance            | ```NEW```    | 8          | ```a IS NEW epicName [ 5 ]```   |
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

The end of the range is not included.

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
```
