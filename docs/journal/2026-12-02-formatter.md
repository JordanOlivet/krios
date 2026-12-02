# 2026-12-02: a formatter in the check

Branch `build/formatter`. The common rules ask for a formatter in each project's check, blocking in CI. This is its pull request on Krios; static analysis follows in another.

## Plan

Validated by the user before any change.

**Goal**: one formatter per language in `uv run tools/check.py`, and the sources formatted once.

**Found by the scout**, on a scratch copy of the sources of Krios and of Farfield (the user's other project, which takes the same tools):

- No style configuration exists. The Java code is already regular: four spaces, nearly all of it under 120 columns (59 lines over).
- Four Java formats were tried. palantir-java-format changes 213 of the 245 files and adds 1,873 lines; google-java-format in its AOSP style changes 239 and adds 4,747. Both break Farfield's Stonecutter comments, so they cannot be the common choice. Eclipse's formatter, set to the style the code has, changes 81 files of that copy (the template's among them) and adds 25 lines, and removes no character but white space. A whitespace-only format changes 17 files and enforces nothing.
- `ruff format` at 120 columns changes the 10 Python files and adds 344 lines.
- The reformatting makes files of `ratchet-baseline.txt` grow: two Java files by a few lines, the three Python ones by more.

**Approach**, these commits in order:

1. The sources reformatted, format only, with the baseline's sizes set again in the same commit.
2. The formatters in the build and in the check: Spotless with Eclipse's formatter in each mod, `ruff format` for Python, a `--format` option to apply both; the ADR.
3. After the merge: `.git-blame-ignore-revs`, so that `git blame` skips the reformatting commit.

**Test level**: none is new. The reformatting is proven format-only: each Java file is the same once its white space is removed, each Python file parses to the same tree. The mods' builds, unit tests and GameTests must stay green, and a planted indentation fault must fail the check.

**Risks**:

- The rule says the baseline is never raised. The user allowed one exception: the format-only commit, proven such, sets the listed sizes again. No file is added to the list.
- The Eclipse configuration is a file to keep: about forty settings.
- Eclipse wraps a line only when it passes 120 columns and never joins lines, so it does not make the code uniform where two layouts both fit.

**Decided with the plan** (the user): Eclipse's formatter set to the current style, the same on both projects; the one-time exception for the baseline; Python formatted in the same pull request.

## Done

- The sources formatted, format only (`174e3f6` on the branch): 55 Java files and the 10 Python ones, with the sizes of `ratchet-baseline.txt` set again in the same commit.
- The formatters in the build and the check: Spotless with Eclipse's formatter in each mod's root build, `tools/format/eclipse-java.prefs` (43 settings), `ruff.toml`, the check's steps and its `--format` option, ADR-046. `ruff.toml` joins Industry's CI paths.

## Verified

- Format only: each of the 55 Java files is the same once its white space is removed; each of the 10 Python files parses to the same syntax tree. No Java file took CRLF endings.
- The baseline lists the same 14 files. Four Java ones moved by one to three lines (two up, two down); `gen_textures.py`, `client_acceptance.py` and `server_acceptance.py` grew by 68, 72 and 156.
- The check as it was on `main`, on the formatted sources and before the formatters joined it: `check: 5 steps passed`. So the format commit passes the check of its own time.
- A dry run of `gradlew build` lists no Spotless task: only the check runs the formatter.
- The new check, clean, on Windows: `0 finding(s)`, `ratchet sizes: 289 files checked, 14 over 600 lines, none grew`, `ratchet adr: 46 decisions in docs\adr, no number used twice`, `10 files already formatted`, `BUILD SUCCESSFUL` for each mod, `check: 6 steps passed`.
- The check fails when it must. Three faults planted, then removed: a mis-indented Java line in each mod, a badly laid out Python line. `check: 3 of 6 steps failed: format, Python, format and unit tests, core, format and unit tests, industry`. `uv run tools/check.py --format` then put both Java files back to their committed content, byte for byte.
- The branch was reviewed by an agent that had the diff and the rules only, on a first version of the format commit. What it found is under "Found on the way"; the format commit was redone with corrected settings, and everything above was run again on the result.

## Found on the way

- The review found two `else if` chains cut in two by the formatter (`} else`, then `if (...)` on the next line, its body pushed right). The setting `keep_else_statement_on_same_line` did it, on a condition that was already wrapped. Without it, no file of Krios or of Farfield has the fault. The format commit was made again from the plan's commit: the branch had not been pushed.
- The review also found that Spotless hooks itself to `gradlew build`. A release build would have fetched the formatter and failed on a layout, before the check could report. `enforceCheck = false` leaves the formatter to the check.
- A declaration whose hand layout broke after `=` was pulled back onto one line over 120 columns. `alignment_for_assignment` lets the formatter break there; 17 lines of the mods' Java stay over 120 columns: declarations and expressions with long fully qualified names, where the formatter finds no place to break.
- ruff 0.17 formats the Python code blocks of Markdown files by default: its first run looked at 105 files, 95 of them Markdown. None changed, but a later code block in a decision's file would have been rewritten. `ruff.toml` holds it to `*.py`.
- One Eclipse setting tried for the style, `keep_code_block_on_one_line`, makes the formatter fail on every file with no message. It was found by adding the settings one at a time on one file.

## Not verified

- The check on Linux, with Spotless reading the configuration two folders above each mod: the pull request's CI run shows it.

## Not done

- `.git-blame-ignore-revs`: it needs the format commit's hash on `main`, which the rebase merge changes. It follows the merge, in a commit of its own.
- The Java files of `templates/multiloader`, the pristine template, are not formatted.
- Static analysis, in another pull request.

## Tried and ruled out

- palantir-java-format and google-java-format: see the plan and ADR-046.
- One Gradle run for both mods: each mod is its own build, so the check starts two.
- Formatting the Gradle files and the JSON resources: no caller asks for it.
- A ternary chain laid out flat (`alignment_for_conditional_expression_chain`): it put the last branch out of line with the others.
