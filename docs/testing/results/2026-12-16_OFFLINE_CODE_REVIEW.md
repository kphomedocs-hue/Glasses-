# AIMB-G1 / K G1 offline code review

16 December 2026 · Base `58147d22dbb5175161171b5562aa0c41bda50a94` · **G6A OPEN · G6B BLOCKED · C3 NO-GO**

The goal is to copy media safely while keeping originals on the glasses. This review covers local correctness, recovery and test integrity. Nothing here establishes whether the device removes, hides or retains an original after a request or session exit. See the [causality matrix](../../research/V5_2_GET_EXIT_CAUSAL_EVIDENCE_MATRIX_2026-10-31.md) and [V5.7 ordering audit](../../research/V5_7_MEDIA_CLOSE_EXIT_ORDERING_AUDIT_2026-10-31.md).

Follow-up on 17 December covered [three further archive failures and Android verification](2026-12-17_ARCHIVE_COMPATIBILITY_AND_ANDROID.md). See [V5.8](../../research/V5_8_INVENTORY_BEFORE_GROUP_REMOVAL_2026-12-17.md) for the updated causal ranking.

## Findings in repair order

| # | Risk and evidence | Correction and check |
|---|---|---|
| 1 | **High.** A conflicting receipt or existing destination could still lead to a source callback. An orphaned partial could appear as an empty archive. | Both recovery stores check artifacts before access, reject orphaned or unfinished writes, validate the original ticket, and preserve evidence. Synthetic collision tests count source calls and require zero. |
| 2 | **High.** Reopening after travel could invalidate a committed local date. An exhausted daily counter could wrap or reuse a number. | Mixed-media journal MM3 stores the original offset. MM2 remains readable when the recorded date is possible. Both numbering policies reject overflow. Migration checks reject impossible dates, nonpositive ordinals and inconsistent state. Tests include a midnight boundary, old records and malformed TXN1 reservations. |
| 3 | **High.** Two different peer observations could supply a baseline and a new catalog. An observation could expire before the fixture read. | The coordinator binds both snapshots to one opaque peer and rechecks evidence after callbacks and immediately before the fixture source. Host tests change the peer and expire the observation. Shipping construction still denies reads. An opaque peer identifier does not authenticate hardware. |
| 4 | **High.** The older Java ledger trusted missing or resized files. Cleanup discarded partial bytes and could enable another read. | The legacy core checks file type, location, size and identity. A persistent claim precedes the writer. Failed attempts retain local data. Restart, next-day, missing target and orphan sidecar tests pass. |
| 5 | **High.** Python recovery could promote a held file, report an unknown state as committed, accept two copies or crash on an array marker. | Validate state and paths before promotion. Bound marker size and check its shape. Use same-directory hard links to publish without replacing a target. Ambiguous cases stay on hold. All four failures were reproduced before fixing them. |
| 6 | **Medium.** Simulator paths could be silently normalized. Revoked peer or IP evidence and old selections could remain usable. | Share strict media path checks, invalidate stale evidence, keep the original selection pinned and reject missing fingerprints. Reject trailing-dot private IPv4 strings. Negative cases and all simulator scenario IDs pass. |
| 7 | **High.** Diagnostic filtering missed quoted fields, addresses and media names. Longer tokens containing a known UUID could count as evidence. | Java and Python redact additional private data and conservatively mask whole lines. Tests check mixed-case names, spaced paths, SSIDs, address formats and complete UUIDs. Human review is still needed before sharing any real report. |
| 8 | **Medium.** The preview performed archive recovery and hashing on the UI thread. | A single worker serializes inspections. A generation check prevents updates from a paused screen. A temporary host harness delayed an old callback through pause and resume and verified only the current result rendered. |
| 9 | **High.** Standalone inverted shell checks could fall through after a forbidden match or scan failure. Historical publishers could replace evidence. | The workflow change requires a clean no-match status for 16 guards and corrects the API35 step label. All 27 older publishers refused a simulated frozen destination before invoking Git. Existing release contents are unchanged. |

## Verification and limits

Run `bash tools/check_offline_code.sh` from the repository root with Bash, a JDK and Python 3. Run `bash tools/repo_hygiene.sh` for repository hygiene and the pinned v0.1 release hashes.

- Passed 19 Java host suites, including 96 distinct offline simulator IDs and abrupt-process recovery cases. Passed 22 Python recovery and 2 report tests. The safe and sensitive report fixtures returned 0 and 2 respectively.
- Used JDK 21 with source and target 17 on this host. The compiler image lacked the Java 17 API signature archive. The Android source check used temporary API stubs, which cannot validate Android packaging, runtime behavior or responsiveness.
- Reviewed the tracked source and configuration inventory, parsed all 151 Java units, compared repeated historical methods, and inspected active storage, coordinator, simulator, diagnostics, UI and automation paths. Parsed XML, YAML and Python and syntax-checked Bash scripts and workflow shell blocks. The 16 changed shell guards passed 48 simulated exit-status cases. This was a targeted semantic review, with automated coverage of historical copies. Compiled artifacts and each frozen revision did not receive separate line-by-line audits.
- No changes under `source/v*`, `archive/` or `releases/`. No HTTP suites, physical tests, new BLE commands, APK installation or remote media access. No vendor contact. Automated push CI is intentionally skipped for this review.
- Older stores cannot detect every same-length alteration. Loss of **all** local identity evidence cannot prove a file is new. Claims and unresolved bytes require review and can consume storage. The Python reference lab requires hard-link support. Older MM2 readers cannot read MM3. Preserve the archive before any future version change.

Keep live transfer disabled. Local recovery tests cannot resolve GET versus EXIT causality or authorize a hardware gate.
