---
name: pro-app-refinement
description: Improve an existing app through three evidence-driven design and implementation rounds, with an immutable baseline evaluation, independent critique, candidate selection, regression checks, and cleanup. Use when the user asks for a professional UX overhaul or iterative candidate evaluation; not for a trivial single fix.
---

# Professional app refinement

The goal is a measurably better app that users can actually operate, not a polished mockup or a large diff. Respect the user's latest intent and preserve valuable existing art, data, and capabilities without copying a reference UI when only its artwork was approved.

## Lock the evaluation before implementation

1. Locate and verify the actual checkout/version and authorized assets. Record a clean baseline commit, branch or exact source snapshot. Establish a reproducible build and test entry point; never hide a signing, access, or device limitation.
2. Have an independent evaluator write the fixed rubric and/or eval command *before* scoring any candidate. Include the user-critical journeys, art fidelity, functional responsiveness, UI hierarchy, accessibility, persistence/privacy, and existing invariant tests. Define hard gates and a deterministic tie-break. Record a hash; keep it outside candidate edit scope. Read [references/evaluation.md](references/evaluation.md) for a reusable scorecard structure.
3. Evaluate the baseline using the same untouched rubric or command, inputs, screen sizes and synthetic data that will evaluate every candidate. Save actual captures and results. A previous claim or mockup is not a baseline.

## Three rounds by default

Use the number of rounds requested; default to three. Run complementary or independent candidates in parallel when the user authorized delegation and it helps. Assign ownership of disjoint files or isolate competing changes in lightweight copies/worktrees. No agent may alter the locked evaluator, fixture, rubric, or hard gates. Do not discard shared user work.

- **Round 1 — design and implement:** identify the most important friction in the actual user journeys; produce a working candidate. Preserve original assets where required, remove unnecessary controls, refine hierarchy and real interactions. Test the candidate through the same entry points the user uses.
- **Round 2 — evidence-driven iteration:** compare the actual Round 1 result against the frozen baseline and rubric. Record concrete issues, severity, screenshots or failing journeys. Implement the highest-impact fixes and re-evaluate under the identical criteria.
- **Round 3 — refinement and selection:** use the accumulated insights to improve remaining issues without destabilizing core behavior. Re-evaluate all kept candidates with the frozen rubric if evidence is incomplete, then choose the best gate-passing candidate. Do not select a later round merely because it is newer; retain an earlier result or the baseline if it is genuinely better.

Use a real build, screen interactions, accessibility settings, representative data and actual output files where relevant. Distinguish native simulated rendering, an emulator, and a physical device. Document limitations honestly. For sensitive or medical apps, missing values stay missing; scores are not judgments, and unrelated game actions never mutate health data. Safeguard records and signing identity during updates; when a signing key is unavailable, do not tell the user to uninstall or promise an in-place update.

## Verification before reporting completion

Confirm all four, with evidence:

1. Baseline and winning candidate were both evaluated with the identical, untouched eval command or rubric.
2. Live workspace passes the final verification check after integrating the winner (or remains untouched if the user chose to stop).
3. Winning diff introduces no eval tampering or unintended regressions.
4. All competing sub-agents are closed and every lightweight sandbox copy (or copied Git worktree, after saving any kept commits) is cleanly removed so no orphan folders remain.

Review the winning diff, rerun the locked evaluation on the live workspace, and save only the winning source/artifacts/evidence needed for future work before removing owned temporary copies. Do not delete other users' or agents' workspaces. Publish externally only as authorized, verify exact result, and state any blocker rather than claiming a failed check passed. Prefer a concise result with concrete before/after outcomes, tested scope and caveats.
