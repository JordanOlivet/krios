# ADR-044 — The common process rules: one file per decision, a journal, a status file

**Date**: 2026-12-02 · **Status**: accepted · **Amends**: the "Conventions and process" section `CLAUDE.md` had

On 2026-12-02 the user settled rules common to all his projects (process, code quality, tests, project memory), kept in his Claude setup. Farfield moved onto them first; Krios follows, with the same procedure. Until then the decisions lived in one file, `docs/DECISIONS.md`, that every session was asked to read whole, and each working day wrote a progress log that parallel branches all appended to.

- One file per decision, `docs/adr/NNN-title.md`, and an index, `docs/adr/README.md`, with one line per decision and its status. A decision file is never rewritten: a new decision amends or supersedes it, and the index marks the old one. A branch takes the next free number; the one merged second renumbers its own at the rebase.
- An ADR is for a structuring decision: architecture, a contract or a format, a dependency, a rule to follow, or a rejected alternative someone will propose again. A bug's diagnosis, a tuning or the detail of a fix goes in the journal.
- A journal, `docs/journal/YYYY-MM-DD-subject.md`, one file per subject, written by the branch that does the work: the plan when there is one, what was found, done, verified and not verified, what was tried and ruled out.
- `docs/STATUS.md` holds the current state and the prioritized next steps, nothing else. The pull request that changes them rewrites it.
- The daily logs of `docs/progress/` end on 2026-12-02 and stay as an archive.
- A change reaches `main` by a pull request merged by rebase: its commits stay on `main`, extraction commits first, each one building. Docs, skills and other minor changes that cannot disturb another session may still go straight to `main`, as the user decided on 2026-11-25.
- `CLAUDE.md` follows the common template: what this is, commands, test levels, hot paths, architecture, departures from the global rules, gotchas.
- The project's Markdown files are not hard-wrapped: one line per paragraph and per list item. Most were written that way; the six that were wrapped were unwrapped, which formats them and rewrites none. The archived daily logs keep their wrap.
- Rejected: converting the 18 daily logs into journal files (nobody needs them in another shape).
- Rejected: a status reviewed by hand for each of the 43 decisions. None says it was superseded as a whole: the index marks "amended by" from the relation a decision states in its status line or its first paragraph, and five more were marked by hand at the review (ADR-027 on 012, 017 and 022, ADR-028 on 013 and 018).
- Checked: the script that split `docs/DECISIONS.md` joined the 43 files and the two sections that were not decisions back into the original text, byte for byte; the index links and the files are the same set. The unwrap script proved, for each of the six files, the same HTML before and after and the same words in the same order.
