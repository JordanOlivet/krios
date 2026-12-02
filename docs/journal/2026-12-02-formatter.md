# 2026-12-02: a formatter in the check

Branch `build/formatter`. The common rules ask for a formatter in each project's check, blocking in CI. This is its pull request on Krios; static analysis follows in another.

## Plan

Validated by the user before any change.

**Goal**: one formatter per language in `uv run tools/check.py`, and the sources formatted once.

**Found by the scout**, on a scratch copy of the sources of Krios and of Farfield (the user's other project, which takes the same tools):

- No style configuration exists. The Java code is already regular: four spaces, nearly all of it under 120 columns (59 lines over).
- Four Java formats were tried. palantir-java-format changes 213 of the 245 files and adds 1,873 lines; google-java-format in its AOSP style changes 239 and adds 4,747. Both break Farfield's Stonecutter comments, so they cannot be the common choice. Eclipse's formatter, set to the style the code has, changes 81 files and adds 25 lines, and removes no character but white space. A whitespace-only format changes 17 files and enforces nothing.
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
