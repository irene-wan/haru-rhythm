# Independent comparison: two improvement rounds, not two concepts
The artifact being judged is the actual Android application. This is a new, more discriminating rubric than the 3.3 development report; the numbers are not interchangeable. The [locked checks](rubric.md) cover keeping the original artwork, play being responsive with no hidden health writes, truthful records when nothing was entered, returning without losing position, quick recording, and getting a clinically neutral report locally.

## What was kept constant
- Android SDK 33, Korean locale, native Robolectric graphics, exact 360×780dp regular and 320×640dp/140% large type. The unchanged [fixed view capture driver](../FixedReviewCaptureTest.java) renders 15 surfaces. Same seven dates, five recorded, two genuinely missing, explicit zero outdoor time, morning medication and evening explicitly skipped, and one **synthetic** memo. No real records, no real patient, no physical S23 implied by these renders.
- The original 3.3 test sources from public commit `42ce95cd7640870411e7dfbd76c4406f97297e9c` were evaluated verbatim against each candidate. Additional candidate tests were run separately; none replaced an old failed test.
- External [matched journey observer](drivers/Ux34JourneyProbe.java) runs the actual 2/4/3 choices, 8am and 7pm notifications (choosing “9” records 09:00 / 21:00 hours), regular & compact return after 9s, actual root touch, mixed diary, reminder opt-in/system block, and saves native pictures **and** accessibility bounds. This is an Android simulation; receiving a Robolectric notification doesn't confirm Samsung's physical shade or battery policy.
- Two symmetric additional measurements clarify the original locked checks 04/18. [Retention](drivers/UxRetentionProbe.java) exercises a real canceled sheet, camera state and separately scrolled tabs. [Physical touch](drivers/UxGateTouch.java) measures post-save targets and routes screen coordinates through the root. This observer records missing/tiny targets instead of pretending a programmatic `performClick` makes them usable; an “OK” in the measurement harness means it ran, **not that the app passed the UX requirement**. Both observations were applied alike to baseline, R1, R2 and live.
- On a disposable software Android 9 / API 28 emulator only, a [standalone instrumentation source](device/UxDeviceProbe.java) checks a signed in-place update and reads the two actual locally generated reports from a synthetic preview's URI before and after clicking consent. It refuses physical hardware, non-.next package and unmarked existing records; it does not open a sharing destination. Success also requires parsing the resulting real PDFs and verifying that the unique synthetic note is absent by default and appears only after opt-in. Never install this QA package or seed records on a user's phone.

## Reproducibility notes
For each frozen source tree the release runner compiled its real `app/src/main` into independent classes + resources with aapt2 and Java 17; used unchanged 3.3 tests from the reference above, `docs/evaluation/FixedReviewCaptureTest.java` and the external observation classes on test-only classpaths; then ran the following **same** JUnit entries with `HARU_CAPTURE_DIR` pointing at a fresh private output per stage. No observer or inference is in the shipping APK.

1. `org.junit.runner.JUnitCore com.harurhythm.app.FixedReviewCaptureTest`
2. `org.junit.runner.JUnitCore` with all original test classes unchanged
3. `org.junit.runner.JUnitCore com.harurhythm.app.Ux34JourneyProbe`
4. `org.junit.runner.JUnitCore com.harurhythm.app.UxRetentionProbe`; `org.junit.runner.JUnitCore com.harurhythm.app.UxGateTouch`
5. Candidate-only tests, release build, manifest/art/size/signer review, and any actual physical-emulator evidence are reported separately.

The score requires inspection of output: a narrow view might have a valid accessible name but no practical hit area, just as a generated design might look attractive without an actual functioning screen. See per-stage scorecards and final verification for failures, selected winner and device scope. Keep signing credentials, binaries from the test package, OS images and private user data out of the public tree.

## Results
[3.3 baseline](baseline.md) · [Round 1, including the failed original regression test](round-1.md) · [Round 2 and the rejected intermediate motion build](round-2.md) · [Final matrix and verification](verification.md) · [Like-for-like real native post-save crops](evidence/README.md).

## Additional data compatibility observer, not part of the score
The offline typed-pref test [LegacyPrefsReader](drivers/LegacyPrefsReader.java) is separate from the fixed UX suite and does **not** establish a successful in-place update. First run only in a clean disposable baseline runtime with `HARU_33_SYNTHETIC_FIXTURE` set to a new private path and `HARU_33_FIXTURE_MODE=MAKE_FROM_33`; rerun unchanged with fixture mode `READ` in separate disposable stage runtimes. It intentionally cannot operate on a populated Android user profile.
