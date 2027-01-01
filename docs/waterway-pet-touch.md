# 물빛 골목: 비언어적 펫 상호작용 (3.2.5)

## Reference techniques, not copied game assets or proprietary source
- [Virtual Petz developer paper](https://alumni.media.mit.edu/~benres/verbiage/Virtual%20Petz%20A%20Hybrid%20Approach%20to%20Creating%20Autonomous%2C%20Lifelike%20Dogz%20and%20Catz.htm): direct touch, separate behavior and animation layers, animal vocal feedback rather than text.
- [Issues of Autonomous Character Design](https://alumni.media.mit.edu/~benres/verbiage/CDGC97.html): short transition latency, variation, eyelids and direct interaction.
- [Neko Atsume 2 developer release](https://www.hit-point.co.jp/press/press_nekoatsume2_en.pdf): objects and quiet observation instead of demanding pet chores. The developer does not identify its engine here.
- [Rive listeners](https://rive.app/docs/game-runtimes/unity/listeners): hit areas and pointer movement state changes. We retain Android Canvas and the existing original art, rather than port to a new engine.
- [Android SoundPool](https://developer.android.com/reference/android/media/SoundPool): predecoded short effects, pitch variation and resource release.

## Changes
* Removed entire world-space speech layer, all cat dialogue and prop narration. Accessible action labels remain. Journal prompts, UI confirmations and postcard collection are not cat dialogue.
* Tap to greet; rub directly across the body to enter a sustained soft lean and slow blink using the same painted standing source. Release/cancel, planted root, no camera drag while petting. Deliberate completed stroke invokes the existing finite companion memory system once; no journal/leaf writes, timed farming, or penalties.
* Tap the yarn when the cat reaches it to initiate the existing path-constrained roll. No repeated restart.
* Preload two short real cat recordings locally. User interaction only, no ambient calls; stop in the background, independent sound preference, no audio focus grab, no overlapping samples, silent-mode respect.
* Do not replace any cat illustrations or other theme assets.

## Sound licenses
* cat_meow.ogg: MBPL, [Cat meow 1](https://freesound.org/people/MBPL/sounds/668817/), CC0 1.0. Mono, 44.1 kHz, high-pass and brief fades; 0.665s.
* cat_purr.ogg: Mafon2, [Cat short purr](https://freesound.org/people/Mafon2/sounds/436542/), CC0 1.0. Mono, 44.1 kHz, high-pass and brief fades; 1.323s.
* Both recordings are individual sound effects, not music. [CC0 dedication](https://creativecommons.org/publicdomain/zero/1.0/).

## Verification (2027-01-01)
The Mac was offline, so cloud verification used Android SDK 35 aapt2/javac/D8 with the original resources and identical Robolectric 4.14.1 JUnit runtime for both revisions (Android 33). Existing 87 tests passed on both revisions, with capture output enabled. Candidate combined run: 90 passes (87 existing + initial 3 new); all 5 final new interaction tests passed independently with the same runtime. Audio tests verify loaded-resource playback calls, throttling, and mute/silent logic through SoundPool's test shadow, not a physical speaker. Rendered stroke frames were inspected for original face/line, stable paws and no world-space text. Production package com.harurhythm.app.next, versionCode 16, v2/v3 signatures verified against the previous signer. No device installation or physical Galaxy S23 audio test was possible in this environment. Original 46 asset files unchanged.
