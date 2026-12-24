# The SCRUM team: AI providers for #INTENT

An `#INTENT` block is turned into ordinary SCRUM code before your program runs. Who writes that code is up to you:
a model on your own computer, a cloud provider, or a coding agent such as OpenCode. SCRUM is not tied to any vendor.

```bash
scrum --team      # who is on the team, and who is ready to work
```

## Pick your team

`scrum --setup` shows who is ready and saves your choice in `~/.scrum/team.properties`. It never asks for a key.

List the members in order. If the first one is unavailable, out of quota or unable to write valid SCRUM, the next
one gets the intent.

```bash
export SCRUM_TEAM=claude,grok,ollama        # Linux, macOS
$env:SCRUM_TEAM = "claude,grok,ollama"      # Windows PowerShell
```

A program can also state its preference. `SCRUM_TEAM` on the computer that runs it wins:

```scrum
#TEAM claude, ollama
```

Without any choice SCRUM uses `SCRUM_API_KEY` if you set it, and then a local Ollama or LM Studio. Keys that you have
for other tools, such as `OPENAI_API_KEY`, are only used when you put that member on the team. Otherwise a program
could cost you money, or send your text to the cloud, without you knowing.

## Members

| Member | What it is | Needs |
|---|---|---|
| `ollama` | Local models with [Ollama](https://ollama.com) | Ollama running with a model |
| `lmstudio` | Local models with [LM Studio](https://lmstudio.ai) | its server running |
| `llamacpp` | Local models with llama.cpp's server | the server running on port 8080 |
| `opencode` | The [OpenCode](https://opencode.ai) agent, with the model you chose there | `opencode` installed |
| `claude` | Anthropic Claude | `ANTHROPIC_API_KEY` |
| `grok` | xAI Grok | `XAI_API_KEY` |
| `openai` | OpenAI | `OPENAI_API_KEY` |
| `mistral` | Mistral | `MISTRAL_API_KEY` |
| `gemini` | Google Gemini | `GEMINI_API_KEY` |
| `groq` | Groq, fast open models | `GROQ_API_KEY` |
| `cerebras` | Cerebras, fast open models | `CEREBRAS_API_KEY` |
| `together` | Together AI, open models | `TOGETHER_API_KEY` |
| `deepseek` | DeepSeek | `DEEPSEEK_API_KEY` |
| `openrouter` | One key for many models | `OPENROUTER_API_KEY` |
| `zen` | OpenCode's hosted models | `OPENCODE_API_KEY` |

The default models are in [team.properties](../resources/scrum/team.properties). Use another one with
`SCRUM_<MEMBER>_MODEL`:

```bash
export SCRUM_CLAUDE_MODEL=claude-opus-5-6
export SCRUM_OLLAMA_MODEL=qwen3:8b          # default: the first model you downloaded
```

## Add your own

Create `~/.scrum/team.properties`. Everything that speaks the OpenAI chat protocol works, and so does any program that
reads a prompt on stdin and writes its answer to stdout:

```properties
team=work,ollama

work.protocol=openai
work.url=https://llm.example.com/v1
work.model=our-model
work.key-env=WORK_LLM_KEY

myagent.protocol=command
myagent.command=my-agent --print
```

`protocol` is `openai`, `anthropic` or `command`. The key itself never goes in the file: `key-env` names the
environment variable that holds it. You can change a built-in member the same way, for example
`claude.model=claude-haiku-5-5`.

Is a provider missing that others would like too? Add it to
[resources/scrum/team.properties](../resources/scrum/team.properties) and send a pull request. No Java needed.

Members with `protocol=command` run a program on your computer. A `#TEAM` line inside a program can therefore not
choose them. Only you can, with `SCRUM_TEAM` or your own `team.properties`.

## All settings

| Variable | Meaning |
|---|---|
| `SCRUM_TEAM` | Members to ask, in order. `auto` stands for the default described above |
| `SCRUM_<MEMBER>_MODEL`, `_URL`, `_TEMPERATURE` | Override one setting of a member. No temperature is sent by default, because newer models refuse it |
| `SCRUM_CONTEXT` | `story` also sends the code around an intent. Default: `none`. In `team.properties`: `context=story` |
| `SCRUM_TEAM_FILE` | Another location for `team.properties` |
| `SCRUM_LLM_TIMEOUT` | Seconds to wait for an answer (default 300). Raise it for large local models |

The settings of SCRUM 2.0 still work: `SCRUM_API_KEY`, `SCRUM_API_BASE_URL`, `SCRUM_API_MODEL`,
`SCRUM_API_TEMPERATURE`, `SCRUM_LLM_PROVIDER` and `SCRUM_LLM_FALLBACK_CHAIN`. A `SCRUM_API_KEY` only goes to the
provider it belongs to, recognised by the URL or by how the key starts. If neither is
recognised, SCRUM uses `SCRUM_API_BASE_URL`, or OpenAI when that is not set.

## What is sent

The text of your `#INTENT`, a short description of the SCRUM language, and today's date. If the answer was not valid
SCRUM, that answer and the error are sent as well. The rest of your program is not sent.

With `SCRUM_CONTEXT=story` the provider also gets the story around the intent, or the whole program when the intent is not in
a story. It then knows the names it can use, and usually writes better code. It is off by default, because that code may hold
more than you want to share. When it is on, a change in that code also means that the intent is asked again.

Nothing is sent for an intent with [remembered code](GETTING-STARTED-INTENTS.md#3-run-it-or-look-at-the-code-first).

## Troubleshooting

| Message | What to do |
|---|---|
| `nobody on the team is available` | The message lists the reason per member. Check with `scrum --team` |
| `refused the API key` | Check the key, and that it belongs to this provider |
| `does not know this model or address` | The model was retired or is not downloaded. Set `SCRUM_<MEMBER>_MODEL` |
| `did not answer in time` | Raise `SCRUM_LLM_TIMEOUT` |
| `no valid SCRUM after 3 attempts` | Make the intent smaller and more specific, or use a stronger model |
