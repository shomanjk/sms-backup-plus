# Roadmap

This unofficial maintained fork focuses first on making automatic backup dependable on current Android versions. The phases are ordered by dependency and risk.

## Phase 1: Port scheduler and receiver fixes

- Port and verify henrichg's Android 7+ backup trigger and receiver fixes on top of the jberkel `master` lineage.
- Preserve the upstream RCS and group-message fixes.
- Add focused regression coverage for manual, incoming, periodic, and reboot-triggered backup paths.

## Phase 2: Migrate to WorkManager

**Implemented on branch `phase-2-workmanager`** (logic ported from Mibou’s WorkManager work, without package rename). JobDispatcher / `SmsJobService` / `AlarmManagerDriver` are gone; `SmsBackupWorker` + rewritten `BackupJobs` schedule unique one-time work, ContentUriTrigger incoming (with SMS/MMS broadcast as secondary), network constraints, and reschedule after REGULAR completion.

Completion criteria:

- [x] No Firebase JobDispatcher dependency, manifest service, or compatibility driver remains.
- [x] Unit suite green (`BackupJobsTest`, `SmsBackupWorkerTest`, full `./gradlew test`).
- [x] Emulator smoke: install/launch, WorkManager SystemJobService + ContentUri jobs present.
- [x] Physical-device confirmation: RCS/non-`SMS_RECEIVED` incoming, reboot, Doze / OEM battery limits.
  Maintainer Samsung SM-S936U (Android 16): incoming + regular WorkManager backups running reliably over weeks (2026-07 through 2026-08). Other OEMs still vary, and Android 17 restricts RCS access (Phase 3).

Phase 2 code + maintainer device checks are done. Broader OEM/Doze claims wait on Phase 3.

## Phase 3: Harden for Android 14 and 15

`compileSdk` is **36** and `targetSdk` is **35**. Remaining work is runtime behavior and OEM testing, not raising those numbers again (except a later bump to **target 36** if/when Play or device testing warrants it).

- [x] `POST_NOTIFICATIONS` runtime request (optional; non-blocking if denied).
- [x] FGS `dataSync` + typed FGS permission (already present).
- [x] Calendar `CALENDAR_DISPLAY_NAME` for Android 15+ list population.
- [x] Warn when Android 17 hides restricted messages (most RCS chats, some SMS) from backups.
- [x] Android 17 device confirmation: warning UI, and automatic RCS backup once `READ_RESTRICTED_MESSAGES` is allowed.
  Checked on the maintainer's Samsung SM-S936U (2026-12-30). Other Android 17 devices are untested.
- Audit remaining exact-alarm UX (permission currently unused after WorkManager).
- Validate restricted-settings / battery optimization on clean installs and upgrades.
- Test battery optimization, Doze, reboot, connectivity changes, and long-running backups on Android 14 and 15.
- Document known OEM limitations and any user action needed for reliable scheduling.

## Release readiness

After Phase 2 device verification and Phase 3 hardening, run upgrade and fresh-install tests, verify that IMAP backup state does not cause duplicate uploads, and publish labeled artifacts.
