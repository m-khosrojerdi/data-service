# Session logs

This directory keeps a committed, per-session record of the work performed in
this repository.

## Structure

```
.session/
├── README.md
├── _template/
│   └── session.md
└── <YYYY-MM-DD-HHmm>-<short-slug>/
    ├── session.md      required
    ├── commands.log    optional
    └── changes.diff    optional
```

- One folder per session, named `<YYYY-MM-DD-HHmm>-<short-slug>`, for example
  `2026-12-27-0726-session-logging-setup/`.
- Copy `.session/_template/session.md` into the new folder and fill it in.
- Keep `session.md` up to date after significant steps, not only at the end of
  the session.
- `commands.log` can list chronological commands and their exit status.
- `changes.diff` can hold a `git diff` snapshot for the session.

## Rules

- `.session/` is committed to git; do not add it to `.gitignore`.
- Never record secrets: no `.env` values, JWTs/tokens, passwords, connection
  strings, cookies or authenticated request headers. Use `[redacted]`.
- Keep entries concise. Do not paste large command output, generated files or
  binary content.
- Link plans and other references (for example `.kilo/plans/...`) instead of
  duplicating them unless the content is needed for history.
- Use the session folder to capture decisions, changed files, verification and
  follow-ups so the next session can resume quickly.
