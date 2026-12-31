# 하루리듬 숲마을: native 2D animation

The previous photo-like image illustrations were removed from the active build after user feedback. The v3 character and scene are newly drawn original vector/Canvas code rather than pre-rendered AI art. The previous writing cat/forepaw rig was removed from the active build in response to feedback; the new villagers are tiny natural four-legged cats, not bipedal humanlike characters. The v3.0.1 release replaces those path-drawn character graphics with the user-selected B concept, 꼬리붓, and original painted sprite atlases. The visual style uses flat cream, muted greens, dusty accents and cocoa linework. No proprietary game textures, sprites, model files or other extracted assets are used.

The studio's published [Unity Korea interview](https://www.youtube.com/watch?v=LIG_J_RXQcM) describes using Unity shaders for cartoon rendering. The [Apple developer feature](https://apps.apple.com/kr/iphone/story/id1590454871?l=en-GB) describes cats informed by real breeds and the pleasure of observing the animated cats. Their exact internal animation rig is not public. The v3.0.1 character uses painted, whole-body frame cels, normalized anchors and a lifecycle-aware native Android scene; it does not warp limbs. See the [game art pipeline](game-art-pipeline.md) for the documented references and architecture. See [Unity's 2D animation guide](https://learn.unity.com/article/how-to-animate-2d-characters) and [Android Canvas](https://developer.android.com/reference/android/graphics/Canvas) for general technique references. The genre inspiration is not a reproduction of the original game.

## Display lettering and design skills

The display face is [Gaegu Bold](https://github.com/google/fonts/tree/main/ofl/gaegu), redistributed with the SIL Open Font License in `app/src/main/assets/fonts/`. Use only for short game-world headings; precise instructions, choices, medical data and actions retain the highly legible native system body face.

For this redesign we downloaded the public [frontend-design](https://github.com/anthropics/skills/tree/main/skills/frontend-design) and [Impeccable](https://github.com/pbakaus/impeccable/tree/main/.agents/skills/impeccable) skill packages into an isolated design-review workspace, read and applied their typography, native accessibility, craft-floor, critique and motion guidance. No unreviewed install hooks or external code are part of the app.

### Preview 3.2.1: unchanged report lettering, smaller install

Only the fixed report heading uses the Gaegu display face. The app bundles
`HaruJournalHeadings-Bold.ttf`, a renamed SIL OFL 1.1 subset of Gaegu Bold
(Copyright 2018 The Gaegu Project Authors). All codepoints present in the
source font and used by built-in Android source strings, plus ASCII/Latin-1,
Korean jamo and common punctuation, are retained with their original outlines
and metrics. The title is not rendered from a screenshot. User-entered notes,
medical values and body text still use Android system fonts. The source font
is recoverable from commit `997671a2ae5e0aae2890d70a8507f765c7988991`
and the existing full license is included as `Gaegu-OFL.txt`. Reproduce the
subset with the command and verified source SHA in `tools/subset-report-font.py`.
