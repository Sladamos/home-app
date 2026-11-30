# 0007. Squash merge of pull requests into main

- Status: Accepted
- Date: 2026-11-30

## Context

Work happens on short-lived branches, one small commit per step
(Conventional Commits). A pull request into `main` usually contains many such
commits. The history of `main` is the input for release changelogs
(GitHub Releases built from Conventional Commits) and for reverting changes.

## Decision drivers

- A readable, linear history of `main`: one entry per delivered change.
- Every commit on `main` builds and passes CI.
- A delivered change can be reverted with a single `git revert`.
- Changelogs generated from Conventional Commits on `main`.

## Considered options

1. Merge commit (all branch commits plus a merge commit on `main`).
2. Rebase and merge (all branch commits replayed linearly on `main`).
3. Squash and merge (one commit per pull request on `main`).

## Decision

We will merge every pull request into `main` with **squash and merge**.

- The pull request title is the squashed commit message and follows
  Conventional Commits (e.g. `refactor(books): persistence on Flyway`), because it
  feeds the changelog.
- The pull request description summarises the steps; the step-by-step commits
  stay visible in the closed pull request on GitHub.
- The branch is deleted after the merge.
- A branch started from another unmerged branch is rebased onto `main` after the
  squash (`git rebase --onto main <old-base> <branch>`).

## Consequences

### Positive
- `main` is linear; each commit is one reviewed, CI-green change.
- Reverting a whole change is one `git revert`.
- Changelogs contain one line per change instead of every intermediate step.

### Negative / trade-offs
- Step-level history is not on `main`; `git bisect` stops at pull request
  granularity, so pull requests should stay small.
- Branches stacked on an unmerged branch need a rebase after the squash.

### Follow-ups
- GitHub repository settings: allow only squash merging, default commit
  message = pull request title and description, delete head branches automatically.
