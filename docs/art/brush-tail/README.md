# 꼬리붓 · animation model B

[Selected model](concept-b.png). The front ear is apricot, the far ear and brush-shaped tail tip are brown. A long back and small head distinguish this particular cat from a round mascot. No original game resources are used.

## Production sheets

The painting sheet is 4 × 3 **384-pixel** cels. It was repacked from the original full-resolution production drawings, not enlarged from the old 256-pixel atlas. All actions use a 256-unit logical frame, body pivot x=128 and paw plane y=228. Mirroring, zoom and replacement of the source cell never change this origin. The old [256px registration sheet](registration-master-256.png) is documentation only, outside APK assets.

* 0, 1–8, 9–11: stand; eight key gait drawings; nose down, curled sleep, sit.
* 12, 16: [visitor greeting](greeting.svg), matching the three-quarter raised-paw pose on the original B model; then a slow blink of the same two eyes. 512px sources.
* 13–15 and 17–19: [model-sheet breakdowns](breakdowns.svg) between standing and sitting, sitting and sleeping, and between looking forward and smelling the ground. 384px sources. Intentional flat fills, no paper texture.
* The existing portrait keeps its two 256px images, open and blinking. [Packaged atlas contract](../../../app/src/main/assets/cats/brush_tail.json).

The game steers in world coordinates; a separate clock handles the reaction currently being played. Distance, **not elapsed time**, advances the eight walking keys. At the distance halfway between keys the previous and next painted toe positions guide the distal leg; the maximum displacement is bounded. Ears, head, ribcage, load shift and tail tip use different local weights on one painted silhouette. A 24 × 24 deformation grid is rendered with Android's native Canvas; the renderer never translates the entire cat to simulate walking. Reduced motion reads as a single reaction pose, never an ongoing loop.

For light-weight reproducibility the clean sources are SVG. Export the greeting at 512×512 and the breakdown page at 2304×384; compress WebP at quality 95 including full alpha. For the blink, only the two open-eye outlines are replaced, with two smile lines in the same 3/4 head registration. Android will never load the original concept file or the old atlas in the app.

BrushTailActingTest asserts foot-plane registration on native Android raster output, frame identity/distance, zero inverted mesh triangles and stable reduced motion across all six actions. Set HARU_CAPTURE_DIR and HARU_CAT_REEL=1 to write a native pose contact sheet and a real-clock sequence of 120 actor frames to that folder (20 fps). Home interaction and camera are separately exercised in the village runtime tests.
