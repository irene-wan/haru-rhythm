# Waterway companion — 3.2.3

The 3.2.2 Waterway Classic source is the baseline. Existing painted village, cat atlas, portrait, and medical diary/reminder/report files are retained. Tea and island remain unreachable. This is a native game interaction layer rather than a new generated illustration or an alternate app.

## Game loop
- The new cat control offers three free virtual foods, gentle petting and yarn rolling. Repeat interactions are always available. Affection reflects distinct experiences and short authored combinations; it never falls, consumes medication records, awards higher mood scores, or requires a daily streak.
- Three distinct memories open resting together; tasting all foods reveals a fixed favorite (salmon). Three short postcards record specific combinations, revisitable in a native sheet. There are four persistent bond labels. This is intentionally a small set of authored content, not an endless economy.
- Only the separate `waterlane_companion` preferences store the companion state. No network, billing, advertisements, alarms, or health-data sharing are added.
- A food saucer and yarn are positioned on the existing walkable graph. The cat notices, approaches, lowers its head, eats with different cadences or nudges/follows the ball, then rises; touch greeting and slow-blink/nuzzle, seated and resting poses, and natural wandering reuse existing atlas ink. Animation is paced by display frames and pauses offscreen; reduced-motion uses immediate static feedback.

## Acceptance
The unchanged baseline unit suite is 77/77 with native graphics capture enabled. New tests use the actual native scene and care sheet (including 320dp / 160% font), path contact, food-specific drawing, tap feedback, persistence, and isolation from diary/leaf state. No existing evaluation assertion was removed. Signed release package remains `com.harurhythm.app.next`, version code 14. Actual Galaxy S23 hardware remains a separate verification target.
