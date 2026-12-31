# 하루리듬 숲마을: native 2D animation

The previous photo-like image illustrations were removed from the active build after user feedback. The v3 character and scene are newly drawn original vector/Canvas code rather than pre-rendered AI art. The previous writing cat/forepaw rig was removed from the active build in response to feedback; the new villagers are tiny natural four-legged cats, not bipedal humanlike characters. The visual style uses flat cream, muted greens, dusty accents and cocoa linework. No proprietary game textures, sprites, model files or other extracted assets are used.

The studio's published [Unity Korea interview](https://www.youtube.com/watch?v=LIG_J_RXQcM) describes using Unity shaders for cartoon rendering. The [Apple developer feature](https://apps.apple.com/kr/iphone/story/id1590454871?l=en-GB) describes cats informed by real breeds and the pleasure of observing the animated cats. Their exact internal animation rig is not public; this app independently implements layered native Android Canvas paths, independently animated tail/limbs/face and a lifecycle-aware view. See [Unity's 2D animation guide](https://learn.unity.com/article/how-to-animate-2d-characters) and [Android Canvas](https://developer.android.com/reference/android/graphics/Canvas) for general technique references. The genre inspiration is not a reproduction of the original game.

## Display lettering and design skills

The display face is [Gaegu Bold](https://github.com/google/fonts/tree/main/ofl/gaegu), redistributed with the SIL Open Font License in `app/src/main/assets/fonts/`. Use only for short game-world headings; precise instructions, choices, medical data and actions retain the highly legible native system body face.

For this redesign we downloaded the public [frontend-design](https://github.com/anthropics/skills/tree/main/skills/frontend-design) and [Impeccable](https://github.com/pbakaus/impeccable/tree/main/.agents/skills/impeccable) skill packages into an isolated design-review workspace, read and applied their typography, native accessibility, craft-floor, critique and motion guidance. No unreviewed install hooks or external code are part of the app.
