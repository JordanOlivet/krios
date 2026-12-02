# ADR-046 — No layout formatter: a white space hygiene check

**Date**: 2026-12-02 · **Status**: accepted · **Amends**: ADR-045

The common rules (ADR-044) asked for a formatter in the check. Tried here first, it was dropped by the user on reading its pull request (26, closed without merging), and the common rule changed with it. This records the trial, so that the next proposal of a formatter starts from its numbers.

- No layout formatter, for Java or for Python. The check holds a floor instead, with no opinion on layout: no trailing white space, no tab in an indentation, a final newline (`ratchet whitespace`, the third command of the tool the file size ratchet comes from).
- The check runs it over the source files (Java, Gradle, Python, shell and batch scripts), `templates/` left out: the pristine template stays as its authors wrote it. `uv run tools/check.py --fix-whitespace` repairs what it reports, over the same files.
- What the trial measured, on Krios's 245 Java files, already regular (four spaces, 59 lines over 120 columns out of about 33,600):
  - palantir-java-format: 213 files change, 1,873 lines more. google-java-format in its AOSP style: 239 files, 4,747 lines more. Both also rewrite the Stonecutter comments of Farfield, the user's other project, and refuse two of its files.
  - Eclipse's formatter, set by 43 settings to the style the code had: 55 files change. Read as a diff: 39 places where a line is cut at 120 columns, often leaving a lone last argument on a line of its own; 12 where two lines are joined, though the settings were meant never to join; 31 where only spacing or indentation moves.
  - `ruff format` at 120 columns: the 10 Python files change, 344 lines more.
  - Each would also have raised sizes in `ratchet-baseline.txt`, against ADR-045.
- Why it is not worth it here: a formatter pays when several hands write in several ways. The user, on the Eclipse diff, in his words, translated: "odd, and not especially useful". It costs a configuration to keep and surprises at each version (one setting made the formatter fail on every file with no message; ruff 0.17 formats the Python code blocks of Markdown files, decisions included).
- Rejected with it: a formatter held to indentation only (a very wide line limit, no joining). It keeps the whole configuration for what three rules give.
- Not done: static analysis, in a pull request of its own.
