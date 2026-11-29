# Decisions Log

Append new decisions at the end; do not rewrite earlier entries.

## D-001 — One linked entry per description paragraph

Keep one linked entry per description paragraph for now. Revisit whether a paragraph should support multiple linked entries later. Checklist items remain single-entry conversions.

## D-002 — Approximate reminder delivery

Use WorkManager for the initial custom date/time reminders. Revisit exact alarms and relative reminders later.

## D-003 — Recurrence occurrence generation

Store each occurrence as an independent ledger entry and generate dates through a rolling 12-month window. Stopping a series preserves entries already created.

## D-004 — Recurring reminder inheritance

Apply the parent’s reminder timing pattern to future occurrences. Keep each occurrence’s reminders independently editable.

## D-005 — Recurrence source links

Represent source-to-occurrence links in the existing entry relationship graph using the recurrence relationship type.

## D-006 — Skipping one occurrence

Use the occurrence’s existing cancelled status; keep the entry and its history, and let the rest of the series continue.

## D-007 — Recurrence exceptions

Store skipped and moved occurrence dates under their existing series so generation cannot recreate an overridden date; keep occurrence links in the existing relationship graph.


## D-008 — Repeat setup and removal

Choose frequency and end date before generating a new repeat. Changing an existing end date does not erase entries already added. When removing the first entry, offer a choice to keep the other repeats or remove the entire repeat set.


## D-009 — One date-meaning field

Use **What this date means** (Event, Due by, Maybe on) consistently in capture, details, Settings, and Search. Do not expose a separate Task/Event/Occasion/Note kind selector.


## D-010 — Retire separate entry type

Use **What this date means** as the only entry classification in product behavior. Do not set, display, filter, or style entries by Task/Event/Occasion/Note type. Keep the old `entryType` database and backup field deprecated temporarily to preserve existing user data and compatibility.


## D-011 — Convert description paragraphs as a whole

Keep the current long-press action on a whole description paragraph and use the full paragraph as the new entry title. Partial text or sentence selection for conversion is out of scope.


## D-012 — Precise reminders when Android allows them

Use Android exact alarms only when the user grants system access; otherwise retain WorkManager delivery. Keep notification permission separate from exact-alarm access.


## D-013 — Optional Drive backups

Use the user-selected Android document-provider folder as a backup destination. Keep daily backups off by default, allow manual backup from Settings, and schedule opted-in daily backups through WorkManager within the user's chosen local-time window.


## D-014 — Signed APK releases

Publish signed APKs from `v*` tags with a Memoise-specific signing key stored in GitHub Actions secrets. Use the built-in `GITHUB_TOKEN` for release assets; do not reuse OSTTKey signing material.
