# UPSTREAM – our changes to Quickstart files, and the merge log

This repository is the [Pedro Pathing Quickstart](https://github.com/Pedro-Pathing/Quickstart)
plus our team code in `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/biobuzz/`.
Quickstart files are never moved, renamed or deleted. Every change we make to a
Quickstart-owned file is listed here, so a Quickstart merge is easy to check.
How to merge: `TeamCode/.../biobuzz/docs/UPDATING_PEDRO.md`.

Git remote for the Quickstart: **`pedro`** → `https://github.com/Pedro-Pathing/Quickstart.git`.

## Changes to Quickstart-owned files

| File | What changed | Why |
| --- | --- | --- |
| `build.dependencies.gradle` | One block at the end, `// ---- BioBuzz additions ----`: the `https://repo.dairy.foundation/releases/` repository and `com.acmerobotics.slothboard:dashboard:0.3.2+0.6.0` | FTC Dashboard (telemetry, live config, field view). The Sloth build of it: Pedro `tuning` brings in Sloth 0.3.2, which loads TeamCode a second time, so the plain `com.acmerobotics.dashboard` edited Config values no OpMode read (found 2026-12-07). On a Quickstart merge that changes Pedro's Sloth version, pick the Slothboard built for it |
| `.gitignore` | One block at the end, `# ---- BioBuzz additions ----`: `BIOBUZZ_Competition_Manual_*.pdf` | The game manual is downloaded from FIRST, not committed |
| `.github/README.md` | New file (the Quickstart has none). GitHub shows it at the top of the repository page in place of the SDK's `README.md` | Our own front page, without editing the SDK's `README.md` (FIRST rewrites it every SDK release, so edits would conflict). Update its **Status** line at each release |
| `TeamCode/src/main/assets/images/field-biobuzz.png` | New file (the Quickstart has no `assets/images/`) | BioBuzz field picture for the Dashboard field view |
| `TeamCode/src/main/res/xml/teamwebcamcalibrations.xml` | One `<Camera>` entry at the end, for the Arducam OV9281 (a starting guess, not measured) | The SDK has no lens numbers for our webcam |
| `TeamCode/.../pedro/Constants.java`, `Tuning.java` | **Filled in 2026-12-05** (first calibration, `3df789f`; build fixed in `0198d36`): `Constants.java` has `drivetrainConfig`, `localizerConfig`, `foresightConfig` and `create()`, which builds the Follower; `Tuning.java` lists the Mecanum, Pinpoint and Foresight tuners and the Tests | Drive tuning. Since 2026-12-08 `Constants.java` reads the drive motor names, their directions (`MOTOR_DRIVE_..._REVERSED`) and the Pinpoint name from `biobuzz/configurations/HardwareNames` (an import; `HardwareNames.direction(reversed)` turns a flag into a direction): the only place a Quickstart file depends on team code. When merging a new Quickstart `Constants.java`, keep those lines |

No toolchain workaround (for example an Android Gradle Plugin downgrade in `build.gradle`) is committed.

## Merge log

| Date | Quickstart commit | Result | Tests |
| --- | --- | --- | --- |
| (start) | `b75637b` (Merge pull request #120, fix-tests-ignore-distance) | Base of this repository | – |
| 2026-10-24 | `9dc8978` (Merge pull request #112, foresight-tuner-safety) | Pedro `revhub` and `core` 3.0.1 → 3.0.2; `ForesightTuner` stops on NaN results and runaways, and its braking steps no longer push back after stopping. One conflict, in `build.dependencies.gradle` (end of file): kept our BioBuzz block. No team code changed: the 3.0.2 API only adds methods (checked with `javap`), and `PinpointLocalizer` still keeps its driver private | Debug build passes. Robot tests NOT run yet: the drive is not tuned and there is no Field Check baseline. Run the kit's Stage 5 tests and Field Checks 01–09 after tuning |
| 2026-11-16 | `4f33ef5` (Bump AutoTune version) | Pedro `tuning` 1.0.1 → 1.0.3 (the library behind the Tuning OpModes); `revhub` stays 3.0.2. No conflicts, no team code changed | Debug build passes. Robot tests wait for drive tuning, as for the 2026-10-24 merge |
| 2026-12-13 | `369b4dc` (Merge pull request #153, fix/tuners) | Tuner fixes only; Pedro `revhub` 3.0.2 and `tuning` 1.0.3 unchanged. New `pedro/procedures/AutoOffsets.java`: the Pinpoint (and other) tuners can now measure pod offsets by spinning the robot themselves, and the offset maths no longer assumes an exact 180° turn. The odometry test spots swapped pods; the Foresight tuner has more safety checks; heading alpha lowered to 12. No conflicts: only `pedro/procedures/` changed, not our `Constants.java` or `Tuning.java`. No team code changed | Debug build passes (`compileDebugJavaWithJavac`). Robot tests NOT run. Our pod offsets (-8.5 / -3.0 in) came from the old tuner: re-run the Pinpoint offsets step once to confirm them |
| 2026-12-23 | `d06a187` (Merge pull request #161, patch-1) | `ForesightTuner` braking steps only: forward braking 10 trials (was 5) at power 0.35–1.0 (was 0.3–0.7); strafe braking 10 trials at 0.4–1.0 (was 0.3–1.0); the stop on a trial that braked under 0.5 in is removed, so a localizer that does not update is no longer caught: check the results. Pedro libraries unchanged. No conflicts, no team code changed; our Foresight numbers in `Constants.java` unchanged | Debug build passes (`compileDebugJavaWithJavac`). Robot tests NOT run. Forward braking now runs up to full power: give it more open field |
