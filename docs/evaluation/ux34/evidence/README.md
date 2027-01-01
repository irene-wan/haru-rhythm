# Post-save touch targets: actual native view

All three images show the same fixed 360×780dp scenario, 2× density, after entering 2/4/3 and waiting nine seconds. Each PNG below is a **lossless crop** of the same top-right rectangle [x=460..719, y=0..244] of the 720×1560 native capture. No simulation/design overlay or recorded clinical values are shown in the image. Crops preserve scale and allow a direct trace to the original SHA-256.

| Stage | Visible controls in this exact rectangle | Full source PNG SHA-256 |
|---|---|---|
| 3.3 | ![Guide only; no persistent growth receipt.](baseline.png) Guide only; no persistent growth receipt. | `e3a9b317109ae4a208e2d98bd60044987a1f948e7e6927c81940cd8c5a4c1f44` |
| Round 1 | ![Guide and receipt collapsed to one physical pixel each.](round1.png) Guide and receipt collapsed to one physical pixel each. | `25b12d10eb2d4042bc99d9e3a77ce08eec2c2547516dea9533f80fd139e02af9` |
| Corrected round 2 | ![Both guide and receipt plainly visible; root-dispatched taps open both dialogs.](round2.png) Both guide and receipt plainly visible; root-dispatched taps open both dialogs. | `e027f472a44a8a596ea6e9f5ab44a8e864b1daab08259dcae9dc9cd4da01c451` |
