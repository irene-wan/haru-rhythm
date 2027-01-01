# Frozen comparison and integrated verification

This is a targeted product benchmark, **not** a percentage of clinical efficacy or all possible app behaviors. No real patient records were used. The original, R1, final R2, and integrated source all used [the identical locked evaluator](rubric.md) and actual native SDK33 surfaces. R1 was evaluated before R2; it was not retrospectively compared only to a finished winner.

| Frozen check | Public 3.3 | R1 | Corrected R2 | Integrated |
|---|---|---|---|---|
| 01. Art + health entry + guide | P | P | P | P |
| 02. Returning play signpost, regular and compact | F | P | P | P |
| 03. Which place was selected, no accidental write | F | P | P | P |
| 04. First growth remains visible and genuinely actionable | F | F | P | P |
| 05–08. Three taps; topics; notification AM/PM; current vs remembered hour | 4P | 4P | 4P | 4P |
| 09. Missing is not missed or an alert setting | F | P | P | P |
| 10. Recorded and still-missing cross-domain diary digest | F | P | P | P |
| 11. Dated safe navigation | P | P | P | P |
| 12. Next effective reminder, including blocked access | F | P | P | P |
| 13. Accurate 5/7 range, missing vs zero and independent metrics | P | P | P | P |
| 14. Mind and body on initial populated summary | F | P | P | P |
| 15. One-action empty-report recovery | F | P | P | P |
| 16. Local preview precedes optional memo consent and external share | P | P | P | P |
| 17–19. Compact access, restored position, stable reduced motion | 3P | 3P | 3P | 3P |
| 20. Real update plus parsed, separately consented PDF artifacts | U | U | U | U |
| **Verified total / 100** (5 points per check) | **55** | **90** | **95** | **95** |
| Upper bound including unknowns | 60 | 95 | 100 | 100 |

**Winner:** corrected round two. Parents/folders of the winning integration were not assumed to pass: both the hand-off snapshot and integrated tree were compiled and rerun. `P` means the whole frozen check was observed; `F` is a known counterexample; `U` is insufficient evidence, never reported as a pass. One old wording assertion in R1 actually failed (87/88); neither that failure nor an intermediate R2 motion regression was removed from this comparison. The earlier 3.3 report used a different rubric and cannot be compared numerically to this one.

## Verification evidence

1. **Same unmodified benchmark:** rubric SHA-256 `33683095477a775126ae122773aca19a996e3598f8ee588ea1d5db787e228017`, fixed native capture SHA-256 `7dfe43b89257350de12a308301d0fd5448b1d0d7b1f88441112e9870a7a3adde`, supplemental capture SHA-256 `3bd59c63f043274dcfd976deb695319dfff7d58cee66b17224905a6a22c7e353`. All 20 original source test/helper files identical to public 3.3 before and after integration. Candidate tests only additive; the old tests ran separately. The original APK was not rebuilt and substituted for the actual update identity check.
2. **Integration:** corrected source and independently compiled integrated production files share SHA-256 `9960c136e33981d30c3abe6acacc3483b4709aaa80e277c2c5c6468c12a36efd`. The 15 fixed native images were pixel/file-identical, including the compact 320dp/140% and all three original worlds. Direct root-coordinate touch targets and genuine canceled-sheet camera / 144px day / 220px setting restoration were rerun in both. See [lossless same-rectangle crops](evidence/README.md) for the R1 defect that simpler semantic tests missed.
3. **No score alteration, no known unresolved introduced regression:** a second-stage 429-pixel motion replay defect was reproduced before correction. An identical extra assertion and full affected 13-test group passed after (“no replay” = 0 changed canopy pixels). The relevant change touched two motion sources plus one added regression case. No health-writing camera, network/analytics permission, prompt to change treatment, redesign of the selected art, or production dependency on test fixtures was introduced. The 46 artwork assets and all 13 app resource files are unchanged. This does not mean every possible behavior, OEM or device was tested.
4. **Delivery bounds:** Android SDK `apksigner` and `aapt2` independently verified the existing 3.3 and corrected signed APK: same `com.harurhythm.app.next` and SHA-256 signing certificate `97b7ad8df066d3fc7b1a64fec0ab380a0aa714e113eb5e3cb324281fba5b5952`, version code **10 → 11**, valid APK v2/v3 signatures. Both retain the same three permissions (notifications, reboot, exact alarms) and no network permission. Same signature/package/greater version are evidence of compatibility, **not proof that an OS installed the update without losing records**. Other old preview package IDs/keys are not asserted upgradable. Do not uninstall a previous data-bearing version just to force an update.

This was not a Galaxy S23/One UI device test. The real phone's notification shade, denied/late OEM delivery, and actual device battery cost weren't measured. Compact 140% may wrap the current-hour shortcut to two lines; all words and touch regions remain present. No external recipient or patient data was used to test sharing.

### Machine outcomes and remaining evidence

| Stage | Fixed captures | Original 3.3 tests | Locked supplemental | Camera/tab + physical touch observers | Added candidate tests |
|---|---:|---:|---:|---:|---:|
| Public 3.3 | 2/2 | 88/88 | 5/5 | 1/1 and 2/2 observations | not applicable |
| R1 | 2/2 | **87/88** | 5/5 | 1/1 and 2/2 observations (recorded 1-pixel flaw) | 17/17 |
| Initial R2, rejected | 2/2 | 88/88 | 5/5 | 1/1 and 2/2 observations | 22/22; later extra no-replay case red |
| Corrected R2 | 2/2 | 88/88 | 5/5 | 1/1 and 2/2 observations | 23/23 |
| Integrated | 2/2 | 88/88 | 5/5 | 1/1 and 2/2 observations | 23/23 |

The independently compiled corrected R2 and integrated outputs matched exactly: **15 fixed PNGs** and **17 supplemental PNGs plus 21 interaction/accessible-state traces** were file-identical. In addition to the signature check, [a separate native compatibility check](drivers/LegacyPrefsReader.java) generated a synthetic typed preference payload with the actual public 3.3 Store; in a fresh process for each of 3.3, R1, corrected R2 and integrated builds, unchanged readers preserved two dates, a missing day vs an explicitly zero activity field, taken and deliberately skipped dose, optional memo and a customized enabled reminder, with no mutations during reading. This test is supplementary and does not increase the frozen score. The private test fixture is not published.

Criterion 20 remains **unverified**: the independent file/upgrade instrumentation did not produce both a verified Android installer transition *and* two parsed output files in this evaluation. Real observed preview/consent UI, the serializer compatibility test, absent network permission and matching signer are encouraging, but do not substitute for those missing end-to-end results. No PDF-parser or actual S23-install success is claimed.
