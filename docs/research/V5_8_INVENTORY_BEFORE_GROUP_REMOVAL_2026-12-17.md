# V5.8 — When did the image count fall?

17 December 2026 · AIMB-G1 hardware `AM01SPG1_V1.4` · Installed main and Wi-Fi firmware revisions unknown

**Decision — keep live transfer disabled.** The phone had already recorded the lower image count before it requested Wi-Fi Direct group removal in the successful transfer session. This rules out that particular cleanup request as the first cause of the earlier count observation. The report identifies the missing JPG only after reconnect. It cannot establish when the glasses hid, moved or erased the underlying file.

## What the earlier experiment actually separated

The [v0.6.7 physical report](../../releases/v0.6.7/builds/run-36898159938-attempt-1/reports/2026-10-01_G6A_V0_6_7_POST_GET_REMOTE_CONSUMPTION_PHYSICAL_PROOF.md) contains a useful comparison within the same run. The newly captured JPG survived a completed exit, cleanup and reconnect before its download. The same JPG was missing on the subsequent reconnect after one 599,645-byte transfer. All 11 baseline JPG identities remained. This comparison reduces differences between devices and sessions compared with relying only on the separate [v0.6.5 control](../../releases/v0.6.5/builds/run-36893102299-attempt-1/reports/2026-10-01_G6A_SINGLE_CAPTURE_RETENTION_PHYSICAL_PASS.md). Transfer order, time and prior session state still differ.

The [frozen client source](../../source/v0.6.7/app/src/main/java/com/parkarsite/g6aobserver67/MainActivity.java) has SHA-256 `71fd1926e853a09da49c22a11b1ecabbc914f1ef6d49a988ae90f01b783bbab5`. The build ID in the promoted report resolves its stale version header. These are the relevant points on the successful path.

| Order | Code in MainActivity.java | What the phone knows |
|---|---|---|
| 1 | Lines 711–715, 765–802 | The app hashes catalog entry strings. The fresh pre-transfer snapshot still contains 12 JPGs and the newly selected path. A path hash cannot establish byte identity. |
| 2 | Lines 852–918 and 1021–1042 | The app finishes reading and closing the stream, validates bytes and posts an action that sends EXIT. Explicit HTTP disconnect runs on another thread and can race that action. |
| 3 | Lines 328–353, 413–440 and 507–524 | The callback records write success. The notification handler requires that flag and the EXIT phase. After validating the one-transfer branch, it records the image count of 11. The app observes an aggregate count here. |
| 4 | Lines 537–540 and 1061–1078 | The same handler then calls local cleanup. Cleanup switches phase and calls the only group removal site. Failure and timeout paths cannot supply the successful observation once the phase has changed to cleanup. |
| 5 | Lines 1090–1118, 1155–1177 and 775–829 | After group absence is checked, the summary prints the stored count again. The next session confirms 11 JPGs and the absence of the selected entry. This is the identity-level observation. |

## Updated causal ranking

| Evidence strength | Candidate explanation | Assessment |
|---|---|---|
| Direct observation | Session including download and EXIT followed by catalog loss | Strong for the tested JPG and lifecycle. The earlier no-download session retained this same path. |
| Plausible, unresolved | Body completion, stream closure, an early HTTP disconnect, an EXIT action conditioned on a successful transfer, or firmware work before the count event | Each fits the observations. No intervening source-state measurement separates them. The client has no server close timestamp. |
| Weakened | EXIT alone always removes the newest JPG | The same path survived the earlier exit. The separate v0.6.5 control is consistent with retention without download. |
| Incompatible with client ordering as the sole trigger of the observed count | The phone's later group removal request or its subsequent reconnect first causes 12 to become 11 | The app already held 11. An earlier device-initiated link change is still possible. Later cleanup may affect persistence or visibility. |
| Unobserved | Physical deletion, retained bytes hidden by a catalog flag, or relocation | Entry names and counts cannot distinguish these. The timing of the count and the timing of a directory change may differ. |

The callback does not carry a transfer identifier or a trusted firmware timestamp. The count can be delayed, queued, or provisional. A write callback cannot establish when the glasses committed state. Even if a stale count had been accepted, the fresh reconnect independently establishes catalog absence. These limits qualify the [V5.2 matrix](V5_2_GET_EXIT_CAUSAL_EVIDENCE_MATRIX_2026-10-31.md) and [V5.7 ordering audit](V5_7_MEDIA_CLOSE_EXIT_ORDERING_AUDIT_2026-10-31.md).

## Review of transfer alternatives

Public documents reviewed on 17 December 2026, alongside the [hardware record](V5_5_EXACT_DEVICE_EVIDENCE_RECORD_2026-10-31.md) and [manual provenance correction](V5_6_EXACT_HARDWARE_PUBLIC_SOURCE_EXCLUSION_2026-10-31.md).

| Route or claim | Best available evidence | Implementation decision |
|---|---|---|
| Cyan Glasses app import | The [developer's listing for the verified package](https://play.google.com/store/apps/details?id=com.aitowe.aitoglasses) documents photo synchronization and names A03. The [AIMB-G1 manual copy](https://manuals.plus/m/62705ea125d314ab056115558075f5740abde4741bae199d83e660b6f163b93f) describes saving photos and recordings on the phone. | Neither defines source visibility or retry behavior for this firmware. No automatic import. |
| CyanBridge Wi-Fi sync | The [December AIMB-G1 guide](https://cyanbridgelabs.com/smart-glasses/models/aimb-g1) associates the advertised model with multiple prefixes including AM01SPG1. It describes retention up to sync. | Useful family match. It offers no after-sync guarantee, exact firmware identification or manufacturer endorsement. |
| HeyCyan claims about saved content | A [generic FAQ](https://heycyan.net/docs/smart-device-faq/sync-data-loss) does not identify which copy survives. [HeyCyan on Play](https://play.google.com/store/apps/details?id=com.glasssutdio.wear) is a different Android package. The [privacy policy](https://www.qlifesnap.com/heycyan.html) distinguishes account deletion and local copies. | These statements cannot establish that this unit keeps each original after transfer. |
| USB storage, desktop export, alternate endpoint or a keep-original setting | The reviewed documents do not tie a supported preserving option to the recorded hardware and firmware. Charging instructions do not establish storage access. | No implementation. The absence of a published match does not establish that none exists. |

Nothing reviewed establishes an original-preserving method for photos, video or audio. No new device access, commands, media requests, installations or vendor contact occurred. Do not infer that skipping EXIT, interrupting a read or changing transports would be safe.

**Next useful evidence** would be an existing version record for the unit plus a matching manufacturer specification, or an already-recorded device-side trace separating transfer completion, visibility changes and cleanup. It must cover original availability and interrupted transfers. A document alone cannot pass a physical gate. **C3 NO-GO · G6A OPEN · G6B BLOCKED.**
