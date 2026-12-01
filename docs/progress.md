# Memoise Progress Log

This is an append-only project log. Add new dated entries at the end; do not rewrite or remove earlier entries.

## 2026-11-07 — Documentation and current implementation checkpoint

### Source documents

- Added the complete Product Requirements & Technical Implementation Specification to [`product-requirements.md`](product-requirements.md). This is the source of truth for functionality and architecture.
- Added the complete UI/UX Design & Screen Layout Specification to [`ui-ux-specification.md`](ui-ux-specification.md). This is the source of truth for visual design and interaction patterns. The Canva/almanac presentation is a visual reference, not a strict template.

### Implemented

- Native Kotlin Android app using Jetpack Compose, Material 3, MVVM, Hilt, and Room/SQLite.
- Android compile and target SDK 37, minimum SDK 26, Java 17.
- Core ledger views: chronological Timeline, Unscheduled, and Overdue.
- Quick capture with a required title and optional date; entry detail editing, status/date-purpose changes, completion timestamp, and deletion.
- Preparations, follow-ups, and related entries, with Room-backed relationships, transactional creation, cycle validation for directed relationships, and cascading cleanup on deletion.
- Ordered checklist items with add, edit, completion, and delete actions.
- Compact activity history for entry creation, status changes, relationship creation, and checklist changes.
- Room schema snapshots and non-destructive migrations through schema version 3.
- Almanac-inspired styling cues including warm paper surfaces, serif display type, olive timeline marks, and restrained terracotta accents.

### Build, device verification, and repository

- The debug build assembled successfully and was provided for Pixel testing.
- The user has confirmed earlier delivered builds worked. The latest build includes the checklist and activity-history additions; explicit device verification of that latest checkpoint is still pending.
- Initialized the local Git repository on `main`, retained the GitHub repository's original `.gitignore` and `LICENSE`, and connected `origin` to `git@github.com:dranzerashi/memoise.git`.
- Pushed commit `d21d37e` (`Add Memoise Android ledger foundation`) on top of the remote's initial commit. The working tree was clean after the push.
- No CI/CD configuration was added.

### Planned work not yet implemented

Search, structured description blocks, notes, reminders/notifications, recurrence, backup and restore, the quick-capture widget and launcher shortcut, and broader accessibility/polish remain future work. Checklist and basic relationships/activity history are already implemented as described above.

## 2026-11-07 — Visual reference added

- Added the provided [Memoise Personal Ledger PDF](references/Memoise%20Personal%20Ledger.pdf) as the almanac-style visual reference. It informs design choices but does not override the product requirements or UI/UX specification.

## 2026-11-07 — Structured description paragraphs

- Added ordered description paragraphs to entry details. Paragraphs have stable IDs and support adding, editing, and removing while preserving their order.
- Added a Room `entry_description_blocks` table and non-destructive migration from schema version 3 to 4. Paragraph changes are recorded in entry activity history.
- `./gradlew assembleDebug` completed successfully. The updated build is ready for Pixel verification; device confirmation is pending. No automated test suite was run.

## 2026-11-07 — Pixel verification

- The user installed and verified the structured description paragraph build on their Pixel and confirmed it is working.
- This verified checkpoint is ready to commit and push before the next feature.

## 2026-11-07 — Description paragraph conversion

- Long-pressing a description paragraph now offers creation as a preparation or follow-up. The paragraph text fills the new entry title, the original paragraph remains unchanged, and the created entry stores stable source-entry and source-content references.
- The original entry shows a link to the created entry. Relationship creation continues to use the existing transactional path; no new schema migration was needed.
- `./gradlew assembleDebug` completed successfully. This build is ready for Pixel verification; device confirmation is pending. Converting only part of a selected paragraph remains future work.

## 2026-11-07 — Description paragraph action menu

- Moved paragraph Edit and Remove into the long-press context menu alongside relationship creation and linked-entry navigation. Removed the separate row buttons; Remove still asks for confirmation.
- `./gradlew assembleDebug` completed successfully. The adjusted menu build is ready for Pixel verification; device confirmation is pending.

## 2026-11-07 — Description paragraph actions

- The description context menu supports creating preparations/follow-ups, opening a linked entry, editing, and removing a paragraph. Current link cardinality is recorded as decision D-001.

## 2026-11-07 — Checklist item conversion

- Long-pressing a checklist item can create a preparation or follow-up with the item title prefilled. The original item retains a single link to the generated entry, and both records are saved with the relationship in one transaction.

## 2026-11-07 — Multi-item checklist conversion

- Checklist selection mode can convert multiple items into one preparation or follow-up. Each selected item keeps its own link to that shared entry; creation and linking are transactional.

## 2026-11-07 — Entry notes

- Added separate timestamped notes with add, edit, and remove actions, plus activity history entries for note changes.
- Added the `entry_notes` Room table and non-destructive migration from schema version 4 to 5.

## 2026-11-07 — Custom date/time reminders

- Added timestamped reminders with add, edit, enable/disable, and remove actions. Notifications use WorkManager and are approximate; completed or cancelled entries stop active reminders.
- Added the `entry_reminders` Room table and non-destructive migration from schema version 5 to 6.
- Delivery issue reported: reminders appear only while Memoise is open or in the background. Investigate on the Pixel when device access is available.

## 2026-11-07 — Recurring entry foundation

- Added daily, weekly, monthly, and yearly recurrence for dated entries. Occurrences are independent ledger entries, generated through a rolling 12-month window; stopping a series keeps existing occurrences.
- Added the versioned recurrence rule table and non-destructive migration from schema version 6 to 7.
- Debug build assembled successfully and is ready for Pixel verification. Editing a recurrence definition and choosing an edit scope remain future steps.

## 2026-11-07 — Relative reminders for recurring entries

- Added relative reminder choices including one week, three days, and one day before, plus on the day. Relative reminders follow scheduled-date changes.
- Future recurring occurrences inherit the parent’s reminder timing; parent reminder changes update upcoming copies, while editing an occurrence reminder makes it independent.
- Added non-destructive Room migrations from schema version 7 to 9. The updated debug build is ready for Pixel verification.

## 2026-11-07 — Reminder pattern selector

- Made reminder timing choices explicit when adding a reminder. Active recurring series can save a relative pattern even when its first occurrence’s reminder date has passed; the pattern applies to future occurrences.

## 2026-11-07 — Recurrence and reminder verification

- The user verified that recurrence and inherited reminder patterns work on the Pixel.

## 2026-11-07 — Recurrence source navigation

- Added a source-entry link from each occurrence’s detail screen and recorded current recurrence/reminder behavior in `docs/features.md` for later migration into in-app Help.
- Source links use the existing entry relationship graph. Existing recurrence occurrences are connected during migration from schema version 9 to 10.

## 2026-11-07 — Plain-language UI labels

- Applied the approved wording pass to entry status, date meaning, next steps, recurrence, reminder state, history, and relationship sections. Added confirmation before ending future repeats; existing entries remain.
- Named the flexible task date “Planned date” to distinguish it from an event or a due date.

## 2026-11-07 — Date-purpose wording

- Changed the date-purpose choices to “Event”, “Due by”, and “Maybe on”.

## 2026-11-07 — Entry date-purpose layout

- Placed Status and “What this date means” selectors side by side when an entry has a date. The build is ready for Pixel verification.

## 2026-11-07 — Local search

- Added a Search destination for titles, description paragraphs, notes, checklist items, and linked entry titles, with status, type, and date filters.
- Added a Room FTS4 index with database triggers and migration from schema version 10 to 11. The debug build is ready for Pixel verification.

## 2026-11-07 — Search filters

- Added selectable date ranges and filters for entries with or without links.

## 2026-11-07 — Versioned JSON export

- Added a Settings action that exports a transactionally consistent snapshot of entries, links, descriptions, checklists, notes, history, reminders, and recurrence rules through Android’s document picker.
- The portable JSON includes app/database versions, a backup format version, and a SHA-256 integrity digest. The debug build is ready for Pixel verification.

## 2026-11-07 — JSON restore

- Added JSON restore with checksum, schema, duplicate, and reference validation before confirmation. Replacing the ledger runs in one Room transaction; reminders are rescheduled afterward.

## 2026-11-07 — Full database backup

- Added full SQLite snapshot export through the document picker. `VACUUM INTO` creates a consistent snapshot that includes committed WAL data; older SQLite versions are directed to JSON export. The debug build is ready for Pixel verification.

## 2026-11-07 — Full database restore

- Added full snapshot restore with SQLite integrity/schema checks, an entry/link preview, confirmation, and transactional table replacement. Search indexing is rebuilt through database triggers, and reminders are rescheduled.

## 2026-11-08 — Full database restore compatibility

- Removed the strict SQLite `integrity_check` gate after it rejected a snapshot that opens correctly on the OnePlus device. Restore still checks schema compatibility, foreign keys, record references, and applies changes transactionally.

## 2026-11-08 — OnePlus restore integrity check

- Kept the integrity gate and ran SQLite's check on the private writable import copy. OnePlus SQLite 3.44.5 then returned `ok` for the backup; the original file remains unchanged.

## 2026-11-08 — Quick capture widget and launcher shortcut

- Added a small Memoise-styled plus widget and an app-icon shortcut; both open the existing quick-capture screen directly. The debug build is ready for Pixel verification.

## 2026-11-08 — Reminder worker database recovery

- Centralized Room migrations so the background notification worker opens the current database schema. On app startup, future enabled reminders for active entries are scheduled again. The debug build is ready for Pixel verification.

## 2026-11-08 — Pixel reminder worker verification

- Confirmed on Pixel 7a: the background worker opened the version 11 database, returned success, and recorded the reminder as sent. Temporary test data and its notification were removed.

## 2026-11-08 — Skip one recurring entry

- Added **Skip this one** for active future occurrences. It marks only that entry cancelled; it and the other occurrences remain in the same series. Confirmed on Pixel 7a with a monthly series containing multiple future entries.

## 2026-11-08 — Recurrence exceptions

- Added per-series exceptions for skipped and moved occurrences. The generator now respects them; date changes return to normal generation when moved back to the original date. Added Room migration 11→12 and preserved exceptions in JSON and database backups. The debug build is ready for Pixel verification.
- Migration also records already-cancelled occurrences as skipped exceptions so deleting one later will not recreate it.

## 2026-11-08 — Pixel recurrence exception verification

- Confirmed on Pixel that a moved monthly occurrence stays on its new date after reopening and is not recreated on the original date.

## 2026-11-08 — Open entries from reminders

- Reminder notifications now open the matching ledger entry when tapped. The debug build is ready for Pixel verification.

## 2026-11-08 — Screen-reader labels for symbol controls

- Added spoken labels for the add-entry control, date-clearing action, and checklist, note, and reminder menus. Hid the decorative search glyph from screen readers. The debug build is ready for Pixel verification.

## 2026-11-08 — Screen-reader actions for entry content

- Exposed the existing description and checklist context-menu actions as TalkBack actions, including linked-entry navigation and editing. Deletion still follows the existing confirmation flow for description paragraphs.

## 2026-11-08 — Accessibility pass

- Added screen-reader labels and headings, direct TalkBack actions for description and checklist content, and item labels for checklist controls.
- Set 48 dp minimums for custom clickable rows, kept status cues understandable without colour, and added a higher-contrast light palette for Android’s high-contrast-text setting.
- Let search filters and date/status fields stack at larger text scales or narrow widths. The debug build assembles successfully.

## 2026-11-08 — Keep regular palette outside accessibility setting

- Restored the standard almanac colors for ordinary use. The stronger palette now follows Android’s high-contrast-text preference; TalkBack semantics remain present without changing the normal visual design.

## 2026-11-08 — Checklist row alignment

- Centered checklist text within its touch area so it aligns vertically with the checkbox. The debug build assembles successfully.

## 2026-11-08 — End date for repeating entries

- Added an end-date picker to the repeating entry and used the existing series end field to stop generating dates beyond it. Existing entries are preserved, and the end date can be cleared with **Never**. No database migration was needed.

## 2026-11-08 — Repeat setup and source removal choices

- Reworked first-time repeat setup so frequency and end date are saved together before occurrence generation begins. Existing end-date changes use an explicit **Apply changes** action.
- Added a choice when removing the first entry: keep remaining repeats, or remove all repeats and their saved details.

## 2026-11-08 — Appearance preference

- Added **System default**, **Light**, and **Dark** choices in Settings, persisted with Preferences DataStore and applied across the app. Android’s high-contrast text preference continues to adjust the light palette.
- `./gradlew assembleDebug` completed successfully. The combined recurrence and appearance build is ready for device verification.

## 2026-11-08 — In-app Help

- Added a Help screen under Settings with plain-language explanations of dates, repeats, reminder inheritance, and backups.

## 2026-11-08 — Search refinements

- Added five recent searches with quick reuse and clear controls. Search result titles and matching content excerpts emphasize matched words.

## 2026-11-09 — About Memoise

- Added the app version, product description, and concise local-storage and backup information to Settings.

## 2026-11-09 — Notification settings

- Added notification permission status and a link to Android’s Memoise notification settings. Added a saved default time used to initialize newly created reminders; existing reminders are unchanged.

## 2026-11-17 — Description during capture

- Added an optional description paragraph to quick capture and related-entry capture. The description saves in the same database transaction as the entry and its relationship.

## 2026-11-17 — Reminder during capture

- Added optional custom or date-relative reminders during quick and related-entry capture. Entry, description, relationship, and reminder save together; relative timing follows the final entry date.

## 2026-11-17 — Checklist during capture

- Added optional checklist steps during quick and related-entry capture. The entry, checklist, description, reminder, and relationship are saved in the same transaction.

## 2026-11-17 — Optional entry kind

- Added optional Task, Event, Occasion, and Note choices during capture and entry editing. Existing Search kind filters now have assignable values.

## 2026-11-17 — Entry kind default and input focus

- Made the kind selector visible throughout capture, with Event as the configurable initial default in Settings.
- Moved focus to newly shown description and checklist inputs, and restored focus to these fields after adding a paragraph or step.


## 2026-11-17 — Date meaning selector alignment

- Replaced the separate entry-kind selector with the same **What this date means** choices used in entry details: Event, Due by, and Maybe on. Event is the configurable default. Search uses this same meaning filter.
- Kept the capture and detail input-focus improvements.


## 2026-11-17 — Deprecated duplicate entry type

- Removed Task/Event/Occasion/Note type from active requirements and app behavior. **What this date means** is the only classification used by capture, details, and Search. The legacy database/backup field is retained only for compatibility.


## 2026-11-18 — Description conversion scope

- Kept conversion at the whole-paragraph level and aligned the requirements and UX specification with the current interaction. Partial sentence conversion is out of scope.


## 2026-11-18 — Scheduled time for entries

- Added optional scheduled times during capture and entry editing, shown alongside dates in the ledger, Search results, and linked-entry lists. Removing an entry date clears its scheduled time. The time picker follows the device’s 12/24-hour setting and remains separate from reminders.

## 2026-11-18 — Paginated timeline

- Switched the dated timeline to load entries in pages around today, with nearby pages loading as the user scrolls.

## 2026-11-18 — Relative reminder time changes

- Added background rescheduling of enabled date-relative reminders after device clock or time-zone offset changes. Recurring entries keep their series time zone.

## 2026-11-18 — Repeat setup during capture

- Added optional repeat frequency and end-date setup to new-entry capture. The entry and repeat series are saved together before future entries are generated.

## 2026-11-18 — Capture draft restoration

- Made added checklist steps survive Android process recreation while the capture screen remains open.

## 2026-11-29 — Precise reminder scheduling

- Added optional Android exact-alarm scheduling for reminders when system access is granted, with WorkManager fallback, settings access, and schedule restoration after reboot and time changes.

## 2026-11-29 — Google Drive backup

- Added a user-selected Drive folder, manual full backup, and opt-in daily backup window with latest backup status in Settings. Daily backup remains disabled by default.

## 2026-11-29 — Signed APK release workflow

- Added a tag-triggered GitHub Actions workflow for signed release APKs, signature verification, SHA-256 checksums, and GitHub Releases. Documented the required Memoise-specific Actions secrets and release steps.

## 2026-12-02 — Today ledger widget

- Added a resizable home-screen widget that shows today's dated entries, opens entries directly, and offers quick capture when the list is empty.

## 2026-12-02 — In-app usage guide

- Expanded Help into a concise guide to Memoise workflows and less visible actions, and moved its link to the bottom of Settings.
