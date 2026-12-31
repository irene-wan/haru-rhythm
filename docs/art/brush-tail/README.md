# 꼬리붓 (selected B)
Original artwork based on the selected visual proposal `concept-b.png`. The art does not reuse sprites, screenshots or characters from another game.

Three reference-guided sprite sheets were generated: the eight right-facing walk cels, standing/sniffing/sleeping/sitting cels, and matching open-eye/blink portraits. Production crops maintain feline anatomy, preserve the ear cap and brush-like dark tail tip, and contain no drawn ground, text, scenery or drop shadow. Each walk cel retains its original scale and side-view framing, and each lowest visible paw/contact is aligned to the fixed ground line. The smaller portrait is not an alternate mascot.

Runtime contract: [atlas metadata](../../../app/src/main/assets/cats/brush_tail.json). 256 px cel, 4 columns by 3 rows, anchor (128, 228), right-facing. Idle zero, walk 1–8, sniff 9, curled sleep 10, sit 11. All foreground pixels are RGBA, transparent around each drawing. The separate 2-cel portrait animation uses 256 px cels (open, blink).

`atlas-review.png` is a review-only contact sheet over representative village colours; the runtime atlas is fully transparent. The exact original proposal remains in this folder for design continuity.
