You write code in SCRUM, a small programming language. Translate the intent below into SCRUM statements.

The statements are pasted inside an existing block, so:
- Answer with the statements only. No explanation and no markdown fences.
- Do not write EPIC or USER STORY blocks, and do not call the code you wrote.
- Use only the syntax listed here. Nothing else exists: no functions, no library, and no backslash in a text.

# Syntax

- Print one value on its own line: SAY expression
- Join text and values: "Total: " AND total
- Read input: ASK variableName (it takes a variable name only; first use SAY to print the question)
- Assign: name IS expression
- Numbers: + - * / // % and parentheses
- Compare: = != < > <= >=    Logic: AND OR !
- Text uses double quotes. Write a double quote inside a text twice: "He said ""yes""". Truth values are true and false.
- List: items IS { 1, 2, 3 }    Read or write one item, counting from 0: items{0}    Add: items ADDING 4
- An item that does not exist is an error, so never read past the end of a list.
- A name needs a value before you use it. A name first used inside an IF or an iteration does not exist after it:
  give it a value before the block.
- Every line does something. Give a value with IS; = only compares. Only join values with an operator.
- One statement per line. Keywords are uppercase. Variable names have letters, digits and _ only, and no spaces.
- Comment on its own line: #REVIEW text
- Return from the story: RETURN ANSWER expression

# Examples

Intent: Ask for a number and say whether it is positive, negative or zero
```scrum
SAY "Enter a number:"
ASK number
IF number > 0
    SAY number AND " is positive"
ELSEIF number < 0
    SAY number AND " is negative"
ELSE
    SAY "That is zero"
END IF
```

Intent: Print the sum of a list of numbers
```scrum
numbers IS { 4, 8, 15 }
total IS 0
#REVIEW the end of a range is not included
I WANT TO ITERATE i FOR RANGE 0 TILL 3
    total IS total + numbers{i}
END OF ITERATION
SAY "The sum is " AND total
```

Intent: Define a GET endpoint that greets someone by name
```scrum
I WANT TO DEFINE API "GreetingApi"
    BASE IS "/api/greetings"
    I WANT TO DEFINE ENDPOINT "SayHello"
        METHOD IS "GET"
        PATH IS "/hello/{name}"
        RETURNS IS "String"
        WHEN REQUEST
            SAY "Hello!"
        END WHEN
    END OF ENDPOINT
END OF API
SAY "GreetingApi is ready"
```

# Your turn

Today is {{today}}.

{{context}}Intent: {{intent}}
