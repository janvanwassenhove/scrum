# Code signing policy

**Status: the releases are not signed yet.** SCRUM is applying to the SignPath Foundation. Once it is accepted, the
Windows setup wizard is signed as described here:

> Free code signing provided by [SignPath.io](https://about.signpath.io), certificate by
> [SignPath Foundation](https://signpath.org)

Windows then shows *SignPath Foundation* as the publisher. Until then, compare a download with `SHA256SUMS.txt` in the
[release](https://github.com/janvanwassenhove/scrum/releases).

## Who does what

| Role | Who |
|---|---|
| Committers and reviewers | [janvanwassenhove](https://github.com/janvanwassenhove) |
| Approvers | [janvanwassenhove](https://github.com/janvanwassenhove) |

A committer reviews every pull request from someone else before it is merged. An approver approves every release by hand
before it is signed. Everyone in the table must use multi-factor authentication for GitHub and SignPath.

## What is signed

Only what the [release workflow](../.github/workflows/release.yml) builds on GitHub from the source code in this repository.
The packages also contain open source software of others, listed in [THIRD-PARTY.md](../THIRD-PARTY.md). We do not sign
those files ourselves.

## Privacy policy

This program will not transfer any information to other networked systems unless specifically requested by the user or the
person installing or operating it. SCRUM collects no usage data.

That happens only when a program has an `#INTENT` block and an AI provider is available: SCRUM then sends that
text to the provider, with today's date and a description of the language, and the code around it only when you turn that on.
You choose the provider; without a choice, SCRUM only uses a `SCRUM_API_KEY` that you have set, or a
model that runs on your own computer. [What is sent](LLM-CONFIGURATION.md#what-is-sent) tells it exactly. What the provider
does with the text is in the privacy policy of that provider.

The install scripts download SCRUM from GitHub, under the
[privacy statement of GitHub](https://docs.github.com/site-policy/privacy-policies/github-general-privacy-statement).

## Changes to your computer, and removing SCRUM

The setup wizard asks before it adds `scrum` to the PATH and opens `.scrum` files with SCRUM.
[Installing SCRUM](SDK-INSTALLATION.md) shows how to remove everything again.

## Report a problem

Is a signed file not what it should be? Open an [issue](https://github.com/janvanwassenhove/scrum/issues), or write to
SignPath: support@signpath.io.
