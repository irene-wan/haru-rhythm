# Fixed evaluation scorecard

Adapt the criteria to the requested app before evaluating anything. Use explicit score anchors and hard gates; do not change the rubric, weights, inputs or scoring conditions between baseline and candidates. Hash the rubric and record the test runner's exact invocation. If a test itself has a reproducible harness defect, report it; do not quietly weaken it. Maintain independent untouched invariant checks alongside feature tests for intentionally changed UI.

Recommended structure:
- User intent/art fidelity (what is explicitly preserved or changed).
- Primary flows, measured actions and completion results, including cancellation, correction and errors.
- Visual composition at actual phone/device sizes, type/contrast hierarchy and motion.
- Responsive interaction/friction (actual tap, keyboard, navigation, gesture, latency or animation).
- Accessibility (small screen, enlarged text, focus/labels and reduced motion).
- Data integrity, privacy, offline behavior, migration and safety.
- Output correctness (e.g., a generated report or PDF rather than a mockup).
- Build/regression, target-device evidence and operational limits.

Define each criterion as pass/fail/unknown or a bounded anchored scale, with evidence required. Unknown is not pass. Record a baseline evidence table and one table per candidate, score all using the same criteria, and require no baseline hard-gate regressions. When a candidate fails, write the narrow observable correction before the next round. Choose the highest verified score among gate-passing candidates; ties prefer lower regression risk and simpler user experience. If nobody qualifies, leave the baseline intact and explain what is blocking completion.
