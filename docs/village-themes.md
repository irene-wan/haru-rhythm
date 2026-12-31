# Three village skins (3.1)

The user approved three independent art directions from the five design explorations:
- A · 찻집의 하루: warm little tea shop, indigo curtain, quiet garden path.
- C · 물빛 골목: a canal-side lane in blue and amber.
- D · 손바닥 마을: compact 3/4-view island settlement.

The style gate is a crisp, quiet game-art surface, not faux paper texture, a photo, or a flat screenshot of the interface. Each theme has original art based on its corresponding approved concept, with an unoccupied background plate and independent transparent props. No proprietary game files are reused. The existing Brush Tail actor is shared across all themes; its authored cels stay independent of the landscape.

Each theme uses one shared local village progression ledger, not three separate diaries. Theme choices are display preferences only. Unlocked stages and purchased permanent decorations are preserved when changing theme; a theme does not alter record values, rewards, reminders, report data, or missing-data semantics. Stage assets appear only when the existing stage threshold is met. All decorative purchases use the existing fixed-price, non-decaying rules.

## Asset and composition contract

Assets live below `app/src/main/assets/villages/{a,c,d}/`.
- `scene.png` or `scene.webp`: portrait game background without a cat, buttons, or labels.
- `stage2` through `stage7`: separate transparent growth elements.
- `flowerbed`, `lantern`, `bench`: independently layered owned decorations.
- `scene.json`: normalized geometry, cat travel range and ground pivot, stage/decoration positions and widths.

The scene is rendered at a consistent aspect ratio and the actor travels a validated dry path. Props and character are drawn in ground-depth order. Android native controls, accessibility and reduced-motion handling are not baked into the art; the scene is optional enjoyment, not a gate to quick records. No clinical value enters the scene renderer.

## Review

Inspect the first and final village stages of all three themes at phone size; confirm each stage visibly grows while the background remains coherent. Verify theme switches preserve records/ledger, accessibility, reminder entry, and reduced motion. Do not represent Android emulator verification as a Galaxy S23 physical-device test.
