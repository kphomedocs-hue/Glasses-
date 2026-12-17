# AIMB-G1 Gate Roadmap

## Current gate decision · 17 December 2026

**G6A OPEN · G6B BLOCKED · C3 NO-GO · C1 HOLD · C2 BLOCKED · C4 BLOCKED**

Keep originals on the glasses and all live transfer paths disabled. Earlier test plans below are historical. No device testing, media GET, new BLE commands, APK installation or outreach is authorized.

The [V5.8 evidence review](../research/V5_8_INVENTORY_BEFORE_GROUP_REMOVAL_2026-12-17.md) places the count drop before the phone requested group removal. Only the subsequent catalog identified the missing JPG. Preservation remains unproven. Exact installed firmware revisions and manufacturer retention semantics are still missing. [Archive compatibility and Android checks](results/2026-12-17_ARCHIVE_COMPATIBILITY_AND_ANDROID.md) improve offline recovery and provide compile and lint evidence only for the new Android builds. They do not close a hardware gate.

[V5.9 firmware evidence](../research/V5_9_FIRMWARE_EVIDENCE_AND_AUTOSAVE_2026-12-17.md) and the [field audit](results/2026-12-17_V5_9_CYAN_VERSION_FIELD_AUDIT.md) show that the About screen may shorten cached firmware values. The installed pair is still unknown. Cyan Autosave controls the phone gallery copy. The manual describes a low-battery pause without guaranteeing source retention or safe replay.

See the [current checkpoint](../../LATEST_CHECKPOINT.md) for the next evidence needed.

## G0 — software/recovery readiness

Status: **PASS**.

Required evidence:
- frozen Discovery source hash verified,
- read-only safety audit passes,
- clean Android compile/lint,
- APK signature verifies,
- legacy v0.4 pure-Java regression tests pass,
- project rebuilds from a clean repository checkout.

Evidence:
- Cold Recovery Gate run `35387241734`: PASS.
- Hardened Cold Recovery run `35387536088`: PASS.
- Core Module Regression run `35387408775`: PASS.
- Expanded Core Module Regression run `35387812463`: PASS.
- frozen reference branch: `frozen/discovery-v0.1-readonly`.

## G1 — physical GATT confirmation

Status: **PASS — 2026-09-19**.

Confirmed:
- physical AIMB-G1 LE GATT connection,
- complete service/characteristic/property enumeration,
- Cyan service `de5bf728-...`,
- Cyan notify `de5bf729-...`,
- Cyan write `de5bf72a-...`,
- standard Device Information hardware revision `AM01SPG1_V1.4`.

Evidence:
`docs/testing/results/2026-09-19_G1_PHYSICAL_DISCOVERY_PASS.md`

## G2 — response-channel confirmation

Status: **PASS — 2026-09-19**.

Confirmed:
- standard CCCD notification subscription succeeds on `de5bf729-...`,
- no proprietary write is required merely to receive spontaneous traffic,
- three valid spontaneous `0x73` frames were received,
- frames validate against the known little-endian length + CRC-16/MODBUS envelope.

Evidence:
`docs/testing/results/2026-09-19_G2_NOTIFICATION_ONLY_PASS.md`

## G2B — response-semantic correlation

Status: **PASS — exact Cyan static trace**.

Purpose:
- decode the meaning of observed `0x73` traffic,
- decide whether initialization/time behavior is required before control,
- avoid guessing and avoid active protocol writes.

Method:
1. targeted Cyan parser tracing;
2. passive event correlation using timestamped physical actions and notification frames;
3. repeated observations before assigning a semantic label.

Allowed:
- connect to exactly one bonded AIMB-G1-family device,
- discover the confirmed service,
- subscribe to the confirmed notify characteristic,
- standard CCCD enable-notification write,
- timestamp incoming frames,
- user-generated event markers,
- CRC/length validation,
- sanitized reporting.

Prohibited:
- proprietary characteristic write,
- `de5bf72a-...` control write,
- initialization/time command,
- media-mode command,
- Wi-Fi/P2P/AP,
- HTTP/media transfer,
- pairing/unpairing/reset,
- OTA/firmware operation,
- generic raw BLE command console.

Plan:
`docs/testing/G2B_PASSIVE_CORRELATION_PLAN.md`

Exit criterion: **met by exact Cyan trace**.

Evidence:
`docs/research/CYAN_EXACT_G2B_TRACE_2026-09-19.md`

Resolved:
- observed `0x01` event = media inventory/count/config report,
- observed `0x05` event = battery/charging-family report,
- Cyan's first queued post-discovery proprietary command = `0x40` syncTime,
- time-sync callback is not used as a handshake gate.

Passive event correlation remains available as a fallback for future unknown event types.

## G2C — one-command initialization parity

Status: **PASS — 2026-09-19**.

Candidate: K G1 Init Probe v0.2.1. GitHub Actions run `35416416013`: PASS.

Action:
- connect and subscribe to the confirmed response path,
- construct Cyan-equivalent dynamic `0x40` time-sync payload,
- send exactly one `0x40` frame,
- record any `0x40` response and spontaneous `0x73` reports,
- disconnect.

Prohibited:
- `0x41` glassesControl,
- P2P/AP media payload,
- Wi-Fi/P2P/AP activation,
- HTTP/media transfer,
- reset/restart/OTA/firmware action,
- generic write console.

Exit criterion:
- one benign Cyan-parity proprietary write succeeds or fails in a documented way and response behavior is understood.

## G3 — one allow-listed media-inventory query

Status: **PASS — 2026-09-19**.

Candidate: K G1 Media Count Probe v0.3. GitHub Actions run `35420261264`: PASS.

Use the exact Cyan `glassesControl` media-count request:

```text
outer command: 0x41
payload: 02 04
```

Purpose:
- validate the `0x41` request/response path,
- read media inventory/count information,
- avoid intentionally entering P2P/AP media mode.

Allowed:
- existing confirmed LE connection and notify subscription,
- exactly one `0x41` write with payload `02 04`,
- capture and decode the matching response,
- passive `0x73` observation,
- disconnect.

Prohibited:
- `02 01 04 01` P2P media-mode command,
- `02 01 04 02` AP media-mode command,
- Wi-Fi/P2P/AP activation,
- HTTP/media transfer,
- delete/modify/reset/restart/OTA,
- arbitrary command input or retry loop.

Exit criterion:
- the single media-count query response is physically captured and parsed.

## G3B — bounded P2P transfer-mode lifecycle

Status: **PASS — 2026-09-19**.

Candidate: K G1 P2P Lifecycle Probe v0.3.1. GitHub Actions run `35421429624`: PASS.

Exact Cyan physical prerequisites now support the P2P route:
- configFileType = 1,
- onlySupportApImport = false.

Approved lifecycle:
1. connect + subscribe,
2. send `0x41` payload `02 01 04 01` exactly once,
3. observe BLE responses,
4. send `0x41` payload `02 01 09` exactly once as the exact Cyan exit-transfer command,
5. observe BLE responses,
6. disconnect.

G3B deliberately does **not** use Android Wi-Fi/P2P APIs or HTTP.

Exit criterion:
- enter-transfer and exit-transfer behavior are both physically captured and frame-validated.

## G4A — phone-side P2P discovery/association

Status: **PASS — 2026-09-19**.

Purpose:
- validate Android Wi-Fi Direct discovery/association against the physically confirmed glasses P2P mode,
- establish the local network path without issuing an HTTP request.

Allowed:
- enter P2P transfer mode with the confirmed `02 01 04 01` payload,
- parse transfer credentials in memory without logging or persisting them,
- use Android `WifiP2pManager` to discover/connect to the corresponding peer,
- inspect connection/group information and local/group-owner addresses,
- exit transfer mode with `02 01 09`,
- disconnect/remove temporary phone-side P2P state.

Prohibited:
- Internet access,
- HTTP/socket requests,
- `media.config` access,
- file/media listing,
- downloads,
- file modification/deletion,
- AP-mode command,
- arbitrary BLE/network command input.

Exit criterion:
- glasses P2P network is discovered/associated from the phone and local connection metadata is captured without accessing media.

## G4A2 — passive P2P-IP notification capture

Status: **PASS — 2026-09-19**.

Purpose:
- resolve the glasses-side P2P client IP without adding any new proprietary command.

Method:
- repeat the physically proven G4A association path,
- expose only sanitized `0x73` event identifiers,
- if event `0x08` appears, parse IPv4 bytes `[7..10]` in memory,
- do not log credentials, peer addresses, or unrelated raw payloads,
- exit transfer mode and clean up exactly as G4A.

Allowed proprietary writes:
1. P2P enter `0x41 / 02 01 04 01`, once;
2. transfer exit `0x41 / 02 01 09`, once.

No additional query is allowed in G4A2.

Physical result:
- valid `0x73 / 0x08` observed during the proven P2P association lifecycle,
- phone group owner: `192.168.49.1`,
- glasses client IP: `192.168.49.176`,
- observed event IDs: `0x0B`, `0x08`, `0x01`,
- HTTP/socket/media operations: 0,
- `0x41 / 02 03` query: not used,
- transfer exit: successful,
- cleanup anomaly `removeGroup` reason 2 remained non-blocking.

Evidence:
`docs/testing/results/2026-09-19_G4A2_P2P_IP_NOTIFY_PASS.md`

Verified candidate: K G1 P2P IP Notify Probe v0.4.1. APK SHA-256 `3c9104c34fbf06fb06631a09c67cac9eab3e2a626078abcc14401cf09a2cddf3`; build run `35429585616` PASS.

## G4B — read-only local media listing

Status: **READ PATH CONFIRMED; INITIAL DIAGNOSTIC PARSER WAS WRONG**.

v0.4.2 successfully reached the exact local endpoint and read the bounded body, but our diagnostic incorrectly assumed JSON and threw `JSONException`.

Evidence:
`docs/testing/results/2026-09-19_G4B_CATALOG_PARSE_FAIL.md`

## G4B2 — response-shape characterization

Status: **PASS — 2026-09-19**.

Physical v0.4.4 established:
- one GET to `/files/media.config`,
- HTTP 200,
- `text/plain`,
- 67 bytes,
- strict UTF-8 valid,
- no BOM,
- diagnostic line count 4,
- no JSON structure,
- zero media-file GETs,
- successful transfer exit.

A deeper exact Cyan bytecode trace corrected the branch semantics:
- `configFileType == 2` → `vf_list.txt`, Kotlin `readText()`, Moshi `PtPFileModel` JSON;
- `configFileType != 2` → `media.config`, Kotlin `readLines()`;
- physical `configFileType=1`, therefore the line-oriented branch applies;
- each line is used to construct `http://<glassDeviceWifiIP>/files/<line>` and is paired with that URL in `PictureDownloadBean`.

Evidence:
- `docs/testing/results/2026-09-19_G4B2_RESPONSE_SHAPE_PASS.md`
- `docs/research/CYAN_EXACT_G4B_TRACE_2026-09-19.md`

## G4B3 — exact line-list parser parity

Status: **PASS — 2026-09-19**.

Physical v0.4.5:
- one GET to `/files/media.config`;
- 67-byte UTF-8 `text/plain`;
- exact line-list entries: 3;
- 3 non-empty, 3 relative-safe;
- 0 blank, scheme/absolute-URL, leading-slash, traversal or control-character entries;
- extensions: `.jpg=2, .opus=1`;
- zero media-file GETs;
- transfer exit success.

Evidence:
`docs/testing/results/2026-09-19_G4B3_CATALOG_LINE_PASS.md`

Note: G4B2's reported line count 4 included the terminal newline; G4B3's `readLine()` parity establishes the real entry count as 3.

## G5 — one disposable media download

Status: **v0.5.0 SAFE NO-DELTA STOP; v0.5.2 SAFE NO-DELTA STOP; BLE-ONLY CAPTURE-VISIBILITY v0.5.4 VERIFIED BUILD READY**.

Exact static evidence:
`docs/research/CYAN_EXACT_G5_TRACE_2026-09-19.md`

Cyan's physical branch:
- each line becomes `http://<glassDeviceWifiIP>/files/<line>`;
- `downloadGlassFile()` passes that URL into `AndroidNetworking.download(url, albumDir, filename)`;
- medium priority + progress listener + download listener;
- queue completion reaches the known transfer-exit flow.

Safety decision: catalog order is not proven chronological, so G5 must not select first/last/current JPG by position.

Approved G5 diagnostic design:
1. Phase A baseline:
   - P2P enter / exact peer / passive IP;
   - one GET of `/files/media.config`;
   - hold validated line values in memory only;
   - exit transfer and clean P2P group.
2. User physically captures exactly one disposable JPG test photo.
3. Phase B:
   - re-enter P2P / exact peer / passive IP;
   - one second GET of `/files/media.config`;
   - compute set difference;
   - require exactly one new safe relative `.jpg`;
   - construct only `http://<passive-IP>/files/<new-entry>`;
   - perform exactly one media GET;
   - no redirect, no retry, no Range/resume;
   - stream to one app-private temporary file with a hard size cap;
   - validate HTTP 200, non-empty, Content-Length when supplied, and JPEG signature;
   - never log the remote catalog line or filename/path;
   - exit transfer and stop.

Abort before media GET if delta count is not exactly one, the entry is unsafe, or extension is not JPG.

Verified candidate: **K G1 Disposable Photo Probe v0.5.0**.
- APK SHA-256: `7966cb3f5ecb1be89f876a6686d34b74dbf693c9231603cd8a92dc2b8d361712`
- hardened build commit: `b9152f13ed7bacbd2d895a161da3dafbb9461406`
- build run: `35435019643` — PASS
- archive commit: `3749b2398c300f8b8677496157fd5d45ad51bd9b`
- hardened source Repository Hygiene: `35435019654` — PASS
- safety audit / compile / lint / signature: PASS

The hardened v0.5.0 physical run stopped safely before media transfer because Phase B returned the unchanged 3-entry / 67-byte catalog after one user-captured JPG.

Post-result static parity recheck:
- Cyan calls `readAlbumCounts()` / `0x41 02 04` before import from `loadDataData()`;
- Cyan delays catalog retrieval by exactly 1000 ms via `ktxRunOnUiDelay(..., 0x03e8, ...)`.

G5.1 may add only those two already-supported Cyan behaviors. The exact-one-new-safe-JPG selection rule remains mandatory.

G5 does not implement multi-file sync, OPUS/video import, production naming, ledger, deletion, or glasses mutation.


## G6 — automatic sync

- sync new JPG/MP4/OPUS,
- one daily chronological counter,
- persistent ledger,
- retry/recovery,
- integrity checks,
- minimal production UI.

## G7 — hardening

- long videos,
- weak/failed network transitions,
- process kill/reboot recovery,
- day rollover,
- storage-full handling,
- duplicate catalog entries,
- repeated captures with the same timestamp,
- permission revocation/regrant,
- battery/background behavior.

No destructive maintenance commands are part of this roadmap.


### G5.1 verified candidate

K G1 Disposable Photo Probe v0.5.1:
- APK SHA-256 `20cab114c980e10c2e277cb82960b761975aac8dad467c36d7c88023dd7a403f`
- source/build commit `c8e54b68ed817f899aef57030d9e9bf4a442ea2e`
- build run `35436132719` — PASS
- archive commit `353bbd72bbf9d72a81b3ff82f6664a58aa864807`

Only two behavioral deltas from v0.5.0 are authorized:
1. one exact `0x41 / 02 04` media-count/config query before P2P enter in each phase;
2. exact 1000 ms wait after P2P + passive-IP readiness before each `/files/media.config` GET.

The media-download boundary is unchanged. G6 remains blocked until the G5.1 physical report is reviewed.


### G5.2 pre-physical hardening

v0.5.2 adds no new protocol/network behavior. It only:
- requires the `02 04` BLE write callback and valid response before P2P enter;
- resets failed two-phase runs back to BASELINE for a clean retry.

Verified APK SHA-256: `14fa9447ee938d20c35c935f5665bbcd72f0edb61b33f1e266d96aacb18bfe7a`.


### G5 capture-visibility diagnostic

Purpose: isolate when a physical photo becomes visible to the glasses inventory before another download attempt.

Allowed:
- BLE connect + notification subscription;
- one `0x41 / 02 04` baseline query;
- keep BLE connected while transfer mode is OFF;
- user captures exactly one photo;
- observe only sanitized `0x73` event IDs and media-count/config fields for event `0x01`;
- after a bounded observation window, one `02 04` recheck;
- disconnect.

Forbidden:
- P2P enter;
- Wi-Fi Direct;
- HTTP/catalog/media GET;
- AP mode;
- `02 03`;
- file mutation/deletion;
- reset/restart/OTA.


### G5 capture-visibility verified candidate — v0.5.3

- APK SHA-256: `36c508e98cfb2ba26d54ad54b0b7716fcbdbede0ed6a724ed0a4964a9bbacdc1`
- build commit: `245c9d944e1b2eed10494ad2e8d5fe4d7810c5f9`
- build run: `35438040193` — PASS
- archive commit: `45892085a8024aec032131c7c093e1c7e2b75b0d`

Only `02 04` is implemented, with a maximum of two proprietary writes total. No P2P/Wi-Fi/HTTP/media path exists.


### G5 capture-visibility v0.5.4

v0.5.4 supersedes v0.5.3 before physical use.

Diagnostic-quality correction:
- arm the 60-second window before the physical photo;
- reset separate armed-window event counters at arm time;
- count passive `0x73` and `0x73/0x01` events inside that window separately;
- final `02 04` remains the authoritative inventory recheck.

Verified:
- APK SHA-256 `5f508ba014db4f8cfd803e2573419b95672d95d58fc6f4f7319c729c8013426a`
- build run `35440385274` — PASS
- build commit `86b2ac3d642947f1d02b5b1e91e0488a8ec9c687`
- archive commit `4881adff06b31e134ace69b515cabca9a1ce8468`

No network/protocol scope was added.


### G5 capture-visibility v0.5.5

v0.5.5 supersedes v0.5.4 before physical use.

Reason:
- v0.5.4 retained a stale exported-report version literal (`App version: 0.5.3`).
- v0.5.5 corrects report provenance only; diagnostic behavior is unchanged.

Verified:
- APK SHA-256 `d6ee69fe4929719de31410f35a2e5f27c281598eec75163a10142c4367a8f55a`
- build commit `2aec1fc118291506fb4a0da338f82f88f51f103b`
- build run `35450379889` — PASS
- archive commit `da9600289372f8d2385e8f3629f28ade7415f64d`
- source Repository Hygiene `35450379856` — PASS
- safety audit / compile / lint / APK signature: PASS

Physical boundary remains BLE-only with at most two `0x41 / 02 04` writes and no network/media path.

Next action: run v0.5.5 once and review the sanitized capture-visibility report before any further G5 download attempt.


### G5 capture visibility physical result — PASS

Physical v0.5.5:
- baseline images: 5;
- exactly one user capture during the armed 60-second window;
- passive `0x73 / 0x01` observed images=6;
- final `0x41 / 02 04` confirmed images=6;
- final image delta: +1;
- videos/recordings unchanged;
- observed event IDs: `0x01`, `0x05`;
- proprietary writes total: 2;
- P2P/Wi-Fi/HTTP/media operations: 0.

Evidence:
`docs/testing/results/2026-09-19_G5_CAPTURE_VISIBILITY_V0_5_5_PASS.md`

Interpretation:
- the prior no-delta G5.0/G5.2 results were timing/visibility related rather than evidence of a broken capture path;
- the new image becomes visible asynchronously to BLE inventory.

Next G5 design:
- baseline catalog first;
- capture one disposable JPG with transfer mode off;
- wait for +1 inventory visibility;
- only then re-enter P2P and fetch one new catalog;
- require exactly one new safe relative JPG by set difference;
- allow one media GET maximum;
- stop after validation.

G6 remains blocked.


### G5 visibility-gated v0.5.6

Verified candidate.

- APK SHA-256: `cc997c3d196cb59875707aeaadfa2c96c0be1d0cd9e7951d0703155f93566c9c`
- source/build commit: `cee088d1f7eae87ea3ab125c330414a3af33ca14`
- build run: `35461427615` — PASS
- archive commit: `0dcdaa3e11f9bf8fcdeea021fc8ca452253a4323`
- safety audit / compile / lint / APK signature: PASS

The app will not enter Phase-B P2P until the capture is physically confirmed as exactly +1 image inventory. One media GET maximum remains the hard boundary.


### G5 diagnostic-hardened v0.5.7

Verified candidate; supersedes v0.5.6 before physical use.

- APK SHA-256: `63a43f06175f9a591db72570a78a0f977841c836b77fb834648546b52a8092b3`
- source/build commit: `594dbd906c34778c0276d5d4385431f0a94d2d6b`
- build run: `35462487457` — PASS
- archive commit: `20a7dfc0f6baa8447360c0946d61da5dc0e0cf96`

Protocol/network boundary is unchanged from v0.5.6. Added only timing/state diagnostics, temporary-cache cleanup, single-run lock, and foreground integrity protection.


## G5 — PASS

Physical v0.5.7 completed the bounded single-disposable-JPG transfer successfully.

- baseline inventory/catalog established;
- one physical capture observed as passive +1 image;
- active `02 04` independently confirmed +1;
- P2P entered only after visibility confirmation;
- one refreshed catalog contained exactly one new safe JPG;
- one media GET only;
- HTTP 200;
- Content-Length matched;
- JPEG SOI/EOI passed;
- temporary local file cleanup passed;
- no glasses mutation/deletion.

Evidence:
`docs/testing/results/2026-09-20_G5_7_SINGLE_JPG_DOWNLOAD_PASS.md`

G6 is now unblocked.


### G6A — persistent single-item import

Design freeze:
`docs/design/G6_AUTOMATIC_SYNC_ARCHITECTURE.md`

Purpose: validate the production ledger/archive path with exactly one newly discovered safe JPG per run.

Required:
- G5.7 proven transport only;
- persistent opaque dedup ledger;
- deterministic daily shared counter;
- part-file then validated final commit;
- restart-safe duplicate prevention;
- one item maximum;
- no background service;
- no repeated polling;
- no MP4/OPUS yet;
- no glasses mutation.

G6B and later remain blocked until G6A physical PASS.


### G6A v0.6.1 verified candidate

Preferred physical candidate for G6A.

- APK SHA-256: `ed0d36f32cb1c547a67a45f3dd5f7ea918c62d9ba5ea42310b2fc7cdfe34d94a`
- source/build commit: `20833db86c4a627786fc4b6fb611f215036d7309`
- build run: `36461373394` — PASS
- archive commit: `a44d94aee0f05c42b57e0f51fbfd2bcbb0a36e85`

Part 1 proves one persistent JPG import. Part 2 proves restart persistence/dedup by matching the current catalog against the opaque ledger with zero media redownloads.

G6B remains blocked pending physical PASS.


## G6A v0.6.1 physical restart result — IDENTITY MISMATCH

Physical restart verification reached the intended read-only boundary but did not find the committed opaque identity in the current catalog.

Observed:
- ledger committed entries at verification start: 1;
- inventory: images=8, videos=0, recordings=1;
- catalog: 9 safe entries (.jpg=8, .opus=1);
- current JPG entries checked: 8;
- exact opaque ledger matches: 0;
- inventory queries: 1;
- P2P enter writes: 1;
- catalog GET requests: 1;
- media-file GET requests: 0;
- transfer exit: 1;
- no glasses mutation/deletion.

Evidence:
`docs/testing/results/2026-09-29_G6A_V0_6_1_RESTART_DEDUP_MISMATCH.md`

Source inspection confirms Part 1 and restart verification both hash the exact catalog entry using the same SHA-256 implementation. The mismatch therefore requires a bounded identity-stability diagnostic rather than loosening dedup safety.

**G6A remains NOT PASSED. G6B remains blocked.**


## G6A v0.6.2 identity-stability diagnostic — VERIFIED BUILD / PHYSICAL PENDING

v0.6.2 preserves the G5.7/G6A transport boundary and adds privacy-safe diagnostics to distinguish exact identity stability from directory/path, case-only, or larger remote-identity changes.

Diagnostic capsule stores only:
- SHA-256 of exact remote identity;
- SHA-256 of basename only;
- SHA-256 of lowercase identity;
- character length;
- path-component count.

No raw remote filename/path text is stored. Restart verification still permits **zero media-file GETs**.

Verified:
- APK: `releases/v0.6.2/K_G1_G6A_Identity_Diagnostic_v0_6_2.apk`
- APK SHA-256: `da04ca568d6260eb2f168a3ca6222788beb769217dad24cd63114c0e75f4a27e`
- source/build commit: `2107c445c85b71cff82c0e57a8eecc39277a5d33`
- build run: `36466571422` — PASS
- archive commit: `d84028deed2ceb22d101ab0b13b5d2e192926e9d`
- bounded-scope safety audit / Android compile / lint / APK signature / artifact upload: PASS

Physical procedure:
1. fresh v0.6.2 install;
2. Part 1: baseline → arm → exactly one photo → one persistent JPG import;
3. copy Part-1 report;
4. force-stop/reopen without clearing data or uninstalling;
5. take no new photo;
6. run **Verify restart dedup — NO DOWNLOAD**;
7. return the full diagnostic report.

G6B remains blocked until the v0.6.2 physical result is understood and G6A restart dedup passes safely.


## G6A v0.6.2 physical Part 2 — RESTART CATALOG REVERSION / DEDUP MISMATCH

Part 2 was run on the same v0.6.2 installation after the successful Part-1 import.

Observed after force-stop/reopen:
- ledger committed entries at verification start: 1;
- inventory: images=8, videos=0, recordings=1;
- catalog: 9 safe entries (.jpg=8, .opus=1);
- exact opaque ledger matches: 0;
- committed exact-ID token: `4c28b1090be7`;
- basename-derived matches: 0;
- lowercase-exact matches: 0;
- identity-shape matches: 8;
- media-file GET requests: 0;
- catalog GET requests: 1;
- no glasses mutation/deletion command.

Critical cross-session fact:
- Part-1 baseline: 8 JPG / 9 total catalog entries;
- Part-1 post-capture/import: 9 JPG / 10 total entries;
- Part-2 restart: 8 JPG / 9 total entries.

The remote catalog therefore reverted exactly to the pre-capture count. The committed item's exact/basename/lowercase identity is absent. v0.6.2 cannot distinguish whether the new transferred JPG disappeared, or another JPG disappeared while the new identity changed. The `Identity-shape matches: 8` result is non-discriminating and must not be treated as proof of a rename.

Evidence:
`docs/testing/results/2026-09-29_G6A_V0_6_2_PART2_CATALOG_REVERSION.md`

Gate status:
- persistent local import: physically proven;
- restart-safe remote-identity dedup: NOT proven;
- remote post-transfer retention semantics: unresolved;
- **G6A remains open; G6B remains blocked.**

Next diagnostic must persist an opaque hash set of the entire pre-capture baseline catalog plus the new-item opaque identity, then compare the restart catalog against both with zero media GETs. No raw remote filename/path logging and no glasses deletion/mutation.


## G6A v0.6.3 remote-retention diagnostic — VERIFIED PHYSICAL CANDIDATE

Purpose: resolve the v0.6.2 cross-session finding where Part 1 ended at 9 JPG / 10 total catalog entries but restart verification returned to 8 JPG / 9 total entries.

v0.6.3 persists only privacy-safe diagnostic identities after the one allowed Part-1 import:
- SHA-256 identities of every pre-capture baseline JPG entry;
- SHA-256 identity of the one newly discovered JPG;
- existing secondary identity diagnostics retained;
- no raw remote filename/path text.

Restart verification remains read-only:
- one media-count query;
- one P2P lifecycle;
- one catalog GET;
- zero media-file GETs;
- no glasses deletion/mutation.

It classifies the current JPG identity set as:
1. exact saved pre-capture baseline reversion / new item absent;
2. stable baseline plus new item;
3. new item present but catalog membership changed;
4. new item absent and catalog membership also changed.

Verified:
- APK: `releases/v0.6.3/K_G1_G6A_Retention_Diagnostic_v0_6_3.apk`
- APK SHA-256: `5585bbc9d58082ee1c178f622236c76cafb68b456bcaaf2ed7e1a3fb2fa4bef1`
- canonical source/build commit: `203cb1b43ccc7ee4020154ec088c8ec337f577a5`
- canonical build run: `36585496838`
- archive commit: `c1a19c14f8b24f84449d3ff1b2b2b476beac7ed6`
- bounded-scope safety audit: PASS
- Android compile: PASS
- Android Lint: PASS
- APK signature verification: PASS
- artifact archive/upload: PASS

Build-history note:
- the first v0.6.3 attempt was stopped by the safety audit because the audit expected the singular report literal `Diagnostic capsule...` while the code intentionally emitted `Diagnostic capsules...`;
- the assertion was corrected to the actual privacy marker and the complete verified build then passed.

Physical sequence:
1. fresh v0.6.3 install;
2. Phase A baseline;
3. arm and wait for ARMED;
4. capture exactly one photo;
5. allow exactly one persistent JPG import;
6. copy Part-1 report;
7. force-stop/reopen without clearing data or uninstalling;
8. take no new photo;
9. run **Verify restart dedup — NO DOWNLOAD**;
10. return the complete Part-2 report.

**G6B remains blocked until the v0.6.3 retention classification is physically reviewed.**


## G6A v0.6.3 physical Part 1 — AMBIGUOUS +2 VISIBILITY ABORT

Physical v0.6.3 baseline:
- images=8, videos=0, recordings=1;
- catalog=9 safe entries (.jpg=8, .opus=1);
- Phase A completed and transfer mode exited.

After ARMED and the intended single user capture, the first usable passive `0x73/0x01` inventory reported:
- images=10;
- videos=0;
- recordings=1.

This is a +2 image change, so the exact +1 gate correctly failed closed:
`G6A RESULT: FAILED — Ambiguous inventory change during visibility watch; P2P remains blocked.`

No Phase-B P2P/catalog/media transfer occurred, no persistent import occurred, and no retention capsule was committed.

Evidence:
`docs/testing/results/2026-09-29_G6A_V0_6_3_PART1_AMBIGUOUS_PLUS2.md`

Interpretation:
- the report does not prove two shutter captures;
- it proves only that reported inventory changed 8→10 by the first usable post-arm event;
- together with the prior 9→8 cross-session reversion, remote inventory/catalog stability itself is now unresolved.

Next diagnostic should be **no-capture catalog stability**, not another import attempt:
1. snapshot A inventory + catalog;
2. exit transfer;
3. no photo / glasses untouched;
4. bounded quiet interval and reconnect;
5. snapshot B inventory + catalog;
6. compare full opaque JPG identity sets;
7. zero media-file GETs.

**G6A remains open. G6B remains blocked.**


## G6A v0.6.4 no-capture catalog-stability diagnostic — HISTORICAL / SUPERSEDED

Purpose: isolate whether AIMB-G1 inventory/catalog changes when no photo is taken and no media file is downloaded.

The build performs exactly two read-only snapshots in one foreground run:
1. Snapshot A: one inventory query + one P2P lifecycle + one catalog GET.
2. Exit transfer mode and remove P2P group.
3. Fixed 30000 ms quiet interval.
4. User must keep glasses untouched and take no photo.
5. Snapshot B: fresh BLE reconnect + one inventory query + one P2P lifecycle + one catalog GET.
6. Compare inventory counts and opaque SHA-256 identity sets for all safe catalog entries and JPG entries.
7. Exit transfer mode.

Hard boundary:
- exactly two inventory queries total;
- exactly two P2P enters total;
- exactly two catalog GETs total;
- media-file GET code paths: NONE;
- no filesystem import/archive/ledger writes;
- no raw remote filename/path persistence/logging;
- only truncated opaque hash tokens are reported;
- no glasses mutation/deletion.

Verified:
- APK: `releases/v0.6.4/K_G1_G6A_No_Capture_Stability_v0_6_4.apk`
- APK SHA-256: `5b59c2b577edffe2c28e03fa9a47703f83f934997808a63aee4e1084eb310438`
- canonical source/build commit: `a6dc537c37906ed353ccaa23e152933989bdcd59`
- canonical build run: `36806675980` — PASS
- archive commit: `cc1106567cf3db143c704c3a5391b0b44b6623d4`
- bounded-scope safety audit: PASS
- Android compile: PASS
- Android Lint: PASS
- APK signature verification: PASS
- artifact archive/upload: PASS

Physical procedure:
1. install v0.6.4 fresh;
2. force-stop Cyan Glasses;
3. open v0.6.4;
4. tap **Start no-capture stability test**;
5. do not touch the glasses and do not take any photo;
6. keep the app in the foreground through Snapshot A, the 30-second quiet interval, and Snapshot B;
7. copy and return the complete report.

Interpretation:
- STABLE means counts and opaque catalog identity sets remained identical without capture;
- COUNTS STABLE BUT IDENTITIES CHANGED isolates identity churn;
- INVENTORY/CATALOG MEMBERSHIP CHANGED isolates spontaneous membership/count churn.

**G6A remains open. G6B remains blocked pending the physical v0.6.4 report.**


## v0.6.4 logic recheck — SUPERSEDED BY v0.6.4.1

A post-build logic audit found that the original v0.6.4 APK could produce an invalid stability PASS in edge cases and should not be used for physical promotion.

Issues found:
1. **Missing cross-channel parity gate.**
   v0.6.4 compared Snapshot A vs Snapshot B, but did not require BLE image count to equal catalog JPG count inside each snapshot. A repeated mismatch such as BLE=10 / catalog JPG=8 in both snapshots could therefore be classified as stable.
2. **Transfer exit was assumed after a delay.**
   v0.6.4 did not require both the exit BLE write callback and the valid 0x41 exit response before continuing.
3. **P2P cleanup was not proven.**
   `removeGroup` failure was treated as nonfatal without verifying that the group was actually absent, weakening the claim that Snapshot B was a fresh session.
4. **Cleanup callback had no bound.**
   A missing callback could hang the run.
5. **Final PASS did not independently enforce exact operation totals.**
6. Report wording said no photo was "taken" even though the app can only prove that it issued no capture action.

Therefore:
- `releases/v0.6.4/K_G1_G6A_No_Capture_Stability_v0_6_4.apk` is retained for provenance but **MUST NOT be used**.
- v0.6.4 is **SUPERSEDED**.

## G6A v0.6.4.1 corrected no-capture stability diagnostic — HISTORICAL / RED-TEAM BLOCKED

Corrections:
- BLE image count must equal catalog JPG count in both snapshots for PASS;
- exit write callback + valid 0x41 response are both required;
- one `removeGroup` request is followed by one read-only group-state check; a remaining group fails closed;
- cleanup callback is bounded;
- requested 30000 ms quiet interval is verified with monotonic elapsed time;
- exact final totals are required: 2 inventory queries, 2 P2P enters, 2 exits, 2 catalog GETs, 2 total HTTP GETs, 0 media GETs;
- report states only that the app issued no capture action and instructed the user not to take a photo.

Verified build:
- APK: `releases/v0.6.4.1/K_G1_G6A_No_Capture_Stability_v0_6_4_1.apk`
- APK SHA-256: `5726e2075e212e5cadbd7b60925c31057cc6f39ea23d6163f3ab60fca6051c21`
- package ID: `com.parkarsite.g6astability64`
- versionCode: 2
- source/build commit: `fc97196fcce224e785cd9a86bed47c0c00b14f54`
- build run: `36808762256` — PASS
- archive commit: `f1a8bb4b29376cc3e595b51c8eaf4538e85ec85e`
- corrected bounded-scope safety audit: PASS
- Android compile: PASS
- Android Lint: PASS
- APK signature verification: PASS
- media-file GET code paths: NONE
- no raw remote filename/path persistence
- no glasses mutation/deletion

Physical procedure:
1. install/update to v0.6.4.1;
2. force-stop Cyan Glasses;
3. keep AIMB-G1 paired;
4. open v0.6.4.1;
5. tap **Start no-capture stability test**;
6. do not touch the glasses and do not take a photo;
7. keep the app foregrounded through both snapshots and the quiet interval;
8. return the complete report.

**G6A remains open. G6B remains blocked pending the v0.6.4.1 physical result.**


## G6A v0.6.4.2 — RED-TEAM-CORRECTED NO-CAPTURE PHYSICAL CANDIDATE

Only the following immutable exact build is authorized for the next physical test:

- build run: `36811812916`
- attempt: `1`
- build commit: `e97bfc4ac66d6de49007296fdfff311df129801d`
- APK SHA-256: `550d4935f17ed6250feda603a9d2963e79aaa716dd20ed59be00124e97f4ae99`
- exact bundle: `releases/v0.6.4.2/builds/run-36811812916-attempt-1/`

Pre-physical checks:
- safety audit PASS;
- red-team static audit PASS;
- compile/lint PASS;
- signature verification PASS;
- immutable exact-build archive PASS;
- manual state-machine review PASS;
- manual provenance review PASS.

Major corrections over v0.6.4/v0.6.4.1:
- P2P-enter handoff requires both Android write callback and valid credential response;
- generic exit-time `0x41` is ignored for exit proof;
- post-exit confirmation requires matching `0x73/0x01` inventory after exit write callback;
- centralized bounded abort/exit/P2P cleanup;
- case-sensitive exact BLE-reported peer match;
- no per-file hash tokens exported;
- BOM/whitespace catalog normalization rejected;
- full BLE/catalog media parity required;
- exact build commit/run/attempt embedded in report.

Earlier v0.6.4.2 runs `36811380575` and `36811594297` are preserved but NOT PROMOTED.

G6A remains open. G6B remains blocked until the exact run-36811812916 physical report is reviewed.


## G6A v0.6.4.2 physical result — PASS: SHORT-WINDOW NO-CAPTURE STABILITY

Exact tested build:
- run `36811812916`
- attempt `1`
- build commit `e97bfc4ac66d6de49007296fdfff311df129801d`
- APK SHA-256 `550d4935f17ed6250feda603a9d2963e79aaa716dd20ed59be00124e97f4ae99`

Physical report:
`releases/v0.6.4.2/builds/run-36811812916-attempt-1/reports/2026-10-01_G6A_NO_CAPTURE_STABILITY_PHYSICAL_PASS.md`

Result:
- Snapshot A and B both reported 10 images / 0 videos / 1 recording;
- catalogs both contained 10 JPG / 0 MP4 / 1 OPUS;
- all opaque JPG and full-catalog identities remained unchanged;
- full BLE/catalog parity held in both snapshots;
- corrected enter and exit handshakes completed;
- P2P group absence was verified after both snapshots;
- quiet interval measured 30030 ms;
- 2 inventory queries / 2 P2P enters / 2 exits / 2 catalog GETs / 0 media GETs;
- no glasses mutation/deletion.

Gate interpretation:
- bounded no-capture stability: **PASS**;
- overall G6A: **OPEN**;
- G6B: **BLOCKED**.

Next diagnostic: isolate a single physical capture with zero media-file GETs and test exact +1 catalog membership plus retention across a verified reconnect.


## G6A v0.6.5 — SINGLE-CAPTURE CATALOG RETENTION / ZERO MEDIA GETS

Current physical candidate:
- run `36893102299`
- attempt `1`
- build commit `598e9aed94546bff2c9b018114932902aca67e05`
- APK SHA-256 `985edbcc5a8a7b035cd50c71771c7a51b9f166c9d6a827972b2f4b13423c477f`
- exact source SHA-256 `40af18c38038f03ab2ec7745b3dd3efbf50f72757fff41f67d1e6d751efbf1e1`
- exact bundle `releases/v0.6.5/builds/run-36893102299-attempt-1/`

Purpose:
- baseline inventory/catalog;
- verified exit + P2P-group absence;
- fresh BLE capture watch;
- exactly one physical photo after ARMED;
- passive exact +1 required;
- one active +1 confirmation;
- one post-capture catalog GET requiring exactly one new JPG and no baseline loss;
- verified exit + group absence;
- fresh retention reconnect;
- one inventory + one catalog GET;
- require exact post-capture set retention;
- zero media-file GETs throughout.

Pre-physical checks:
- v0.6.4.2 no-capture physical PASS incorporated;
- safety audit PASS;
- red-team static audit PASS;
- compile/lint PASS;
- signature verification PASS;
- immutable archive PASS;
- manual state-machine review PASS;
- manual provenance review PASS.

Earlier run `36893051068` is NOT PROMOTED; its archive push failed only because the later concurrent run had already advanced main.

G6A remains open. G6B remains blocked pending the exact v0.6.5 physical report.


## G6A v0.6.5 physical result — PASS: EXACT +1 PRE-DOWNLOAD RETENTION

Exact tested build:
- run `36893102299`
- attempt `1`
- build commit `598e9aed94546bff2c9b018114932902aca67e05`
- APK SHA-256 `985edbcc5a8a7b035cd50c71771c7a51b9f166c9d6a827972b2f4b13423c477f`

Physical report:
`releases/v0.6.5/builds/run-36893102299-attempt-1/reports/2026-10-01_G6A_SINGLE_CAPTURE_RETENTION_PHYSICAL_PASS.md`

Result:
- baseline: 10 images / 10 JPG / 1 OPUS;
- one physical capture produced passive exact +1 at 15091 ms;
- active inventory confirmed 11 images;
- post-capture catalog: 11 JPG + 1 OPUS;
- all 10 baseline JPG identities retained;
- exactly one new JPG identity;
- no baseline safe identity disappeared;
- verified exit and P2P-group absence;
- fresh retention reconnect remained at 11 images / 11 JPG;
- full safe and JPG identity sets retained exactly;
- new JPG remained present;
- zero media-file GETs;
- exact bounded totals: 3 inventory / 3 enter / 3 exit / 3 catalog GET / 0 media GET.

Gate interpretation:
- no-capture stability: PASS;
- exact +1 capture/catalog delta: PASS;
- pre-download reconnect retention: PASS;
- G6A overall: OPEN;
- G6B: BLOCKED.

Next diagnostic should isolate exactly one media-file GET and then re-check remote retention before persistent import/ledger logic is reintroduced.


## G6A v0.6.6 — SINGLE-JPG GET RETENTION PHYSICAL CANDIDATE

Exact promoted build:
- run `36895589975`
- attempt `1`
- build commit `1ea64b26f311e6b2f18be536e1548766dabe8aa9`
- APK SHA-256 `29920782f16e5ef5785ef62d835622b3dbff0cb1b53f0f5848306f13cf76343d`
- exact source SHA-256 `c07333baa71377d0fc8b7c8bd5b7f661946fdfef949883585c332269cd347674`
- exact bundle `releases/v0.6.6/builds/run-36895589975-attempt-1/`

Purpose:
- reuse proven exact +1 capture/catalog path;
- prove the new JPG survives a fresh pre-GET reconnect;
- GET that exact JPG exactly once;
- 32 MiB cap + HTTP 200 + Content-Length consistency + JPEG SOI/EOI;
- temporary app-cache file only and required deletion;
- no persistent import or ledger;
- verified exit/group absence after GET;
- fresh post-GET reconnect;
- require exact full catalog/JPG-set retention for PASS.

Successful totals:
- 4 inventory queries;
- 4 P2P enters;
- 4 transfer exits;
- 4 catalog GETs;
- 1 media GET;
- 5 total HTTP GETs.

Earlier run `36895263627` is NOT PROMOTED because manual review found a post-cleanup failure dead-end. The corrected run `36895589975` closes that path and passes manual red-team review.

G6A remains open. G6B remains blocked pending the exact v0.6.6 physical report.


## G6A v0.6.6 physical result — REPRODUCED POST-GET INVENTORY MISMATCH

Exact tested build:
- run `36895589975`
- attempt `1`
- build commit `1ea64b26f311e6b2f18be536e1548766dabe8aa9`
- APK SHA-256 `29920782f16e5ef5785ef62d835622b3dbff0cb1b53f0f5848306f13cf76343d`

Evidence:
`releases/v0.6.6/builds/run-36895589975-attempt-1/reports/2026-10-01_G6A_V0_6_6_POST_GET_INVENTORY_MISMATCH_REPRODUCED.md`

Result:
- exact +1 capture path passed again;
- pre-GET retention remained exact;
- exactly one JPG GET completed and validated;
- temp file deleted;
- no persistent import/ledger;
- first valid post-exit inventory after GET did not match pre-GET snapshot;
- group absence was verified;
- diagnostic stopped before post-GET fresh catalog read;
- operator reports same outcome in two runs.

Do not classify this as catalog deletion yet.

Next: v0.6.7 should observe/log the changed post-GET inventory and continue through verified cleanup to a fresh inventory + catalog read.

G6A remains open. G6B remains blocked.


## G6A v0.6.7 — POST-GET INVENTORY TRANSITION OBSERVER

Promoted exact build:
- run `36898159938`
- attempt `1`
- build commit `cb90f25b0bea9cfe308a1d79d9f4235c7f2b21fe`
- APK SHA-256 `b152a20f049d8d33e514b177d3abcb8a01dad00677a046ea58a4a8e5de9dd7ab`
- exact source ZIP SHA-256 `f3ab19b2bdcd390319f3ee7e4659742cc3406417304fb7f29dbc2166ea164092`

Purpose:
- reproduce proven exact +1 capture and pre-GET retention;
- perform exactly one validated JPG GET;
- observe exact exit-time inventory counts even if changed;
- verify P2P group absence;
- fresh reconnect;
- fresh active inventory;
- fresh media.config;
- classify stable post-GET remote state.

Only the post-GET observation branch permits count mismatch without immediate failure. All earlier exit mismatches remain fail-closed.

Concurrent run `36898143517` is preserved but NOT PROMOTED.

G6A remains open. G6B remains blocked pending the exact v0.6.7 physical report.


## G6A v0.6.7 physical result — REMOTE CONSUMPTION SEMANTICS PROVEN

Exact tested build:
- run `36898159938`
- attempt `1`
- build commit `cb90f25b0bea9cfe308a1d79d9f4235c7f2b21fe`
- APK SHA-256 `b152a20f049d8d33e514b177d3abcb8a01dad00677a046ea58a4a8e5de9dd7ab`

Physical evidence:
`releases/v0.6.7/builds/run-36898159938-attempt-1/reports/2026-10-01_G6A_V0_6_7_POST_GET_REMOTE_CONSUMPTION_PHYSICAL_PROOF.md`

Result:
- pre-GET state: 12 images / 12 JPG;
- exactly one JPG GET validated;
- immediate post-GET inventory: 11 images;
- fresh reconnect: 11 images / 11 JPG;
- all baseline JPG identities retained;
- exact downloaded JPG identity absent;
- no explicit delete/mutation command sent.

Conclusion:
**successful JPG GET consumes/removes that exact remote JPG on the tested AIMB-G1 path.**

Known historical report defect:
- runtime header printed `App version: 0.6.6`;
- exact build commit/run/attempt uniquely attribute the run to v0.6.7.

## G6A v0.6.8 — CURRENT TWO-PHASE PHYSICAL CANDIDATE

Only authorized build:
- run `36903742122`
- attempt `1`
- build commit `cf92a44563352ed339d8dd74a825483c7dba39e4`
- APK SHA-256 `3f94a240030c10162c0025853846f6ea29860de2ed36874742cddbb2a61d4b27`
- exact source ZIP SHA-256 `0dd1535b280d383e102a338eb2a9fc5b7106438bea3eb106e56808b9b6e12d54`
- package `com.parkarsite.g6apersist68`
- exact bundle `releases/v0.6.8/builds/run-36903742122-attempt-1/`

Purpose:
1. Phase 1 proves atomic persistent local JPG import + durable opaque receipt under consumptive GET semantics.
2. Phase 2, after a real force-stop/reopen, proves receipt/local JPG persistence with zero network/BLE/P2P and zero duplicate import.

Pre-physical gates:
- safety PASS;
- red-team static PASS;
- compile/lint PASS;
- signature PASS;
- immutable archive PASS;
- manual storage/state-machine review PASS.

Phase 1 must pass before Phase 2. Phase 2 must use the same installed package/data; do not uninstall or clear app data.

If both pass, proceed to G6A closure review.

**G6A OPEN. G6B BLOCKED.**


## HANDOVER POINTER — v0.6.8

Authoritative next-chat resume file:
`00_NEXT_CHAT_HANDOVER.md`

It supersedes older "next" wording for operational resume purposes. Historical evidence sections remain valid.


## G6A CURRENT OVERRIDE — 2026-10-02 v0.6.8 credential-handshake blocker / v0.6.8.1 diagnostic

This section supersedes older "current candidate" wording above.

### v0.6.8 physical Phase 1 blocker — reproduced three times

Exact v0.6.8 build:
- run `36903742122`;
- attempt `1`;
- build commit `cf92a44563352ed339d8dd74a825483c7dba39e4`;
- APK SHA-256 `3f94a240030c10162c0025853846f6ea29860de2ed36874742cddbb2a61d4b27`.

Three supplied physical attempts at 09:53:08, 09:55:25, and 10:00:07 +0530 reproduced the same baseline failure:
- Cyan GATT/notify subscription: PASS;
- media-count query: PASS;
- baseline inventory: 11 images / 0 videos / 1 recording;
- P2P-enter write start: PASS;
- P2P-enter write callback: PASS;
- accepted transfer-credential handshake within the existing 10-second window: NOT OBSERVED;
- zero catalog GET;
- zero media GET;
- zero HTTP;
- no persistent import;
- no durable receipt;
- no capture-watch event;
- abort exit write callback: PASS;
- no matching post-exit `0x73/0x01`;
- local Android P2P group absent after cleanup.

Full reproduced evidence:
`releases/v0.6.8/builds/run-36903742122-attempt-1/reports/2026-10-02_G6A_V0_6_8_P2P_CREDENTIAL_HANDSHAKE_FAILURE_REPRODUCED_3X.md`

Therefore v0.6.8 Phase 1 is currently blocked before capture/catalog/import. Do not keep retrying it unchanged.

### Current authorized diagnostic candidate — v0.6.8.1

Purpose: distinguish whether the v0.6.8 blocker is:
1. no valid `0x41` credential candidate;
2. valid `0x41` activity rejected by the unchanged credential structure;
3. a valid credential inside the original 10-second window;
4. a valid credential arriving only during an additional bounded passive 10-second window.

Only authorized diagnostic build:
- run `36965814011`;
- attempt `1`;
- build commit `beceb27754f491fcae6a53433ad4dd4fcfadc22b`;
- package `com.parkarsite.g6acreddiag681`;
- APK SHA-256 `01ba35d297c6d48dce31242185032d8d37ced39856419e827cc9c9013e4246dd`;
- exact source ZIP SHA-256 `f3d65c6ca0bf2b8d815f5e98e62a8f8420730b350a41b6505e2072537cedd8c2`.

Pre-physical status:
- safety audit PASS;
- red-team static audit PASS;
- compile/lint PASS;
- signature PASS;
- immutable archive PASS;
- manual pre-promotion red-team PASS.

Manual review:
`releases/v0.6.8.1/builds/run-36965814011-attempt-1/reviews/MANUAL_RED_TEAM_PREPROMOTION.md`

Physical scope:
- DO NOT TAKE A PHOTO;
- exactly one media-count write;
- exactly one P2P-enter write;
- original 10-second credential window;
- one additional passive 10-second late-observation window only if needed;
- exactly one allow-listed transfer-exit write;
- zero Android Wi-Fi Direct API operations;
- zero catalog/media HTTP;
- zero persistent import/receipt.

**G6A: OPEN — blocked pending v0.6.8.1 diagnostic classification.**
**G6B: BLOCKED.**


## CURRENT OVERRIDE — 2026-10-02 v0.6.8.2 safe short-response diagnostic

v0.6.8.1 physical diagnostic completed at 2026-10-02T10:29:19+0530:
- baseline inventory 11 / 0 / 1;
- P2P-enter write and callback succeeded;
- one valid `0x41` frame arrived at +72 ms;
- that frame was too short for the credential structure;
- no credential-bearing frame appeared in 10 s normal + 10 s passive late window;
- zero Wi-Fi Direct, HTTP, catalog/media GET, capture, import, or receipt activity.

Evidence:
`releases/v0.6.8.1/builds/run-36965814011-attempt-1/reports/2026-10-02_G6A_V0_6_8_1_CREDENTIAL_DIAGNOSTIC_PHYSICAL_RESULT.md`

### Current and only authorized next physical build

v0.6.8.2 safe short-response diagnostic:
- run `36967449098`;
- attempt `1`;
- build commit `863062eca47d857b1e74fe3f4662125d7f7e12d7`;
- package `com.parkarsite.g6acreddiag682`;
- APK SHA-256 `74c2141d8d42fc65a28515f7f3e779aa9d1f8101fbcf4ba802eade7d168df892`;
- exact source ZIP SHA-256 `40e2d49cbe6a62155202de113cbe43505728ff9ebe396e04fac842e625dbd3fe`.

Purpose: determine whether the safe short `0x41` response is exact ENTER-command-shaped, ENTER-prefix-plus-status, or some other payload shorter than 8 bytes. Payload hex is permitted only when declared payload length <8 bytes, which is below the preserved credential minimum structure and therefore cannot contain SSID/password value bytes.

Pre-physical gates:
- safety audit PASS;
- red-team static PASS;
- compile/lint PASS;
- signature PASS;
- immutable archive PASS;
- manual red-team PASS.

Manual review:
`releases/v0.6.8.2/builds/run-36967449098-attempt-1/reviews/MANUAL_RED_TEAM_PREPROMOTION.md`

Run once:
1. force-stop Cyan Glasses;
2. keep AIMB-G1 powered and paired;
3. do not take a photo;
4. run v0.6.8.2 once;
5. return the complete report.

Run `36967445804` is NOT PROMOTED.

**G6A: OPEN.**
**G6B: BLOCKED.**


## CURRENT OVERRIDE — 2026-10-02 final red-team-cleared v0.6.8.3 diagnostic

Second red-team review revoked v0.6.8.2 before physical use because:
- post-EXIT short-frame classification could contaminate ENTER-observation counters;
- final report wording inaccurately said no raw notification payload was logged even though safe <8-byte short payload logging was intentional.

v0.6.8.3 corrects those issues and an additional mixed-short-response classification edge case.

### Current and only authorized physical diagnostic build

- version: `0.6.8.3`
- run: `36968820818`
- attempt: `1`
- build commit: `e282da324e8a77d56b4e3cdb6ce0b97711bd22ae`
- package: `com.parkarsite.g6acreddiag683`
- APK SHA-256: `2def2dbb77b260d9d9773349df99c6affacc026e7a1d8fdd44882f2b71edb6ec`
- exact source ZIP SHA-256: `1e179e4d488b7aaaec70aabf6ead252a244f3cd5cca06c0fa3bbcd47953c5003`

Pre-physical verification:
- artifact hash independently rechecked: PASS;
- source ZIP hash independently rechecked: PASS;
- bundled safety audit re-run on exact archived source: PASS;
- bundled red-team audit re-run on exact archived source: PASS;
- compile/lint/signature/immutable archive: PASS;
- app DEX scan: no app-scope Wi-Fi Direct/HTTP/media-transfer references;
- transport UUIDs/commands unchanged from v0.6.8.1;
- post-EXIT 0x41 payload is not classified/logged;
- credential-capable payload bytes are never logged;
- mixed short-response activity has an explicit non-ONLY classification.

Manual red-team:
`releases/v0.6.8.3/builds/run-36968820818-attempt-1/reviews/MANUAL_RED_TEAM_PREPROMOTION.md`

NOT PROMOTED / do not use:
- v0.6.8.2 runs `36967445804`, `36967449098`;
- v0.6.8.3 runs `36968350504`, `36968598634`.

Next physical action:
1. install exact v0.6.8.3;
2. force-stop Cyan Glasses;
3. keep AIMB-G1 powered and paired;
4. do not take a photo;
5. run once;
6. return complete report.

**G6A = OPEN.**
**G6B = BLOCKED.**


## CURRENT OVERRIDE — 2026-10-02 v0.6.8.3 physical classification complete

Exact v0.6.8.3 diagnostic run `36968820818`, attempt 1 completed physically.

Result:
- baseline inventory 11 images / 0 videos / 1 recording;
- media-count handshake PASS;
- P2P-enter write + callback PASS;
- one valid framed short `0x41` response arrived about 100 ms after ENTER;
- declared payload length 5 bytes;
- classification `OTHER_SAFE_SHORT_0x41_ONLY`;
- no accepted credential-bearing frame in original 10-second window;
- no accepted credential-bearing frame in additional 10-second passive window;
- exit write callback PASS;
- no matching post-exit `0x73/0x01`;
- zero Wi-Fi Direct / HTTP / catalog / media / capture / import / receipt activity.

Evidence:
`releases/v0.6.8.3/builds/run-36968820818-attempt-1/reports/2026-10-02_G6A_V0_6_8_3_PHYSICAL_CLASSIFICATION.md`

Durable prior evidence relevant to the next hypothesis:
- exact Cyan static trace shows normal post-service-discovery initialization queues dynamic `0x40` time sync first;
- G2C physically proved the exact Cyan-equivalent one-command `0x40` time-sync path;
- static trace does not establish `0x40` as a handshake gate, so initialization dependency is still only a hypothesis.

Next bounded diagnostic question:
test one already-proven `0x40` initialization write immediately before media-count + P2P ENTER, with no photo, Wi-Fi Direct, HTTP, catalog/media GET, import, or receipt logic.

Do not resume v0.6.8 persistent-import Phase 1 until that diagnostic is reviewed.

**G6A = OPEN.**
**G6B = BLOCKED.**


## CURRENT OVERRIDE — 2026-10-02 v0.6.8.4 one-0x40 initialization diagnostic

v0.6.8.3 physically established:
- media-count handshake PASS;
- P2P-enter write + callback PASS;
- one prompt valid short non-credential `0x41` response;
- no credential-bearing frame within 10 s normal + 10 s passive late observation;
- zero Wi-Fi Direct / HTTP / catalog / media / capture / import / receipt activity.

Durable evidence:
`releases/v0.6.8.3/builds/run-36968820818-attempt-1/reports/2026-10-02_G6A_V0_6_8_3_PHYSICAL_CLASSIFICATION.md`

Relevant prior Cyan evidence:
- exact Cyan static trace shows normal post-service-discovery initialization queues dynamic `0x40` time sync before later initialization/media operations;
- G2C physically proved the Cyan-equivalent `0x40` builder and write path;
- static trace does not establish `0x40` as a handshake gate, so this remains a bounded hypothesis test.

### Current and only authorized next physical build

v0.6.8.4 one-0x40 initialization credential diagnostic:
- run `36973886568`;
- attempt `1`;
- build commit `506b3f311be7e2dd8a6cd5ce8f7bf36615f95e25`;
- package `com.parkarsite.g6ainitdiag684`;
- APK SHA-256 `06184f7c634ccb940fa64989c035a03ed96cf43835d0c413aea3a43931fae7e1`;
- exact source ZIP SHA-256 `16a139b81cc05caadd2f05b93d74bea4b4be46ddc1e17f4c84af7c006f112789`.

Sequence:
1. subscribe;
2. exactly one dynamic Cyan-equivalent `0x40` time-sync write;
3. wait only for its BLE write callback;
4. exactly one `0x41 / 02 04` media-count query;
5. exactly one `0x41 / 02 01 04 01` P2P ENTER;
6. bounded 10 s normal + 10 s passive late credential observation;
7. exactly one `0x41 / 02 01 09` EXIT.

Pre-physical verification:
- safety audit PASS;
- strengthened red-team static audit PASS;
- compile/lint/signature PASS;
- immutable archive PASS;
- downloaded APK/source hashes independently rechecked;
- bundled audits re-run from exact archived source: PASS;
- `0x40` payload builder checked field-by-field against physically proven G2C: PASS;
- transport UUIDs and media/ENTER/EXIT payloads unchanged from v0.6.8.3;
- no app-source/app-package Wi-Fi Direct, HTTP, catalog/media, capture, import, receipt, or retry path.

Manual review:
`releases/v0.6.8.4/builds/run-36973886568-attempt-1/reviews/MANUAL_RED_TEAM_PREPROMOTION.md`

NOT PROMOTED:
- v0.6.8.4 run `36973860827`;
- v0.6.8.4 run `36973982291`.

Next physical action:
- force-stop Cyan Glasses;
- keep AIMB-G1 powered and paired;
- do not take a photo;
- run exact v0.6.8.4 once;
- return the complete report.

**G6A = OPEN.**
**G6B = BLOCKED.**


## CURRENT OVERRIDE — 2026-10-02 v0.6.8.4 physical run completed

Authorized v0.6.8.4 run `36973886568`, attempt 1, was executed physically.

The added one-command initialization step completed successfully, but the subsequent transfer-entry behavior remained unchanged from the preceding diagnostic. No transfer setup response was obtained during the bounded observation.

Conclusion: the simple missing-initialization hypothesis is not supported.

Do not build another protocol variant yet. First perform a cold device-state recovery using the existing authorized diagnostic only:
- force-stop Cyan Glasses and all K G1 test apps;
- fully power the AIMB-G1 glasses off using the normal hardware method;
- leave them off briefly, then power them back on;
- do not unpair, clear app data, take a photo, or open the vendor transfer workflow;
- rerun the same authorized v0.6.8.4 once after recovery.

If the transfer setup response returns after cold recovery, classify the blocker as transient device state. If behavior is unchanged, continue root-cause analysis before any new command/build.

G6A remains OPEN. G6B remains BLOCKED.


## CURRENT OVERRIDE — 2026-10-02 17:05 +0530 cold-recovery rerun hit GATT timeout

Exact authorized v0.6.8.4 run `36973886568`, attempt 1, was retried after cold device recovery.

Observed:
- bonded devices total: 7;
- exactly one AIMB-G1-family bonded match;
- target identity resolved;
- GATT did not reach CONNECTED within the 30-second bound;
- diagnostic ended as `PRECONDITION_OR_TRANSPORT_FAILURE`.

No protocol stage was reached:
- 0x40 writes: 0;
- media-count writes: 0;
- P2P-enter writes: 0;
- transfer-exit writes: 0;
- Wi-Fi Direct / HTTP / catalog / media / capture operations: 0.

Evidence:
`releases/v0.6.8.4/builds/run-36973886568-attempt-1/reports/2026-10-02_G6A_V0_6_8_4_COLD_RECOVERY_GATT_TIMEOUT.md`

Interpretation:
this run does not retest the P2P credential blocker. It failed earlier at BLE transport establishment. The Android bonded record is present, but that does not prove the glasses were BLE-connectable/advertising during the attempt.

Next action is transport recovery only, not a new build:
1. force-stop Cyan Glasses and v0.6.8.4;
2. turn phone Bluetooth OFF;
3. fully power AIMB-G1 OFF;
4. wait briefly;
5. turn phone Bluetooth ON;
6. power AIMB-G1 ON;
7. wait for Bluetooth to settle before opening any app;
8. do not unpair, clear app data, open Cyan, or take a photo;
9. run the same exact v0.6.8.4 once.

Because the failed rerun reached zero proprietary writes, one transport-precondition retry is authorized.

G6A remains OPEN. G6B remains BLOCKED.


## CURRENT OVERRIDE — 2026-10-07 final pre-handover status

Latest exact physical evidence:
- v0.6.8.4 run `36973886568`, attempt 1, commit `506b3f311be7e2dd8a6cd5ce8f7bf36615f95e25`;
- GATT transport recovered and connected normally;
- service discovery and notifications passed;
- one Cyan-equivalent `0x40` write and response were observed;
- media-count handshake passed;
- current inventory was 0 / 0 / 0;
- P2P-enter write/callback passed;
- the same short non-credential `0x41` response returned;
- no credential-bearing frame appeared in 10 s normal + 10 s passive late observation;
- exit write callback passed;
- no matching post-exit `0x73/0x01`;
- zero Wi-Fi Direct / HTTP / catalog / media / capture activity.

Evidence:
`releases/v0.6.8.4/builds/run-36973886568-attempt-1/reports/2026-10-07_G6A_V0_6_8_4_TRANSPORT_RECOVERED_CREDENTIAL_BLOCKER_PERSISTS.md`

### What is now ruled out
- transient BLE/GATT failure as the main blocker;
- simply waiting longer for the credential frame;
- credential parser boundary as the obvious primary fault;
- missing single `0x40` time-sync initialization;
- media inventory count as the main cause.

### Historical controls that still matter
- G3B v0.3.1 physically succeeded with direct subscribe -> `02 01 04 01` -> credential response -> EXIT.
- v0.6.7 physically completed four P2P-enter cycles on 2026-10-01.

### Rethink direction
Do not keep repeating v0.6.8.4 and do not create another timeout/parser variant.

Current research priority:
1. reconstruct the exact Cyan/Oudmon pre-transfer state preparation beyond single `0x40`;
2. determine whether device work-state reset / transfer-finished / P2P-reset semantics are required before ENTER;
3. compare the successful G3B/v0.6.7 path against the currently failing state;
4. only after that, authorize the smallest bounded physical test.

External implementation evidence worth reviewing:
- some Oudmon/HeyCyan implementations explicitly use workType 15 as a P2P/reset-state operation;
- workType 9 is treated as transfer-finished cleanup;
- one implementation documents a broader pre-transfer preparation sequence including battery, time sync, device info, wear support, volume, and media-count activity before transfer mode.

These external semantics are hypotheses/supporting evidence only until matched against Cyan/repository evidence. Do not promote them to fact without confirmation.

### Gate state
- G6A = OPEN.
- G6B = BLOCKED.
- No new APK is authorized yet.

## CURRENT UPDATE — 2026-10-11 automated v0.6.8.5 CI build verified

- Automatic CI builds have been restored for changes to `source/v0.6.8.5/**`, its build workflow, or exact-build archive script on `main`; manual dispatch remains available.
- Release archive-only commits do **not** trigger another build; workflow concurrency serializes v0.6.8.5 builds.
- First automatic build `38116492149` failed before compilation because the CI runner lacked `rg` (ripgrep). Both static audits were changed to portable `grep`; no new glasses protocol commands were introduced.
- Successful automatic CI run: `38116572973`, attempt `1`, exact source commit `c38203f6e96044b7d36b6b6c12d1775079d750e9`.
- Safety audit, red-team static audit, host-JVM regression checks, Android compilation, Android lint, APK signature verification, immutable release archiving, and Actions artifact upload: **PASS**.
- Exact build: `releases/v0.6.8.5/builds/run-38116572973-attempt-1/`.
- APK SHA-256: `49a134cc3e971faf1f9c3c5560cdbe4bf674b058ab58f64e1213469bdce9ddaf`.
- Source ZIP SHA-256: `2d1f149a8f62ef3043bcb4d8b669ebb31a78d6aba14478c8526b8e518deb152c`.
- **Build success is NOT physical authorization.** Separate exact-build manual lifecycle/provenance review and explicit physical promotion are still required; do not install or run the APK yet.
- **G6A OPEN. G6B BLOCKED.**

## CURRENT OVERRIDE — 2026-10-11 v0.6.8.5 exact-build manual review and bounded physical authorization

The one-time v0.6.8.5 diagnostic CI candidate is now **authorized for ONE supervised bounded PHYSICAL DIAGNOSTIC ONLY** after an independent exact-build manual review. This supersedes earlier generic "not authorized" wording in source-level prebuild documentation; it does not authorize a production APK or G6A closure.

- Exact build source commit: `c38203f6e96044b7d36b6b6c12d1775079d750e9`.
- GitHub Actions run: `38116572973`, attempt `1`; CI conclusion: **SUCCESS**.
- Exact immutable bundle: `releases/v0.6.8.5/builds/run-38116572973-attempt-1/`.
- APK SHA-256: `49a134cc3e971faf1f9c3c5560cdbe4bf674b058ab58f64e1213469bdce9ddaf`.
- Exact source ZIP SHA-256: `2d1f149a8f62ef3043bcb4d8b669ebb31a78d6aba14478c8526b8e518deb152c`.
- Full independent decision and limitations: `releases/v0.6.8.5/builds/run-38116572973-attempt-1/reviews/MANUAL_RED_TEAM_PREPROMOTION.md`.
- The build is safety-audit, host-JVM regression, compile, lint, signature, and immutable-archive verified. The lint report contains 12 non-blocking warnings.
- One run ONLY. Force-stop Cyan; keep AIMB-G1 paired; Bluetooth/Wi-Fi on; no capture, no reset, no repeat, no network transfer.
- Important limitations: suffix-only Wi-Fi peer matching; largely broadcast-driven connection-state observation; 5s post-group BLE event window. A negative/inconclusive outcome is NOT proof the glasses cannot enter P2P.
- Stop if cleanup reports failed/indeterminate, preserve report, and inspect Wi-Fi Direct group state before any further attempt.
- Do not resume persistent import until this diagnostic's full physical report is reviewed. Never treat CI success as physical PASS.

**G6A OPEN. G6B BLOCKED.**

## CURRENT OVERRIDE — 2026-10-11 G6A v0.6.8.5 physical INCONCLUSIVE

Physical one-time diagnostic completed at 2026-10-11T11:45:57+0530:
- Exact build: run `38116572973`, attempt `1`, source commit `c38203f6e96044b7d36b6b6c12d1775079d750e9`.
- Complete operator report: `releases/v0.6.8.5/builds/run-38116572973-attempt-1/reports/2026-10-11_G6A_V0_6_8_5_PHYSICAL_INCONCLUSIVE.md`.
- New root-cause assessment: `docs/research/G6A_V0_6_8_5_INCONCLUSIVE_PEER_MATCH_ANALYSIS_2026-10-11.md`.
- BLE GATT, notifications, discovery-before-ENTER, one ENTER write/callback all succeeded. Peer count rose from 0 to 1 but zero matched; **no P2P connect was attempted**, so association/readiness remains untested.
- Proven earlier G4A used exact BLE-reported P2P name. Tested v0.6.8.5 uses only a bonded BLE-address suffix match; its header's "name-or-suffix" claim is inaccurate.
- One 0x73 event was counted during pending ENTER callback but event ID was not retained. Meaning unknown.
- One EXIT write/callback succeeded, discovery stopped, and dual post-cleanup group-absence checks passed; no media/HTTP operations.
- **INCONCLUSIVE. Do not repeat unchanged.** Next: exact Cyan name-matching recheck and, if necessary, sanitized no-connect peer classification + early 0x73 event-ID timing. No new physical APK authorized.

**G6A OPEN. G6B BLOCKED.**

## CURRENT OVERRIDE — 2026-10-11 v0.6.8.6 passive diagnostic exact-build prepromotion

**Reason for v0.6.8.6:** The one-time v0.6.8.5 physical run on 2026-10-11 showed one Wi-Fi Direct peer but no suffix match; it never attempted association. Historical G4A/G4A2 used an exact credential-derived P2P name. Current short 0x41 response does not provide that name. v0.6.8.5 also discarded the CRC-valid early 0x73 event ID while ENTER write callback was pending.

**Frozen passive diagnostic source/build**:
- Specification: `docs/research/G6A_V0_6_8_6_PASSIVE_PEER_IDENTITY_SPEC_2026-10-11.md`.
- Source: `source/v0.6.8.6/`.
- Exact source commit: `90c2acb4f8736acf6ff024bfa3ba660ead09dad9`.
- GitHub Actions: run `38118060511`, attempt `1`, **SUCCESS**.
- Exact immutable archive: `releases/v0.6.8.6/builds/run-38118060511-attempt-1/`.
- APK SHA-256: `d05ce2a23d25d409fc583c3830b9e574577586f2eb2f21e830895d9eece099d0`.
- Source ZIP SHA-256: `9202118df6eb15a5628fdf0d199c909bc0b8ca47b01e02b93396bdc02422473b`.
- Independent exact-build manual review: `releases/v0.6.8.6/builds/run-38118060511-attempt-1/reviews/MANUAL_RED_TEAM_PREPROMOTION.md`.
- Safety/red-team/host-JVM, compile/lint, signature, archive and artifact checks: PASS. Lint has 12 nonblocking warnings. Two harmless build-info wording defects recorded in manual review.

**Physical decision:** Conditional PASS for **ONE supervised passive diagnostic run only** of the exact APK above. No Wi-Fi Direct `connect`, `cancelConnect` or `removeGroup`, and no media, HTTP, capture, reset or retry. It performs one bounded discoverPeers + ENTER, reports only safe peer-name categories and CRC-valid 0x73 event ID timing buckets, then one EXIT and verified read-only cleanup.

The user must not repeat any failed/indeterminate run, must preserve the full terminal report, and must not interpret a single peer or model prefix as proof of glasses identity. Do not perform any production import until the new diagnostic result is reviewed.

**G6A remains OPEN. G6B remains BLOCKED.**



### 2026-10-11 G6A Step 3 offline crash-safe reference (NOT a device gate)
Source: `source/g6a-recovery-core/` and `docs/research/G6A_STEP3_OFFLINE_CONSUMPTIVE_RECOVERY_RED_TEAM_2026-10-11.md`. Pure Java 17, no Android/radio/network. Test 85 assertions including six abrupt JVM process stops; GitHub run 38125976170 PASS; hygiene 38125976168 PASS. Locally validated bytes can be recovered with no second remote GET after verified crash; partial/uncertain transfers are quarantined, not retried. Not production exactly-once or on-device power-fail proof. Does not advance G6A physical gate; G6B BLOCKED.


### 2026-10-11 Step 4 source-only peer-identity reference (not gate pass)
Identity research: source/g6a-identity-core/ and docs/research/G6A_STEP4_PEER_IDENTITY_RED_TEAM_AND_TEST_SPEC_2026-10-11.md. Hardened Java 17 offline CI 38126649073 PASS (54 assertions), hygiene 38126649087 PASS. A derived candidate, full BLE suffix, or model prefix is not sufficient to authenticate the current P2P peer. Previously observed single OTHER peer still unidentified and no current group formed/tested. No diagnostic APK or physical run authorized. G6A OPEN; G6B BLOCKED.


### 2026-10-11 G6A Step 4 retry (source-only, no physical gate promotion)
Original Cyan DEX recheck and direct frozen-v0.6.8.5/v0.6.8.6 matcher tests expose a v0.6.8.6 OTHER-category blind spot for hypothetical peer names ending with **colon-formatted** bonded Bluetooth address. See docs/research/G6A_STEP4_RETRY_ORIGINAL_DEX_RAW_ADDRESS_BLIND_SPOT_2026-10-11.md. CI run 38127615703 PASS (77 assertions), hygiene 38127615701 PASS. Actual anonymous peer was not identified; do not connect unknown peer or repeat prior passive scan unchanged. A discriminating observer would need raw-address suffix aggregate and temporal phase, and separate authorization. G6A OPEN; G6B BLOCKED.


### 2026-10-11 Virtual Lab phase 1 — OFFLINE SUBSETS ONLY
Additive shared-core candidate and test harness: lab/virtual-aimb-g1/. Source commit 1c195bd6fb6254365994520cabc48a493e6ed95c, CI run 38130089425 PASS with 24/24 Java 17 synthetic assertion sets, and hygiene run 38130089461 PASS. Details and initial hygiene-fail correction: docs/testing/results/2026-10-11_VGL_PHASE1_24_OFFLINE_TEST_RESULT.md. These are **not production Android, emulator, radio, or physical proofs**; scenario matrix 01–03 marked OFFLINE SUBSET RUN / INTEGRATION PENDING; 72 remain unrun. P2P peer identity and preservation-safe GET still unproven. No experimental APK or real-glasses testing authorized. **G6A OPEN; G6B BLOCKED.**


## LATEST OVERRIDE — 2026-10-11: ALL 96 VGL LANE A OFFLINE SUBSETS VERIFIED
Latest code verified at source commit 34a218ccec0116909cc07fbc75c2a729b63a791a. GitHub offline workflow 38131350988 SUCCESS, hygiene 38131350927 SUCCESS. All 96 distinct planned scenario IDs (12 packs x 8) executed synthetic safety-subset assertions; two red-team suites and an exact-ID manifest guard PASS. Pack 09 executes ACTUAL offline RecoveryImportStore filesystem/crash-barrier paths; the other new policy models are candidate-only and NOT wired to the shipping Android app. New audit fixes reject wrong-shaped HTTP bodies, incomplete reserved receipts, missing baseline photos, unsafe preflight cleanup and tested raw identifier/secret leaks. Initial runner-shell quotation failure in 38131306328 was fixed before final green CI. Detailed result: docs/testing/results/2026-10-11_VGL_LANE_A_96_OFFLINE_TEST_RESULT.md. Review: docs/testing/VGL_LANE_A_96_RED_TEAM_REVIEW_2026-10-11.md. This supersedes earlier statements that 72 are unimplemented, but DOES NOT constitute 96 full production-integrated PASS or any Android/emulator, peer/firmware, originals-retention or physical PASS. No APK, glasses commands or media GET authorized. Existing releases unchanged. Next priorities: single adopted core integrated into Android, safe one-emulator fake-local-server test, perhaps feasibility-gated dual AVD, and separate real identity + originals-preservation research. **G6A OPEN; G6B BLOCKED.**


## 2026-10-11 V2 VERIFIED OVERRIDE — ANDROID SOURCE COMPILES, HOST-LOCAL HTTP 7/7 PASS
Latest V2 verified source: c16b5898fd3d7caf8b2261ddec2c7ed80f5a2c91. Read docs/testing/results/2026-10-11_VGL_V2_ANDROID_COMPILE_HOST_HTTP_RESULT.md and docs/testing/VGL_V2_ANDROID_SOURCE_RED_TEAM_2026-10-11.md. Additive Android simulator-only Gradle project lab/virtual-aimb-g1/android-simulator/ compiles the ACTUAL shared VirtualGlassesCore, policies, protocol, identity and RecoveryImportStore into a no-permissions, source-only Android Activity plus compiled but UNEXECUTED instrumentation hook. API 36, JDK17, Gradle 9.6. Android CI 38132519731 SUCCESS: compile-only; verified merged manifest and NO APK built or installed, NO emulator. Recovery core Files.readString ported to strict 4 KiB bounded UTF-8 read to permit Android Java compilation; previous recovery CI 38132290876 PASS. A separate HOST JVM loopback HTTP simulator in lab/virtual-aimb-g1/host-http/ runs 7/7 synthetic fault cases (GET200, 500, 302, truncation, corrupt JPEG, consumptive-on-GET, forbidden other host) against ACTUAL RecoveryImportStore; together with 96/96 offline synthetic IDs and both red teams CI 38132519735 PASS, hygiene 38132519714 PASS. These are NOT Android emulator runtime tests, real phone tests, production adapter integration, physical identity proof or original-preserving sync. Historical remote JPG GET consumes original; OWNER REQUIREMENT remains unsatisfied. DO NOT BUILD/INSTALL EXPERIMENTAL APK OR RUN PHYSICAL MEDIA GET without separately scoped authorization. Next: one-AVD emulator-only instrumentation after specific approval, full shipping-path adapter integration, then independently verify actual peer and originals-preserving method. G6A OPEN; G6B BLOCKED.


## LATEST OVERRIDE — 2026-10-11 V3: ANDROID EMULATOR RUNTIME PRIVATE STORAGE PASS
Actual single Google APIs Android 16/API36 emulator runtime verified on source revision 7495e9bba9a0bcf0323e859fcd19f10902f251c9. GitHub workflow https://github.com/kphomedocs-hue/Glasses-/actions/runs/38141611598 SUCCESS with exact VGL-EMU-01 PASS, VGL-EMU-02 PASS, VGL_EMULATOR 2/2 PASS. App-private no-backup RecoveryImportStore commit/receipt/reopen, injected AFTER_FETCH_MARK -> REMOTE_UNCERTAIN with no retry, and AFTER_VERIFIED_JOURNAL -> local-only recovery verified on Android. Runner force-stops app/test before independent second instrumentation session; this is NOT kill during a write or power-loss testing. Source-only Android emulator package and instrumentation were assembled as ephemeral APKs, installed and uninstalled **ONLY ON THE GitHub-hosted virtual device** with zero requested app/test permissions. No upload or physical phone APK. The initial runtime run 38141069637 failed; red-team sanitized trace in 38141319056 isolated ExceptionInInitializerError during first import, traced to Android ICU pattern differences for unescaped JSON closing braces; corrected shared Catalog regex, then verified success. Evidence: docs/testing/results/2026-10-11_VGL_V3_EMULATOR_ANDROID_RUNTIME_RESULT.md and docs/testing/VGL_V3_EMULATOR_RED_TEAM_REVIEW_2026-10-11.md. No Android HTTP yet, no production app adapter, no Bluetooth/P2P, no firmware peer identity, no actual decodable photo, NO remote original preservation. The previous 96 offline scenario IDs remain OFFLINE SUBSET RUN; INTEGRATION PENDING rather than upgraded to end-to-end. Remote JPG GET+EXIT previously consumed original; do not issue real GET or install a physical APK without separately scoped authorization. Existing frozen releases unchanged. **G6A OPEN; G6B BLOCKED.**


### 2026-10-11 V3B Android emulator actual process-death recovery (NOT physical gate)
Pure synthetic API36 Android emulator app-private storage using shared RecoveryImportStore, one virtual phone, zero manifest permissions. Source commit 6bde5ef0451984e5dd812d0159ecc277bc216aad. GitHub 38163205078 SUCCESS: real JVM `Runtime.halt(73)` after fetch marker, after verified journal, and during a three-byte partial write, followed by independent fresh-process recoveries; no second byte Source; incomplete bytes still quarantined. Companion CI compile/96/offline/hygiene SUCCESS. See docs/testing/results/2026-10-11_VGL_V3B_ANDROID_ABRUPT_PROCESS_RECOVERY_RESULT.md and docs/testing/VGL_V3B_ANDROID_HARD_STOP_RED_TEAM_REVIEW_2026-10-11.md. Not full phone power cut, actual firmware/media, original photo retention, or production Android sync; G6A OPEN/G6B BLOCKED.


### 2026-10-12 V3C six-boundary Android emulator hard-stop result — software-only PASS
Actual API36 emulator run 38169936791 SUCCESS: 6/6 abrupt JVM process terminations after transaction barriers with fresh-process local recovery; normal 2/2 storage instrumentation PASS. Detailed report docs/testing/results/2026-10-12_VGL_V3C_ANDROID_SIX_BARRIER_IMPLEMENTATION.md. This upgrades simulated Android recovery evidence only; not hardware power-loss, shipping Android integration, actual consumptive-transfer protection, or original-preservation proof. G6A OPEN; G6B BLOCKED.


### 2026-10-12 V4 RISK-FIRST DEVELOPMENT OVERRIDE — STEPS 07–09 SOFTWARE-SCOPE PASS
The current authority is `docs/testing/V4_RISK_FIRST_PLAN_2026-10-12.md`, not the superseded HTTP-first discussion. Step 01 source audit and Steps 02–04 preservation/identity static review are committed; Step 05 pure-Java interfaces and early Step 06 shipping-default-deny guard verified. The **same new** `SharedTransferCoordinator` completes one host-only synthetic catalog -> exact +1 opaque JPG -> actual `RecoveryImportStore` local receipt -> synthetic EXIT sequence, plus 43 adversarial assertions. Java host CI run `38277694218` SUCCESS; hygiene `38277694277` SUCCESS; report `docs/testing/results/2026-10-12_V4_STEPS07_08_SHARED_HOST_INTEGRATION.md`. Step 09 source-only **compile** of unchanged shared controller into current Android API36 zero-permission simulator PASS, run `38278073484`, after correcting a separate CI preflight relative path. No APK was built or installed; Android emulator run of the *new* coordinator (Step 10) not done. Report `docs/testing/results/2026-10-12_V4_STEP09_API36_SHARED_CONTROLLER_COMPILE.md`. All new host/Android inputs remain injected, not live phone/glasses evidence. JPG is a shape-only marker fixture, not a decoded photograph. No original-preserving real media method verified; actual P2P peer identity remains unknown. **Physical G6A OPEN; G6B BLOCKED.** Real media GET and physical-test APK remain prohibited without independent evidence and separate authorization.


### 2026-10-12 V4 ANDROID SAME-COORDINATOR RUNTIME — STEPS 10–11 BOUNDED PASS
The same `SharedTransferCoordinator` class as the verified JVM host path now runs in one real API36 Android emulator under a separate AndroidTest-only synthetic fixture permit. GitHub run [38280843057](https://github.com/kphomedocs-hue/Glasses-/actions/runs/38280843057) SUCCESS, exact source SHA `46c242cd183a116521a3d81477903dddcbef3695`; matched Android compile 38280843127, offline 38280843183 and hygiene 38280843017 all SUCCESS. New integration commits an Android-generated **decodable 32x24 JPG** with durable local receipt, independently reopens after force stop, and survives real instrumentation process `Runtime.halt(73)` **at new-coordinator VERIFIED journal**, recovering entirely from local disk with no second synthetic Source. This is not real phone power loss, actual AIMB-G1 JPEG/EXIF fidelity, MP4/OPUS, or proof of glasses original retention. Full report: `docs/testing/results/2026-10-12_V4_STEP10_11_ANDROID_SHARED_RUNTIME_AND_FULL_JPEG.md`. Step 10 PASS in emulator synthetic scope. Step 11 PASS for generated JPEG encode/decode dimensions and stored/recovered decoding, but not vendor metadata parity. Steps 12–14 remain open; final release and physical evidence still blocked. **G6A OPEN; G6B BLOCKED.**


### 2026-10-12 V4 FINAL SOFTWARE-LAB CHECKPOINT — NO PHYSICAL GATE PROMOTION
New same `SharedTransferCoordinator` API36 synthetic run 38280843057 PASS (one real Android Bitmap-generated/decoded 32x24 JPG, persistent file/receipt, independent restart, fresh-process VERIFIED-journal `Runtime.halt(73)` recovery). Source/host Step 07–08 integration evidence retained unchanged. New offline `MixedMediaRecoveryStore` adds durably journalled, shared daily JPG/MP4/OPUS numbering and conservative old-JPG reservation migration. Final host 38 assertions in run 38282545306 PASS and latest same-source API36 mixed runtime 38282672292 PASS (mixed receipt reopen, interrupted MP4 local recovery, AndroidTest-only fixture location preflight). Details: `docs/testing/results/2026-10-12_V4_STEP10_11_ANDROID_SHARED_RUNTIME_AND_FULL_JPEG.md`, `docs/testing/results/2026-10-12_V4_STEP12_MIXED_DURABLE_HOST_ANDROID.md`. Step 13 release isolation audit recorded but no real signed production APK to certify; Step 14 software/hardware convergence decision is HOLD in `docs/testing/V4_STEP14_SOFTWARE_HARDWARE_CONVERGENCE_DECISION_2026-10-12.md`. Production BLE/P2P/HTTP adapters NOT complete; vendor MP4/OPUS/JPG metadata parity NOT proven; actual P2P peer UNKNOWN; physical GET+EXIT original JPG disappearance still blocks the preserve-originals objective. **C1 HOLD, C2 BLOCKED, C3 NO-GO, C4 BLOCKED. G6A OPEN, G6B BLOCKED.** No physical glasses or authorized real media GET.


### 2026-10-12 — REAL K SITE CAPTURE OFFLINE READ-ONLY ANDROID PREVIEW: SOFTWARE-SCOPE PASS
A minimal **local-only** Site Capture facade and read-only Android UI source now live under `apps/site-capture/`. Host offline facade test 38284068924 PASS (16 assertions). Hardened zero-permission Android API36 compile [38285067603](https://github.com/kphomedocs-hue/Glasses-/actions/runs/38285067603) SUCCESS with class-absence guard: shared remote-transfer controller / host test-grant not compiled into preview, no APK produced in that compile lane. API36 virtual UI run [38285067667](https://github.com/kphomedocs-hue/Glasses-/actions/runs/38285067667) SUCCESS: temporary virtual-only no-permissions preview displayed mandatory `Media transfer disabled` plus local archive. Initial Gradle Kotlin sourceSet exclusion broke two earlier compile runs; fixed to JavaCompile exclusion and all final gates passed. Details `docs/testing/results/2026-10-12_V4_SITE_CAPTURE_PRODUCTION_OFFLINE_UI_SCAFFOLD.md`. This is not a live BLE/P2P/HTTP integration or authorized physical-test APK and does not establish original preservation. Public user manual says `Import` saves phone copy but does not document original retention. Evidence gaps for vendor documented preservation listed in `docs/research/G6A_ORIGINAL_PRESERVATION_VENDOR_EVIDENCE_REQUEST_2026-10-12.md`. **C1 production HOLD; C2 BLOCKED; C3 NO-GO; C4 BLOCKED. G6A OPEN; G6B BLOCKED.**


### 2026-10-13 — READ-ONLY SITE CAPTURE UI WITH NONEMPTY DURABLE STORE + ANDROID15 RUNTIME: SOFTWARE PASS
`apps/site-capture/android-preview/` now tests the real read-only Activity against 3 synthetic app-private JPG/MP4/OPUS receipts and a separate process restart, then uncertain remote state and intentionally corrupt local journal. API36 [38340827600](https://github.com/kphomedocs-hue/Glasses-/actions/runs/38340827600) **4/4 UI PASS**. Separate Android15/API35 [38341334991](https://github.com/kphomedocs-hue/Glasses-/actions/runs/38341334991) **4/4 UI PASS** with preview `minSdk=35`, Android16/API36 same-source regression [38341308157](https://github.com/kphomedocs-hue/Glasses-/actions/runs/38341308157) **PASS**, compile-only [38341320200](https://github.com/kphomedocs-hue/Glasses-/actions/runs/38341320200) PASS. Documents: `docs/testing/results/2026-10-13_V4_SITE_CAPTURE_POPULATED_ARCHIVE_ANDROID_RUNTIME.md` and `docs/testing/results/2026-10-13_V4_SITE_CAPTURE_API35_API36_COMPATIBILITY.md`. Emulator ephemeral APKs only; preview still omits coordinator/test-grant, uses zero permissions and cannot GET/associate with real glasses. Vendor MP4/OPUS validity, real peer identity, original-on-glasses persistence and production release are still unverified; **C1 HOLD, C2 BLOCKED, C3 NO-GO, C4 BLOCKED. G6A OPEN; G6B BLOCKED.**


### V5.1 2026-10-13 — CYAN ORIGINAL-DEX DOWNLOAD/EXIT STATIC AUDIT: 27/27 PASS, PRESERVATION NO-GO
The original user-supplied Cyan APK `base.apk` SHA256 `1e700628d76fa4fa84047632e2ccce3673f1a01966fbf8c583985568f3aaaf64` and all six extracted embedded DEX files were privately hash/byte-compared; method-table/DEX invoke offsets independently rechecked `AlbumDepository.downloadGlassFile`, success/error callbacks, phone-local `processDownloadedFile`, empty-phone-queue `fileDownloadComplete`, BLE EXIT `02 01 09`, Wi-Fi Direct teardown and local `GFileUtilKt.deleteFile`. 27/27 offline assertions PASSED. Local `BlockingDeque.removeFirst` and `File.delete` **cannot** be treated as glasses-side deletion commands. **But** v0.6.7 physical one-JPG GET+EXIT still removed the exact remote catalog identity; v0.6.5 no-GET EXIT-only control retained it. Cyan's normal error path retries media request, and its exact EXIT callback does not wait for acknowledgement before scheduled cleanup; copying those assumptions would be unsafe. READ `docs/research/V5_1_CYAN_MEDIA_DOWNLOAD_EXIT_FORENSICS_2026-10-13.md`, `docs/research/V5_1_CYAN_MEDIA_EXIT_RED_TEAM_2026-10-13.md`, `docs/testing/results/2026-10-13_V5_1_CYAN_MEDIA_EXIT_STATIC_AUDIT.md`. Full remote firmware causality and non-consumptive transfer remain **OPEN**. No media GET, radio, physical APK, release, or glasses operation in V5.1. **G6A OPEN; G6B BLOCKED; C1 HOLD; C2 BLOCKED; C3 NO-GO; C4 BLOCKED.** Next V5.2 research-only cause matrix and vendor evidence.


## 2026-10-31 — V5.2 OFFLINE CAUSAL / MANUFACTURER EVIDENCE SLICE COMPLETE
No V5.1 APK/DEX work repeated. V5.2 reports:
- `docs/research/V5_2_GET_EXIT_CAUSAL_EVIDENCE_MATRIX_2026-10-31.md`
- `docs/research/V5_2_MANUFACTURER_TRANSFER_PRESERVATION_EVIDENCE_2026-10-31.md`
- `docs/research/V5_2_RED_TEAM_AND_DECISION_2026-10-31.md`

Evidence boundary: the existing successful JPG GET followed by normal EXIT/teardown/reconnect is associated with disappearance of that identity from the remote catalog; no-media-GET EXIT control retained its JPG. Neither isolates the causal event. Catalog absence is not proof of physical erasure. Public product/manual material documents Cyan/CyanGlasses app import over Wi-Fi, but no reviewed source guarantees preservation or documents an original-preserving alternative. Manufacturer request is drafted, not sent. No device access, media GET, BLE command, APK build/install, or physical test occurred. This is research only; **C3 NO-GO, G6A OPEN, G6B BLOCKED, C1 HOLD, C2 BLOCKED, C4 BLOCKED.** Keep real media GET disabled. Next: obtain exact model/firmware-scoped authoritative support evidence; do not infer permission for a hardware test from these reports.

## 2026-10-31 — V5.4 PUBLIC PROTOCOL IMPLEMENTATION AUDIT
Community implementations for HeyCyan compatible devices describe a similar BLE + Wi-Fi Direct HTTP architecture: `/files/media.config` manifest, `/files/<filename>` payloads, local gallery saving and transfer-mode exit. They do not independently validate this AIMB-G1 firmware. They add transport reliability and retry handling but do not document original preservation, a read-only GET, a keep-original flag, an alternate endpoint or a way to distinguish catalog hiding from storage deletion. Community implementations span multiple hardware families and firmware versions, so their behavior cannot be assigned to this AIMB-G1 unit. This evidence strengthens protocol architecture only; **C3 NO-GO, G6A OPEN, G6B BLOCKED.** Report: `docs/research/V5_4_PUBLIC_PROTOCOL_IMPLEMENTATION_AUDIT_2026-10-31.md`.
