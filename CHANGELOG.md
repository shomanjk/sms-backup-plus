# Changelog

All notable changes to **this unofficial maintained fork**
([shomanjk/sms-backup-plus](https://github.com/shomanjk/sms-backup-plus))
are documented in this file.

This project uses its own SemVer (`0.x` while pre-1.0). Version numbers
here are **not** jberkel SMS Backup+ releases and are independent of henrichg
`1.7.0`.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

## [0.2.8] - 2026-12-30

`versionCode` 1815.

### Fixed

- RCS/MMS messages sent or received within the same second could be missing from
  the backup. Their dates only have a resolution of one second, which caused two
  problems:
  - Different messages could get the same `Message-ID`, and Gmail may then keep
    only one of them. The ID now also depends on the message's transaction ID and
    content.
  - Messages with the same date as the last one backed up were never looked at
    again. The app now remembers which messages of that second it has backed up,
    and picks up the others on the next backup.

### Known issues

- Messages which are already missing are not added automatically.
- RCS/MMS messages backed up by earlier versions have a different `Message-ID`.
  Backing them up again, for example after clearing the app's data, creates
  duplicates. Use **Skip** on the first backup to avoid this.

## [0.2.7] - 2026-12-30

`versionCode` 1814.

### Fixed

- An incoming message could cancel a running backup or restore. A background job
  now only cancels the backup it started. If another backup or restore is already
  running, the job tries again later instead of queueing behind it.
- A scheduled backup that failed, for example because of a dropped connection,
  waited for the next regular interval. It now gets up to four quick retries
  first (after 30 seconds, then 1, 2, and 4 minutes). Login problems are not
  retried quickly.

## [0.2.6] - 2026-12-30

`versionCode` 1813.

### Added

- Warn when Android 17 hides restricted messages (most RCS chats, some SMS) from
  the app. Backups used to skip them and still report success. The warning appears
  on the main screen, after a manual backup, in the sync log, and once as a
  notification. Tap it for the `adb` command that grants access.

### Changed

- README, Welcome, About, and ROADMAP: describe how RCS backup works and the
  Android 17 restriction. Long-term device verification so far was on Android 16.

## [0.2.5] - 2026-08-18

`versionCode` 1812.

### Changed

- Drop in-app Welcome / What's new / About “experimental” and “not ready for
  daily use” warnings after maintainer device testing. Keep unofficial-fork
  and same-`applicationId` install notes. README matches.

## [0.2.4] - 2026-08-18

`versionCode` 1811.

### Changed

- Transient IMAP/network failures (`SocketException`, DNS failures, timeouts, and the
  known “Unable to get IMAP prefix” Gmail glitch) are treated like other connectivity
  skips: logged with exception detail and retried by WorkManager, without posting an
  “SMSBackup+ error” notification. Auth, permission, and other messaging errors still
  notify as before.

## [0.2.3] - 2026-07-30

`versionCode` 1810.

### Changed

- Replace deprecated `stopForeground(boolean)` with `stopForeground(STOP_FOREGROUND_REMOVE)`
  in `SmsBackupService` / `SmsRestoreService`.
- Replace deprecated no-arg `Handler()` with `Handler(Looper.getMainLooper())` in `App` and
  `SMSBackupPreferenceFragment`.
- Replace deprecated `Bundle.getParcelable(String)` / `getParcelableArray(String)` with the
  type-safe `BundleCompat` equivalents in `Dialogs` and `AccountManagerAuthActivity`.
- Replace deprecated `android.R.string.yes` / `no` with the already-localized,
  non-deprecated `android.R.string.ok` / `cancel` (avoids shipping an
  untranslated confirmation dialog in non-English locales).
- Bump CI actions (`actions/upload-artifact` to v7, `mikepenz/action-junit-report` to v6) to
  clear a Node 20 deprecation warning.

## [0.2.2] - 2026-07-30

`versionCode` 1809.

### Fixed

- Do not crash when a WorkManager-driven backup finishes or is canceled.
  `SmsBackupWorker` constructs `SmsBackupService` outside the system lifecycle,
  so `stopForeground()` / `stopSelf()` could throw `NullPointerException`
  (`class name is null`) and kill the process after a successful run.

## [0.2.1] - 2026-07-20

`versionCode` 1808.

### Fixed

- Do not `cancelAll()` WorkManager jobs on every process start. Cold-starting for
  a ContentUriTrigger previously cancelled the observer that woke the app
  (dropping the SMS/MMS change) and could leave the 2‑hour REGULAR safety net
  cancelled, so backups stalled until the UI was opened. Process start now
  *ensures* jobs with `ExistingWorkPolicy.KEEP`; full cancel/reschedule remains
  for auto-backup settings changes. After each backup, re-ensure jobs are armed.

## [0.2.0] - 2026-07-17

`versionCode` 1807.

### Changed

- Replaced Firebase JobDispatcher / AlarmManagerDriver with AndroidX WorkManager
  (`SmsBackupWorker`, rewritten `BackupJobs`). Regular backups use unique
  one-time work rescheduled after each run; incoming uses ContentUriTrigger
  (primary) plus SMS/MMS broadcast receivers (secondary). ContentUriTrigger
  watches `content://sms` and `content://mms` (RCS often writes to MMS).
- Removed the “old scheduler” preference; WorkManager is the only scheduler.
- Request `POST_NOTIFICATIONS` at launch on Android 13+ (optional for backup).
- Calendar list uses `CALENDAR_DISPLAY_NAME` (Android 15+).
- Unit tests: Robolectric 4.14.1 + WorkManager test helpers.

### Fixed

- WorkManager backups now call `SmsBackupService.onCreate()` /
  `onDestroy()`, so the on-device sync log (`sms_backup_plus.log`) is written
  again and regular backups re-schedule after each run.
- Stop Otto `Object already registered` when leaving preference screens:
  `MainSettings` unregisters in `onStop` (not `onDestroy`).
- Flush sync-log writes so entries survive if the process is killed mid-backup.
- Drop WorkManager/JobScheduler network constraints for backup + ContentUriTrigger
  jobs (Samsung often leaves CONNECTIVITY unsatisfied in the background / batches
  network jobs). Enforce wifi/connectivity in-process in `SmsBackupService` instead.
- Incoming auto-backup no longer cancels itself when another SMS/MMS arrives
  mid-run (`ExistingWorkPolicy.KEEP` for INCOMING). Also post WorkManager
  `onStopped` cancel events on the main thread (Otto bus).

### Notes

- Physical-device RCS / Doze / OEM battery verification still required before
  calling auto-backup reliable for daily use.

## [0.1.4] - 2026-07-15

`versionCode` 1806.

### Fixed

- Calendar picker under Call log settings stays disabled when no calendars are
  loaded after enabling sync; request read+write calendar permission, refresh the
  list after grant, and show a clear “no calendars found” summary.
- Prompt for `READ_SMS` / `RECEIVE_SMS` / `RECEIVE_MMS` when automatic backup is
  enabled so incoming-message triggers can schedule backups (read-only SMS grant
  is not enough). Show an in-app explanation before the system dialog, avoid a
  bogus green “Permission problem” when a duplicate permission request is
  cancelled by Android, and after Deny (when Android will not re-prompt) offer
  Open settings instead of a silent no-op.

## [0.1.3] - 2026-07-14

`versionCode` 1805.

### Fixed

- IMAP TLS SNI on Android 12+ / high `targetSdk`: stop using K9’s blocked
  Conscrypt `SSLSocket#setHostname` reflection. Apply SNI via public
  `SSLParameters.setServerNames` (`SniAwareTrustedSocketFactory`).
- IMAP connect on dual-stack hosts (e.g. Gmail): try IPv4 before IPv6 so broken
  IPv6 paths do not burn K-9’s per-address timeouts (~5s each) before a working
  IPv4 connect (`Ipv4PreferringImapStore`).
- Edge-to-edge on `targetSdk` 35+: pad main UI for system bars so the toolbar
  and Backup/Restore controls are not under the status / navigation bars.

### Removed

- Google Play in-app Donate preference, BillingClient dependency, and donation
  activity (broken on this sideload fork; may return later as a fork funding link).

## [0.1.2] - 2026-07-14

`versionCode` 1804.

### Changed

- First-launch / upgrade no longer opens the full About page. Shows a short
  Welcome or What's new dialog instead; menu → About keeps credits and docs.
- About HTML updated for this fork (warnings, links, henrichg credit, release notes).

## [0.1.1] - 2026-07-14

`versionCode` 1803.

### Fixed

- Crash on startup on Android 12+ (API 31+): archived Firebase JobDispatcher
  `GooglePlayDriver` creates `PendingIntent`s without mutability flags. Force
  the AlarmManager scheduler before constructing `BackupJobs` on API 31+.

## [0.1.0] - 2026-07-14

`versionCode` 1802.

Unofficial maintained fork. Not affiliated with jberkel or henrichg. **Not ready
for daily use** — automatic backup still relies on archived Firebase
JobDispatcher until WorkManager.

**Based on:** [jberkel/sms-backup-plus](https://github.com/jberkel/sms-backup-plus)
`master` @ `ef97bfa9` (includes RCS / group MMS threading work past the last
Play release `1.5.11`; tree was labeled `1.6.0-BETA2`). Ports functional Android
7+ backup trigger/receiver fixes from
[henrichg/sms-backup-plus](https://github.com/henrichg/sms-backup-plus).

### Added

- Experimental fork identity, lineage docs, and WorkManager roadmap
  (`README.md`, `ROADMAP.md`, `AGENTS.md`)
- Temporary debug-build bridge: Firebase JobDispatcher via JitPack
  (`googlearchive/firebase-jobdispatcher-android`) until WorkManager migration

### Changed

- Port henrichg Android 7+ backup trigger/receiver fixes:
  - `com.zegoggles.smssync.BACKUP` broadcast registration
  - Manifest `android:exported` on receivers/components as required
  - Register `SmsBroadcastReceiver` / MMS filters from `App.onCreate()`
  - Incoming-scheduler related `App` / `MainActivity` wiring
- `minSdk` 24 (Android 7+)
- `compileSdk` 36 and `targetSdk` 35
- Android Gradle Plugin 8.9.1 and Gradle 8.11.1 (JDK 17)
- Android 12–15 build hardening for the new target:
  - Activity/component `android:exported` declarations
  - Foreground service `dataSync` type + `FOREGROUND_SERVICE_DATA_SYNC`
  - `POST_NOTIFICATIONS` and `SCHEDULE_EXACT_ALARM` permissions
  - `PendingIntent` `FLAG_IMMUTABLE`; `Context.RECEIVER_EXPORTED` on API 33+

### Notes

Historical entry for the fork’s initial cut. Later 0.2.0 WorkManager work
supersedes the JobDispatcher bridge. Remaining: physical RCS/OEM verify
(Phase 2) and fuller Android 14/15 device testing (Phase 3).


## Older history

Release notes for the upstream SMS Backup+ lineage (through `1.5.11` and
unreleased `1.6.0` notes in-tree) are preserved in [`CHANGES`](CHANGES).
That file is an archive and is no longer updated.
