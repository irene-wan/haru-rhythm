# 하루리듬 2 클래식

3.2.1 (47452fc417a64e2392e09955babffab9bb1c7c37) is the exact design baseline. The village, cat and animation code, original art and resources, QuickPaper visual design, and PDF contents/consent implementation remain unchanged. No new game interactions or rewards were introduced.

Selective improvements from the previous measured UX investigations:
- Previously answered mood questions can be corrected without re-answering intervening questions. Past days use past-day question wording.
- Accidental sleep/outdoor duration selections can be reverted to the prior recorded value or true missingness; closing a changed draft offers explicit save or discard. Zero stays zero.
- No alerts are enabled by default on a fresh installation; an existing schedule list is preserved. Diary labels distinguish missing medication from disabled alerts.
- The existing report period card adds only observed mood and sleep averages and the number of observations. Invalid date keys are ignored without deleting data; real corrupted records are not silently overwritten.

Validation: identical original test commands with native render captures on baseline (70/70) and Classic (76/76, including six additive synthetic behavior cases), no skipped tests. Each generated 182 actual native capture files; 176 were byte-for-byte equal. Six differences: day-diary, home-settings, report-large-font, report-mood, report-outdoor, report-sleep. All world/cat and original mood/medication capture outputs matched. Original application art/assets 46/46 byte-identical in the Classic APK; existing tests untouched. No Internet permission. Physical Galaxy S23 install and complete PDF output not tested in this revision.

The separate `com.harurhythm.app.next` package is signed with the same owner certificate as the 3.3 and 3.4 previews, version code 12, to offer a Classic update to the newer preview without removing the original `com.harurhythm.app.preview` installation ("하루리듬 2"). The older preview's different signing key is unavailable. Do not delete the old app or assume its separate diary is transferred. APK signature/package/version compatibility checked; actual in-place installation for this Classic version was not tested.
