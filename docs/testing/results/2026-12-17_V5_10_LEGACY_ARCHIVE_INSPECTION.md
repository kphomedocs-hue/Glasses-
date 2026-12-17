# V5.10 legacy JPG archive inspection

17 December 2026 · Offline K Site Capture preview

The preview previously used legacy TXN1 journals to reserve daily numbers and check duplicate identities. It left those journals out of the inspection results. A folder containing only legacy records could therefore show zero files and a safe status, including when it contained an interrupted import.

The preview now counts committed legacy JPGs only after checking their receipt, byte length, SHA-256 and JPEG markers. It shows untouched reservations as prepared, fetch-marked entries as uncertain, and verified but uncommitted entries as needing review. Missing, corrupt, orphaned and unfinished legacy receipts require review. The scan leaves legacy files and records in place. The mixed store continues to recover its own verified transactions and allocate one daily sequence across both formats.

The new facade test uses the existing JPG-only writer to produce complete, prepared, fetch-marked and verified fixtures. The first assertion failed before the fix. After the fix, the test also covers mixed-format coexistence, same-length corruption with valid markers, an unfinished receipt write, and missing and orphaned receipts.

- `bash tools/check_offline_code.sh` passed 19 JVM suites, 96 synthetic scenario IDs, and 24 Python tests. The facade passed 26 assertions.
- `bash tools/check_archive_compatibility.sh` passed 24 historical MM2 cases, cross-zone recovery, MM3 coexistence and the tested downgrade rejection.
- Verification used generated local bytes and host Java. Android build and runtime verification for this change are pending. Marker and digest checks establish local consistency with stored metadata. Codec fidelity and glasses firmware behavior still require separate evidence.

**G6A OPEN · G6B BLOCKED · C3 NO-GO**
