# V5.9 — Cyan firmware fields, version display and gallery behavior

17 December 2026 · [Decision and evidence ranking](../../research/V5_9_FIRMWARE_EVIDENCE_AND_AUTOSAVE_2026-12-17.md) · [Baseline](https://github.com/kphomedocs-hue/Glasses-/tree/94be8d619ff862db5183e93859bc6e0d51204b62)

**Scope.** Static inspection of retained project records and the owner-supplied Cyan app. No device interaction, media requests, BLE commands, APK execution or installation, vendor inquiries or firmware changes. The analysis used local, temporary readers for compiled layouts, resource tables and referenced DEX methods. No third-party binary, private log or device identifier is included here.

## Historical evidence search

- The full history reachable from the baseline contains 777 commits and 1,758 distinct file blobs. The scan covered 1,593 non-archive blobs, 111 ZIPs and 54 APKs. Recursive archive inspection counted 3,826 non-directory entries, including nested containers and duplicates across builds.
- Searched for model and version forms, device-information labels, firmware accessors and the four-field record labels. The search included an additional ASCII and UTF-16LE check for the distinctive firmware fields, and a filename review for traces, firmware and databases. The 36 candidate binary paths were Android build or cache artifacts. Model-like values reduced to the known hardware and the previously excluded AM01G1 examples. The 11 GitHub issues and 40 comments reviewed added no firmware pair.
- Existing project materials also included an Android split package and a 19-file diagnostic source bundle. The source bundle repeats the hardware observation. The split archive contains four application packages and their manifest. Neither is a recorded device session. Targeted searches of retained project materials found no attributable four-field record. The search cannot exclude unindexed images, differently formatted records, private phone storage, unavailable logs or material outside the sources reviewed.
- The [discovery report](2026-09-19_G1_PHYSICAL_DISCOVERY_PASS.md) matches its [original commit](https://github.com/kphomedocs-hue/Glasses-/commit/57709efe0da509a7f076220256f0aac754ae7d5f) byte for byte. Both diagnostic artifact hashes match the [release record](../../../releases/v0.1.2/BUILD_INFO.md). The archived and tracked [MainActivity.java](../../../source/v0.1.2/app/src/main/java/com/parkarsite/g1discovery/MainActivity.java) match at SHA-256 `d8d26144a2fcfcc8cf6f220cedf22bcdd2b3bd10c236d3f1b5ec4af2e1d4220d`.
- Lines 427–445 queue available, readable, allowlisted fields. Lines 467–479 print the value only on success and otherwise record the status. Lines 769–777 distinguish hardware, firmware and software. The recorded Device Information Service included firmware and hardware characteristics but lacked the separate software revision characteristic. The firmware read failed. The serial was deliberately omitted. See [Bluetooth assigned numbers](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/Assigned_Numbers/out/en/index-en.html), [Device Information Service §§3.4–3.6](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/DIS_v1.2/out/en/index-en.html) and [Android read callback semantics](https://developer.android.com/reference/android/bluetooth/BluetoothGattCallback).
- Of the 152 tracked Java files, only discovery v0.1, v0.1.1 and v0.1.2 contained direct `readCharacteristic(` calls. This check alone cannot rule out embedded version data in another message. The [safe validator sample](../../../tools/testdata/g1_report_safe.txt) is a fixture listing a characteristic, with no measured version.

## Direct Cyan inspection

The split ZIP matched the [recorded export digest](../../research/CYAN_PROVENANCE.md). The base SHA-256 was `1e700628d76fa4fa84047632e2ccce3673f1a01966fbf8c583985568f3aaaf64`, the build identified in [V5.1](../../research/V5_1_CYAN_MEDIA_DOWNLOAD_EXIT_FORENSICS_2026-10-13.md). This review focuses on other code paths. The English resource split had no replacement for the four device version labels checked. DEX program counters below are hexadecimal 16-bit code-unit positions relative to each method's instruction array.

### One response can contain four values

In `classes4.dex`, `DeviceInfoResponse.acceptData` decodes separate UTF-8 strings and composes one information-level log message. In `classes.dex`, `DeviceCmdInit.init$lambda$1` passes each getter result to a separate `UserConfig` setter. The compiled `activity_device_about.xml` layout and binding distinguish the four rows from the app version.

| Response field | Store in response | Getter → preference setter | About row | View ID |
|---|---|---|---|---|
| `firmwareVersion` | 0039 | 003e → 0047 | Software version | `tv_sw_version` |
| `hardwareVersion` | 0047 | 002c → 0035 | Hardware version | `tv_hw_version` |
| `wifiFirmwareVersion` | 0055 | 0008 → 0011 | WIFI software version | `tv_wifi_sw_version` |
| `wifiHardwareVersion` | 0063 | 001a → 0023 | WIFI hardware version | `tv_wifi_hw_version` |

The four response fields default to empty strings. The presence of labels does not guarantee a successful parse or complete fields. The record would need all four values and an independently credible session association.

### Why screenshots can mislead

- `UserConfig` delegates version storage to MMKV. The fields are `fmVersion`, `hwVersion`, `fmVersionWifi` and `hwVersionWifi`. Their defaults are empty. `BleCommonDataParseKt.parseDeviceInfoData` can write main firmware or hardware independently at 0028 and 004a. `OTAActivity.onDestroy$lambda$11` can update the Wi-Fi pair separately. The device About path does not prove all four values were collected together.
- In `classes4.dex`, `DeviceAboutActivity.initView` reads hardware directly at 003f and 009b. For the software rows it checks for an underscore at 005b and 00b3, splits at 0077 and 00ce, then takes index 1 at 007b and 00d2. Without a separator it uses the stored value directly. The app version at 00ef comes from the phone package. On synthetic inputs `ALPHA_R2_01` and `BETA_R2_09`, the About rule would display the same `R2`. No version can be inferred from this example.
- Home prefixes values with `wifi:` and `FW:`. An additional register-level check found that the Wi-Fi display rule differs from About. The difference matters when comparing historical screenshots.

### Three Wi-Fi display paths have a possible indexing error

In each of these `classes4.dex` paths the code skips indexing when the list has fewer than two elements. Otherwise the Wi-Fi path reads **index 2**, the third element. The main firmware path reads index 1. The Wi-Fi check therefore admits a two-element list for which index 2 is out of bounds.

| Method | Wi-Fi size comparison and list read | Main firmware read |
|---|---|---|
| `HomeFragment.loadViews` | 0050 and 0052, index register v5 holds 2 | 008f, v9 holds 1 |
| `YourGlassActivity.loadViews` | 008c and 008e, v7 holds 2 | 00be, v11 holds 1 |
| `YourGlassActivity.refreshOtaSuccess` | 002e and 0030, v5 holds 2 | 005e, v9 holds 1 |

The register check decoded the constant, less-than branch and interface-call arguments in all three methods using the [Dalvik instruction formats](https://source.android.com/docs/core/runtime/dalvik-bytecode) and [Kotlin split semantics](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.text/split.html). The following is an offline replay of those rules with invented values.

| Stored Wi-Fi value | About | Home or Your Glass Wi-Fi path |
|---|---|---|
| `RELEASE` | RELEASE | RELEASE |
| `BOARD_R2` | R2 | Index outside list |
| `BOARD_R2_A` | R2 | A |
| `BOARD_R2_B` | R2 | B |

This is a conditional finding in the vendor app. The unit's actual input format and runtime behavior are unknown. Two screenshots can disagree even with unchanged cached data. Do not stitch them together to invent a version or modify the vendor APK. A local implementation should preserve the entire supplied field and treat missing values as unknown.

### Why an old log may be missing

`DeviceInfoResponse.acceptData` joins the four labeled fields at 0000, 0070, 007c and 0088 and calls `XLog.i` at 0098. Two independent limits apply.

1. In `classes2.dex`, `GlassApplication.initXLog` branches on `UserConfig.getDebug` at 0060–0069. The debug branch selects the minimum signed integer threshold, and the other branch selects 6. The preference defaults to false in the inspected constructor. In `classes4.dex`, the XLog logger's information level is 4 and its print methods return below threshold. A normal non-debug configuration can therefore suppress that line. No record of this owner's runtime configuration was found.
2. The file logger uses date-based names and configures `FileLastModifiedCleanStrategy` with 259,200,000 ms (three days) at 0041–0044. Cleanup can remove older eligible log files based on last modification. This is a policy for phone-side logs, with no guaranteed deletion time and no implication for media on the glasses.

A missing line cannot establish that the device never supplied the values. No tracing or logging changes were made.

### What Autosave changes

`activity_album_setting.xml` describes a phone gallery save after synchronization. `AlbumSettingActivity.initView` reads `getPictureAutoSave` at 0046, and its switch callback writes the preference at 000b. `AlbumDepository.saveFileToAppGalleryFolder` reads it at 0006. With the preference off, 000c jumps to the return at 018d. The other path includes Android MediaStore destinations and ContentResolver writes. No command to preserve the remote item was identified in this path. `MainActivity$MyDeviceNotifyListener$parseData$2.invoke` refers to the low-memory import message `ble_glass_41` at 0007. A UI suggestion to import is weak evidence of the intended workflow and cannot identify a firmware commit point.

## Verification record

The targeted local check passed 62 assertions across response fields and getters (8), preference mapping (12), display logic (16), layout values (4), logging (14) and gallery behavior (8). These checks test selected bytecode and resource observations only. They are separate from V5.1, and do not count as independent hardware trials. The separate three-method display check and synthetic replay above are outside that count. The temporary checker is not part of repository CI.

For reproduction, use the matching private base package, decode the layouts against its resource table and inspect the methods above. For each fingerprint, start 16 bytes after the listed DEX code item offset and hash exactly twice the listed instruction count in bytes, without padding or exception data.

| Method in classes4.dex | Code item offset | Code units | SHA-256 of instructions |
|---|---|---|---|
| DeviceInfoResponse.acceptData | `0x4902cc` | 162 | `0fa3ae3439b8c5cc3a9c73e9bfb148a37298e753c906efdff573a1a7287fa546` |
| DeviceAboutActivity.initView | `0x234ed0` | 266 | `8235a0719d737480c3d74a2fb5fee7d07ca7b56d33f113f4199aef64c3808344` |
| AlbumDepository.saveFileToAppGalleryFolder | `0x177e44` | 402 | `04b03046393addc6024650d6b23d2b5371ab8b1c448fbaefc39c2acd59615342` |

**Result** — main firmware unknown, Wi-Fi firmware unknown, original retention unverified. **G6A OPEN · G6B BLOCKED · C3 NO-GO.**
