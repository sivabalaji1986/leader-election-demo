---
name: git-commit
description: Commit changes for the leader-election-demo project ONE FILE PER COMMIT, each with its own message and a matching entry appended to docs/COMMIT_LOG.md. Use when the user asks to commit or save changes.
argument-hint: "[optional overall context/message]"
---

# Commit Changes — leader-election-demo (file by file)

`leader-election-demo` is a Spring Boot multi-module demo (`app-a`, `mock-app-b`,
`monitor`) plus supporting files (`pom.xml`, `docker-compose*.yml`, `lb/nginx.conf`,
run scripts, `README.md`). Commits go directly to the current branch — there is no
branch-per-issue or PR workflow here. Do not create branches or PRs unless the user
explicitly asks.

**Core rule for this project: commit each changed file as its own commit**, and for
every commit append a matching entry to `docs/COMMIT_LOG.md`. The changelog file is
staged together with the file it describes, so each commit contains exactly one
source/content file plus the one-line changelog update for it.

## Current state
!`git status --short`

## Recent commits for style reference
!`git log --oneline -8`

## Per-file diff (what each change is)
!`git diff HEAD`

## Steps

### 0. Make sure a repo exists

If `git status` above failed because this isn't a repository yet:
- `git init` (commit to the default branch, usually `main`).
- Create a `.gitignore` first if one is missing, covering: `target/`, `*.class`,
  `*.jar`, `.env`, `application-local.yml`, `*.log`, `.idea/`, `.vscode/`.
  Commit `.gitignore` as its own first commit (with its own COMMIT_LOG entry).

### 1. Build the list of files to commit

Take the changed paths from `git status --short`. **Never stage:**
- `target/` — Maven build output (every module: `app-a/target`, `mock-app-b/target`, `monitor/target`)
- `*.class`, `*.jar` — compiled artifacts
- `.env`, `application-local.yml`, or anything with real credentials/secrets
- `tmp/` and anything already covered by `.gitignore`

Stage by explicit path only — never `git add -A` or `git add .`.

Decide a sensible order (e.g. config/poms first, then code, then `README.md`).
Handle deletions and renames as their own commits too (`git rm <path>` for a
deletion; for a rename, stage both the old and new path in one commit).

### 2. For EACH file, do steps 2a–2c before moving to the next file

**2a. Draft a per-file commit message.** Derive the subject from that single
file's diff (the user's `$ARGUMENTS`, if given, is overall context — fold it in,
but each subject must describe *that file's* change). Match the repo style from
`git log` above: imperative subject under 70 chars; conventional prefixes are fine
when they read naturally (`feat:`, `fix:`, `docs:`, `refactor:`, `test:`, `chore:`).

```
<imperative subject under 70 chars, naming the one file's change>

<body — 1-3 bullets: what changed in this file and why>

Co-Authored-By: Claude <noreply@anthropic.com>
```

**2b. Append the matching changelog entry.** Create `docs/COMMIT_LOG.md` if it
doesn't exist (start it with a `# Commit Log` header). Insert a new entry directly
below the header (most recent first), describing just this file's commit:

```markdown
## YYYY-MM-DD — <subject line>

**File:** `path/to/the-one-file.ext`
**What:** <1-2 sentences on what changed in this file>
**Why:** <1 sentence on the motivation — bug fix, feature, rename, design decision, etc.>
```

Use today's actual date. Keep it tight — this is a scannable log.

**2c. Commit just this file + the changelog.**

```bash
git add <the-one-file> docs/COMMIT_LOG.md
git commit -m "$(cat <<'EOF'
<subject>

<body>

Co-Authored-By: Claude <noreply@anthropic.com>
EOF
)"
```

Then repeat 2a–2c for the next file. One file → one commit → one changelog entry.

### 3. Confirm

List each commit hash with its one-line subject, in the order they were made.
Do **not** push to `origin` unless the user explicitly asks — pushing is a
separate, confirmed action.
