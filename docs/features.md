# Memoise features

This document records current product behavior. The in-app Help guide summarizes the main workflows and less visible actions.

## Recurring entries

- A dated entry can repeat daily, weekly, monthly, or yearly.
- Starting a repeat opens one setup dialog for frequency and optional end date. Occurrences are generated only after **Start repeating** is chosen.
- Memoise stores occurrences as independent entries and keeps a rolling window of up to 12 months of future dates.
- A series can have an end date. After it, Memoise adds no new repeats; entries already in the ledger stay, even when scheduled after that date. Choosing **Never** removes the end date. Changing an existing end date is applied with **Apply changes**.
- Each occurrence links to its source through the same entry relationship graph used by preparations, follow-ups, and related entries. Open an occurrence and use **Source: _entry title_** under **Repeat** to navigate to the series source. The source lists its generated entries under **Occurrences**.
- Stopping a series preserves its source and all occurrences already created. No further occurrences are generated.
- Completing or cancelling an occurrence affects only that entry; the series continues.
- **Skip this one** marks a future occurrence cancelled and leaves the other repeats unchanged.
- Skipped entries and one-off date changes are kept as exceptions to the series, so Memoise will not recreate the original occurrence after it is skipped, moved, or removed. Moving an occurrence back to its original date clears that exception.
- Repeat exceptions are included in both JSON exports and full database backups.
- Editing an occurrence’s title, date, status, notes, or relationships does not change other occurrences. Editing the source does not rewrite occurrences already created.
- When the first entry is removed, the user can remove only that entry (the oldest remaining occurrence becomes the source) or remove all repeats and their saved details.

## Reminder inheritance

- A reminder can use a custom date/time or a relative pattern: one week before, three days before, one day before, or on the day, at a chosen time.
- Relative reminders follow the entry’s scheduled date. A relative pattern can be saved on an active series even if its reminder time for the first occurrence has passed; it applies to future occurrences.
- When the device clock or time-zone offset changes, Memoise recalculates and reschedules enabled relative reminders. Ordinary entries use the device’s current time zone; recurring entries keep the time zone saved with their series.
- Recurring occurrences inherit the source’s reminder patterns. A custom reminder on the source is carried forward using its day offset and time of day.
- Changing, disabling, or removing a source reminder updates, disables, or removes its inherited copies on occurrences. Editing or toggling an occurrence’s reminder detaches it so it can be managed independently.
- Stopping a series leaves reminders on existing occurrences in place.
- On Android 12 and later, Settings offers optional **precise reminder timing** access. With access, Memoise schedules reminders with Android's exact alarm service; without it, Memoise uses WorkManager and delivery may be later than chosen. Android notification permission is required in either case.
- Exact schedules are restored after device restart and recalculated after clock or time-zone changes. If exact-alarm access is removed, reminders fall back to WorkManager when Memoise next refreshes its schedules.

## Accessibility

- Symbol-only controls have spoken labels, and screen readers can invoke the existing description and checklist actions without relying on a long press.
- Section titles are exposed as headings. Checklist controls announce the item they change, and date, status, and search filters announce their purpose and current value.
- Custom clickable rows have at least a 48 dp touch area. Status is also described with text or a completion mark, not colour alone.
- Text uses scalable units. Search filters and the entry status/date-meaning pair stack at large system text sizes or on narrow screens.
- Android’s high-contrast-text setting selects a stronger light palette; the normal almanac palette remains in use otherwise. Dark-theme text colors already have strong contrast.

## Appearance

- Choose **System default**, **Light**, or **Dark** in Settings. The choice is saved on this device and applied across the app. System default follows Android’s current appearance setting.

## Help

- A **Help and usage guide** link appears at the bottom of Settings. It explains navigation, capture, date meanings, hidden long-press actions, relationships, repeats, reminders, search, widgets, and backups in plain language.

## Search

- The Search screen keeps the five most recent submitted searches on this device. Select one to search again, or clear the list.
- Matching words are emphasized in entry titles and in the matching content excerpt.
- Search can filter by status, date meaning, date, and whether an entry has links.

## About

- Settings shows the Memoise name, short product description, app version, and a note that the ledger is stored locally unless the user exports a backup.

## Google Drive backups

- Choose a folder through Android's document picker; Memoise uses the selected folder as a backup destination, not as a synced copy of the ledger.
- Create a complete database backup in that folder at any time from Settings.
- Daily backups are opt-in and remain off until enabled. Choose a daily time window; Android may run the backup later if the network or Drive folder is unavailable during that window.
- Settings shows the latest backup time or the most recent failure. Changing the selected folder updates where future backups are saved.

## Notification settings

- Settings shows whether Android allows Memoise to send notifications and links to Android’s notification settings for this app.
- On Android 12 and later, Settings shows whether Android allows precise reminder timing and can open the system’s **Alarms & reminders** access page. Without this access, reminders use approximate scheduling.
- Set the starting time for newly created reminders. This does not create reminders automatically and does not change existing reminders.
- Choose the default for **What this date means** on new entries: **Event**, **Due by**, or **Maybe on**. Event is the initial default; changing it does not affect existing entries.

## Home-screen widgets

- The Quick Capture widget opens a new entry directly.
- The Today widget lists entries scheduled for the current local day, in scheduled-time order. Tap an entry to open it; when there are none, tap the empty state to add one.
- The Today widget refreshes after ledger changes and periodically so it advances to the new date.

## Quick capture

- New-entry and related-entry capture can include an optional description paragraph. The entry, relationship, and paragraph are saved together; title remains the only required field.
- Capture can also include an optional custom or relative reminder. Its initial time comes from the reminder default in Settings; creating a reminder still requires notification permission.
- Capture can include an optional checklist with multiple steps. The steps save together with the entry and any relationship, description, or reminder.
- New-entry capture can optionally set a repeat frequency and end date. Memoise creates the repeat series and first set of future entries when the entry is saved.
- **What this date means** is shown directly during capture and in entry details, using the same choices: **Event**, **Due by**, or **Maybe on**. New entries default to Event; choose another default in Settings.
- Add an optional scheduled time after choosing an entry date. The time appears with dated entries and is separate from reminder time; removing the date also removes its scheduled time.
