# Format of the synced data

Phones with different versions of the app sync with the same account, and an installed version cannot be fixed
afterwards. These rules say how the format may change without losing data.

The code is `SyncDocumentCodec` (documents) and `SyncMerge` (merge rules). `SyncDocumentFormatTest` holds a copy of the
documents of each version.

## Version 1

Every document has `schemaVersion` (1) and `serverUpdatedAt`, the server time of the last write, which the pull relies on.
Other times are epoch milliseconds. All fields are required.

| Document | Fields |
|---|---|
| `users/{uid}/days/{yyyy-MM-dd}` | `target`, `unit`, `targetUpdatedAt`, `glasses`: a map by glass id |
| a glass | `volume`, `unit`, `loggedAt`, `isRemoved`, `updatedAt` |
| `users/{uid}/settings/preferences` | `dailyTarget`, `glassVolume`, `volumeUnit`, `areNotificationsEnabled`, `notificationsFrequencyMinutes`, `reminderStartHour`, `reminderEndHour`, `themeMode`, `updatedAt` |

Units and themes are stored by the name of their enum constant, so renaming a constant changes the format.

## What an installed version does

- **It drops the fields it does not know.** A push reads the document, merges it and writes it back whole, with the known
  fields only.
- **It refuses a document with a higher `schemaVersion`.** It neither reads nor overwrites it. That one document stops
  the whole sync of this phone until the app is updated. Its data stays on the phone, and its changes stay pending.
- **It fails on a value it does not understand**, such as an unknown unit or a missing field, and tries again for ever.
- **It never reads again what it already pulled**, except the last minute.

## Rules

1. A new version of the app reads every earlier version of the format. Support for one is never removed: an account may
   not have synced for years.
2. A document is written in the new version when the app changes it. There is no migration of a whole account.
3. The name, type, unit and meaning of an existing field never change. Add a field with another name instead.
4. The merge rules are part of the format, since each phone applies them: a removed glass stays removed, a glass keeps
   its id, and the latest edit of a target or of the settings wins.

| Change | Raise `SCHEMA_VERSION`? |
|---|---|
| New field whose loss is harmless | No. It is optional when read, and missing means unknown, not a default value to save |
| New field that must not be lost | Yes: an older app would drop it |
| New unit, theme or other enum value | Yes: an older app would fail on it |
| Value that the app refused before, such as a reminder window that ends after midnight | Yes, for the same reason |
| Field removed, renamed, or with another meaning | Yes |
| Change of a merge rule or of the document ids | Yes |
| New kind of document, in its own collection | No: an older app does not read it. Deleting the synced data must cover it, in the app and on the website |

Raising the version stops sync on every phone not updated yet, so group such changes, and prefer a new collection when it
fits. The message that asks to update the app ([#48](https://github.com/opatry/h2go/issues/48)) must have been released
before the version is raised for the first time.

## Steps for a change

1. Decide with the table above.
2. If the version is raised: increase `SCHEMA_VERSION`, and decode according to the `schemaVersion` of the document.
3. If the app now reads a field that earlier versions ignored: set `pullCursor` to 0 in the Room migration. Otherwise,
   documents pulled before the update are never read again, and the field stays unknown on this phone.
4. In `SyncDocumentFormatTest`, add the documents of the new version. Never edit those of an earlier version: they must
   still decode.
5. Update this page, and the security rules if there is a new collection. Deploy the rules before the release.
