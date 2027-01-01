# 3.3.0 development candidate: three-round verification

The approved A illustration and B cat asset are unchanged; the other two themes are retained. Two scene JSON files change navigation metadata, not artwork. No Internet permission is introduced. The isolated next build is not a compatible update to an older preview.

## Comparable results

The frozen 32-check [rubric](pro-app-refinement-eval.md) and [render harness](FixedReviewCaptureTest.java) have SHA-256 e085a538b74ebf2d72cbd99982e66878e0878a5738c11b092be61d3bfd635a55 and 7dfe43b89257350de12a308301d0fd5448b1d0d7b1f88441112e9870a7a3adde. All four candidates used the same fixture and 15 native Android views. Supplementary matched probes exposed actual initially unsolicited alarm arming and motion switching, and were repeated on each snapshot under the original rubric; the earlier checkpoint scores remain archived.

| Stage | Verified lower bound | Native candidate suite | Key finding |
|---|---:|---:|---|
| Baseline 3.2.1 | 76.5/100 | 70/70 | Repetitive chrome, missing interactive hints; fresh launch arms a mood alarm |
| R1 | 88.5 | 76/77 | Quiet art-first home, clearer entry, physical water-route defect |
| R2 | 90 | 83/83 | Dry shore route and distinct destination behaviors; mid-action reduced-motion regression |
| R3 | 95 | 88/88 | Quiet fresh install; existing settings preserved; motion switching fixed; partial records show correctly |
| Integrated R3 | 95 | 88/88 | Identical production hashes and 15 renders; fixed harness 2/2 |

R3 is the strongest development candidate. Existing signing identity is unavailable, so safe in-place upgrade is **not** proven. The separate preview has its own ID and key and does not access, migrate, delete, or replace an older installation. The original unmodified baseline test suite was separately rerun on rounds 1–3: 55/70 each, with the same 15 failures caused by changed controls/selectors and an unresolved legacy PDF export assertion. These are not counted as passing original tests. See [original failure review](original-failure-review.md) for precise classifications and the independent stronger checks; no failed test was erased from the locked evaluation.

All original asset files match the baseline byte-for-byte (two metadata JSON changes are intentional). The integrated test-runner emitted a background Robolectric ResizeFrame exception despite zero failed assertions; this runtime warning is preserved in QA evidence. Native JVM rendering is not a physical device test. A separate API 28 software emulator was used for additional checks; this is not Galaxy S23 or Android 13+ notification-shade validation.

## Review history
- [R1](pro-app-refinement-review-r1.md)
- [R2](pro-app-refinement-review-r2.md)
- [R3 and matched supplementary results](pro-app-refinement-review-r3.md)

No real patient or device-user records were used in any evaluation. Release keys, passwords, temporary records and build/sandbox outputs must never enter the public repository.
