# 2026-12-02: a formatter, tried and dropped; a white space hygiene check

Branch `build/whitespace-hygiene`, after `build/formatter` (pull request 26, closed without merging). The common rules asked for a formatter in each project's check. This is what its trial on Krios gave, and what is kept.

## Plan

Two plans, both validated by the user.

**The first, the formatter**: one formatter per language in `uv run tools/check.py`, and the sources formatted once in a commit of their own. Decided with it: Eclipse's formatter set to the current style, the same on Krios and on Farfield; `ruff format` for Python; one exception to "the baseline is never raised" for the format commit.

**The second, after the user read the pull request**: drop the formatter, keep a white space hygiene check, and correct the common rule.

**Test level**: none is new here. The hygiene command has unit and integration tests in its own repository; in this one the check must fail on planted faults, pass once they are repaired, and the pull request's CI run must show its line.

**Risks**: a tab or a trailing blank that is meant (a `<<-` heredoc in a script, the inside of a multi-line string) would be reported, and changed by the repair: no file here has one, and the repair names each file it touches. The pristine template under `templates/` must stay out of both.

## Found

- No style configuration existed. The Java code was regular: four spaces, 59 lines over 120 columns out of about 33,600.
- On a scratch copy of the sources of Krios and of Farfield: palantir-java-format changes 213 of Krios's 245 Java files (1,873 lines more), google-java-format in its AOSP style 239 (4,747 more). Both rewrite Farfield's Stonecutter comments and refuse two of its files.
- Eclipse's formatter, set to the style the code had, was the only one usable on both projects. It took three rounds of settings: the first cut two `else if` chains in two (`} else`, then `if` on the next line), found by the review; one setting, `keep_code_block_on_one_line`, made it fail on every file with no message.
- Spotless hooks itself to `gradlew build` unless told not to: a release build would have fetched the formatter and failed on a layout.
- ruff 0.17 formats the Python code blocks of Markdown files by default: it looked at 95 Markdown files, the decisions among them.
- The hygiene check, run on `main`: 11 files to repair outside `templates/` (tabs in the two `Constants.java`, nine files without a final newline), and 21 in the template.

## Done

- The formatter's pull request, 26: built, reviewed, green in CI, then closed without merging. Its branch is removed.
- 11 files repaired by `ratchet whitespace --fix` (`c3cb9f7`), white space only.
- The hygiene step in the check, its `--fix-whitespace` option, ADR-046. `ratchet whitespace` was added to the shared CI workflows repository for it (its pull request 16, merged); the check pins that repository's tag `v1.0.20`.

## Verified

- The repair is white space only: each of the 11 files is the same once its white space is removed. The check as it was on `main` passes on them: `check: 5 steps passed`.
- The new check, clean, on Windows: `0 finding(s)`, `ratchet sizes: 289 files checked, 14 over 600 lines, none grew`, `ratchet adr: 46 decisions in docs\adr, no number used twice`, `ratchet whitespace: 265 files checked, clean`, `BUILD SUCCESSFUL` for each mod's unit tests, `check: 6 steps passed`.
- The check fails when it must. Planted, then removed: a trailing space and an indentation tab in a Java file, a script left without its final newline. `check: 1 of 6 steps failed: white space`, each file named with the line of its first fault. `uv run tools/check.py --fix-whitespace` repaired both; the Java file came back to its committed content, byte for byte.
- `ratchet whitespace` itself: 73 tests in its own repository, green on Linux and Windows, each new one seen failing once.

## Not verified

- The check on Linux with the new step: the pull request's CI run shows it.

## What the user saw that the trial had not

The trial counted files and lines. The user read the diff: lines cut at 120 columns, often leaving a lone last argument on its own line, and lines joined, a condition pulled up onto the line above. Counted after his remark, the Eclipse format commit held 39 places with a line cut, 12 with two lines joined, 31 with spacing only. That branch's own decision file (also numbered 046, never merged) and its journal said the formatter never joined lines; that was false in those 12 places.

His words: "je trouve que c'est bizarre et pas spécialement utile". The decision is his: no formatter, the hygiene check if it is small.

## Tried and ruled out

- A formatter held to indentation only: the whole configuration for what three rules give.
- A git-only check (`git diff --check`): it does not see a missing final newline and repairs nothing.
- Spotless's own whitespace steps: a Gradle plugin in each build for three rules, where the project already runs `ratchet`.
- Repairing `templates/multiloader`: it is the pristine template.
