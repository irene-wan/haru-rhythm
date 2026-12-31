# Game art pipeline: painted character, native Android world

## What we actually verified

| Reference | Publicly documented technique | Transfer into Haru Rhythm |
|---|---|---|
| [Cats & Soup / Unity Korea creator interview](https://www.youtube.com/watch?v=LIG_J_RXQcM) | Unity and cartoon shader rendering | A fixed game-world camera, muted hand-drawn look and small, readable moving silhouettes |
| [Creator interview / Inven](https://www.inven.co.kr/webzine/news/?news=273343) | Creator describes designing motion/angles for a fixed viewpoint and changing the base cat body proportions, skeleton and tail | Keep the same viewpoint, proportions and tail shape through every clip; place the ground contact independently of the painted frame |
| [NEOWIZ animator recruiting description](https://www.linkedin.com/jobs/view/4446073460/) | Cat/animal 3D motion and cutscene work for the original game and spin-off | Actions need their own posing and timing; Java paths with mechanically rotated limbs were replaced for the selected character |
| [Spiritfarer animation team interview / Toon Boom](https://www.toonboom.com/thunder-lotus-games-on-animating-the-afterlife-in-spiritfarer) | Hand-drawn animation in Harmony, sprites packed into sheets for Unity, authored transitions, interruptible gameplay | Paint the same chosen character in coherent poses, pack frames in an atlas, play clips with state/ground pivot, keep clinical actions responsive |
| [Three.js game documentation](https://threejs.org/manual/pages/game.html) | Three.js is a rendering library, not a complete game engine | No verified evidence that Cats & Soup uses Three.js; not necessary for a native Android diary |

The exact proprietary rig, shader implementation, animation frame count, asset tooling and renderer version of Cats & Soup are not established by these sources. Its images, meshes, sprite sheets, code and UI are not part of this project.

## Production architecture

Haru Rhythm uses Android native UI and Android Canvas rather than Unity or Three.js. The art technique is the frame-based approach: an original reference-conditioned, user-selected hand-drawn cat ("꼬리붓"), consistently painted into cells, with game-world animation separated from the clinical data. The scene follows a fixed illustrative camera. Character contact shadows are separate from the art. Movement and animation are time-based, not tied to diary scores. The source art and runtime atlas contain no personal health data.

The native implementation deliberately retains direct notification actions, existing app storage and accessibility, avoiding the additional engine bridge and larger runtime that a migration would entail. A 3D-engine rewrite would require a new modeled and rigged character and new Android lifecycle/integration testing; it is not necessary to reproduce this 2D animation technique.

The art review targets small-phone readability, silhouette consistency, coherent anatomy throughout a gait, ground contact and clear transitions. Movement is optional (reduced motion, TalkBack, or backgrounded app); there is no obligation to play. Medication, daily records, and reports remain independent of the scene.
