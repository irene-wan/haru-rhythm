# Interactive village (3.2)

After testing 3.1 on a Galaxy S23, the user reported that the approved close-up designs and the actual village differed considerably, touching the village felt unresponsive, and the character's movement was rudimentary. This change focuses on the playable world and its camera, not on adding more wallpaper illustrations.

The image-generation service reached the user's generation limit during this iteration. The existing clean backgrounds and layered prop art are retained; the camera, actor scale, and placements are authored closer to the approved crop, but the backgrounds are not identical to the approved mockups. A separate follow-up is reserved for faithful reference-conditioned artwork after the limit resets.

## World interaction

- Close framing by default: inhabit the scene instead of observing a tiny distant character. The player can reposition the camera, zoom and return to an overview.
- The world has authored dry-ground nodes and edges in each theme's normalized scene coordinates. Routing moves between those nodes rather than moving through buildings or over water. A route is interruptible: the next meaningful tap can change the destination.
- The cat's movement and gait phase follow elapsed time and distance, not screen refresh count. A stationary action is not a walking loop.
- Tapping the cat or an unlocked facility produces visible feedback; a facility is approachable on its actual path and the character performs a corresponding friendly action. Tapping suitable ground moves the character toward it. Clinical recording is never triggered by casual taps, visits or movement.

## Native UI and data

The home and quick record surfaces keep direct explicit native actions for medication and daily scores. Game actions are decorative and optional. The same diary, theme preference, growth ledger, and reminders persist across an upgrade. No interaction grants extra leaves or writes health data; the original record-based progress policy stays unchanged. Movement is paused in the background, and reduced-motion settings and assistive navigation are respected.

## Assets and camera

The `game` section of each `assets/villages/{a,c,d}/scene.json` contains:
- `camera`, `start`, `nodes` and `targets`, in normalized artwork coordinates.
- `links` describe a connected traversable graph. Stage-locked paths cannot be taken before their stage.
- The camera and actor's authored footprint are calibrated independently for each world.

Test actual tap entry points, target changes while walking, arrival behavior, camera pan/zoom, stage-gated navigation, theme switching, reduced motion, and no change to real diary or growth data. Compare native screenshots and gameplay animation to approved concepts; distinguish geometry and interaction improvements from unchanged artwork.
