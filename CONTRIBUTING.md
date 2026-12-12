# Contributing to Riffs

## Before you start

- Read `README.md`, `CONTEXT.md` and `docs/prd.md`.
- **Open an issue before a large change.** Small fixes can go straight into a pull request.
- Use the words from `CONTEXT.md`.

## Running the project

See [`docs/development.md`](./docs/development.md).

## Proposing a change

1. Take on or open an issue. One issue, one short branch.
2. Write the failing test first, through the module's interface ([`docs/testing.md`](./docs/testing.md)).
3. Make it pass and refactor.
4. Update the documents the change touches. A decision that is hard to reverse earns an ADR.
5. Run `make check`.
6. Open a pull request and fill in the template, with the evidence for each "Done when" line.

The conventions are in [`docs/conventions.md`](./docs/conventions.md); the process in [`docs/process.md`](./docs/process.md).

## Using AI tools

AI tools are welcome. You read and understand every line, you run the checks and you answer for the change. AI contributors follow [`docs/conventions.md`](./docs/conventions.md).

## Personal data

Never commit real data, credentials or exports. Use anonymised fixtures ([`docs/testing.md`](./docs/testing.md)).
