# GitHub Copilot Instructions

## Documentation
Every change updates the documentation in the same pull request, bug fixes included when behaviour or messages change:
- **Language Reference**: Update `docs/LANGUAGE-REFERENCE.md` with new syntax, semantics, and examples
- **README and Command line**: Update `README.md` (error handling, impediment codes) and `docs/CLI-REFERENCE.md`
- **Intent prompt**: Update `resources/scrum/intent-prompt.md` when syntax or rules change, otherwise AI providers write old code
- **Planning**: Names, links and answers are checked in `src/scrum/Planning.java` before a program runs. New statements and expressions need a place there
- **Roadmap**: Move finished items in `ROADMAP.md`
- **API Definitions**: If new API-related features are added, update `docs/API-DEFINITIONS.md` with detailed explanations and usage examples
- **IDE Extensions**: If the feature affects IDE support, update `ide-extensions/README.md` with installation instructions and feature descriptions
- **Examples**: Add relevant code examples to the `examples/` directory demonstrating the new feature

## Testing Requirements
When making changes to the Scrum language implementation, always add corresponding tests:
- **Language Features**: Any modifications to lexical parsing, statement parsing, expressions, operators, or language constructs must include test cases in the `test/scrum/` directory
- **New Functionality**: New language features require comprehensive test coverage demonstrating the feature works as intended
- **Bug Fixes**: Bug fixes should include regression tests that verify the fix and prevent future regressions
- **Test Location**: Follow the existing test structure - tests should mirror the `src/scrum/` package structure in `test/scrum/`

Test files should use JUnit and follow the existing naming convention (e.g., `LexicalParserTest.java`, `ScrumLanguageTest.java`).
