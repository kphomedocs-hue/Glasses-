# V5.9 — Which firmware ran on the glasses, and what does Autosave protect?

17 December 2026 · AIMB-G1 · [Reviewed revision](https://github.com/kphomedocs-hue/Glasses-/commit/94be8d619ff862db5183e93859bc6e0d51204b62)

**Keep live transfer disabled.** The recorded hardware revision is `AM01SPG1_V1.4`. Both installed firmware versions remain unknown. The original Cyan app can display the main and Wi-Fi software versions, but it can shorten each value and read the two from stored preferences. Its Autosave setting controls whether the app saves media to the phone gallery. Neither the setting nor the transfer instructions reviewed establish preservation on the glasses.

## What the records can establish

| Evidence | Finding | Confidence and limit |
|---|---|---|
| [19 September discovery](../testing/results/2026-09-19_G1_PHYSICAL_DISCOVERY_PASS.md) | The hardware read succeeded. The firmware read returned status 133. | Direct historical observation. The [diagnostic](../../source/v0.1.2/app/src/main/java/com/parkarsite/g1discovery/MainActivity.java) prints only the status on failure. There is no version to decode from it. |
| [1 October transfer](../../releases/v0.6.7/builds/run-36898159938-attempt-1/reports/2026-10-01_G6A_V0_6_7_POST_GET_REMOTE_CONSUMPTION_PHYSICAL_PROOF.md) | One selected JPG was absent from the fresh catalog. All eleven baseline JPGs remained. | Direct evidence of catalog loss after the transfer session. The report supplies neither firmware version. A later version record would need separate evidence of continuity to describe this session. |
| [Cyan code and layout audit](../testing/results/2026-12-17_V5_9_CYAN_VERSION_FIELD_AUDIT.md) | The app can assemble four values from one device response. Its About screen reads separately stored fields. | Strong evidence about this app build. No runtime response containing those four values was found for this unit. |
| [Hardware family evidence](V5_6_EXACT_HARDWARE_PUBLIC_SOURCE_EXCLUSION_2026-10-31.md) and [CyanBridge's model guide](https://cyanbridgelabs.com/smart-glasses/models/aimb-g1) | Several hardware prefixes share the retail model. | A family name, a suffix such as V1.4 or another unit's release cannot identify this unit's firmware. |

### How to evaluate an existing record

The best lead is a **dated record of one complete device response**. In the examined Cyan build the corresponding fields are `firmwareVersion`, `hardwareVersion`, `wifiFirmwareVersion` and `wifiHardwareVersion`. The first and third are the two firmware strings. Treat this as an evidence checklist for material already retained. Do not reconnect, enable logging or retrieve anything from the glasses.

| Existing evidence, strongest first | How much it would settle |
|---|---|
| One complete record with all four nonblank values, date, known device association and credible provenance | Could establish the pair at the time of observation. Check the hardware field against the September observation. Do not assume a different date or session used the same pair. |
| A dated About screenshot with all four device rows | Provides displayed values only. For example, the invented strings `BOARD_A_BUILD1` and `BOARD_A_BUILD2` both display as `A` in the inspected About path. A matching screenshot alone cannot recover the omitted characters. |
| Two separate cached values, a support-page version, an offered update or a file name | No proof of a simultaneous installed pair. A proposed update can differ from the running build. |
| APK version, Android target, K diagnostic version or GATT status | These identify software on the phone or an operation result. None identifies the installed glasses firmware. |

**Screen discrepancy.** For software strings with three parts, About can show the second part while the Home Wi-Fi field shows the third. On a two-part Wi-Fi string, three vendor display paths may request a nonexistent third part. This was identified in code and simulated with invented values. No crash was observed on this unit. A mismatch between screenshots alone does not establish a firmware change.

Keep any source evidence private. A screenshot of this page can include the Bluetooth name and address. Reports should contain only the necessary version fields, date, provenance and uncertainty. Do not publish screenshots, raw logs, device identifiers or app packages.

## Transfer alternatives and challenges

| Proposal | Evidence reviewed on 17 December 2026 | Decision |
|---|---|---|
| Toggle Cyan Autosave to keep originals | The original app's album layout and gallery writer connect this switch to saving a phone copy. Its low-memory prompt separately suggests importing media to relieve storage pressure. | Reject as a preservation control. The prompt makes source removal plausible but cannot show whether bytes are erased, moved or hidden, or when this might happen. |
| Rely on interrupted transfer recovery | The [AIMB-G1 manual PDF](https://ae-pic-a1.aliexpress-media.com/kf/Sd8899301af2046fc9cbe8333913dc6394.pdf) describes a transfer pause below 20% battery and resumption after charging. It describes saving photos and audio to the phone. | A low-battery pause says nothing about replaying an interrupted file, partial data, abrupt disconnects or retention after successful import. This reseller-hosted manual gives no exact hardware and firmware pair. |
| Use a documented vendor export or USB storage | [Vidhon](https://www.szvidhon.com/product/intelligent-ai-camera-glasses-g1.html) lists Wi-Fi transfer for media. [Vikor](https://www.vikor.com.cn/products/1779381687789) lists Wi-Fi file transfer and magnetic charging. | No reviewed source specifies a preserving export or USB storage mode for this revision. Supplier identity and advertised media formats are insufficient to establish compatibility. |
| Use Cyan's account or app version as a substitute for a record | The [exact Android listing](https://play.google.com/store/apps/details?id=com.aitowe.aitoglasses) mentions version synchronization and names A03. Its [linked privacy policy](https://qingchengfurtureglasses.com/cyanglasses/cyanglasses_privacy_en.html) discusses firmware information sent to a server on connection. | Neither supplies this unit's versions, promises both versions are retrievable, or specifies source retention. No vendor account, private vendor service, support request or device action was used to obtain a version. |

## Causal decision and stop point

The [V5.8 ordering result](V5_8_INVENTORY_BEFORE_GROUP_REMOVAL_2026-12-17.md) still holds. The app recorded the reduced count before asking Android to remove the group. Only the later catalog established which entry was missing. The new evidence concerns the phone's handling of version data and saved copies. It does not separate body completion, stream closure, a transfer-dependent EXIT or delayed work on the glasses. No conclusion about physical erasure or MP4 and audio behavior follows.

**Resume only with materially new evidence.** A matched manufacturer specification would need to cover original bytes, continued access after reconnect, and failure or retry behavior for each media type. An existing dated device trace could instead narrow the causal event. Neither would by itself pass a physical gate. Avoid repeating the same version searches or interpreting a successful phone save as proof of retention.

**G6A OPEN · G6B BLOCKED · C3 NO-GO · C1 HOLD · C2 BLOCKED · C4 BLOCKED**
