# BioBuzz – our robot code for FTC BIOBUZZ (2026–27)

The code for our *FIRST* Tech Challenge robot in the BIOBUZZ season. It is built on the
[FTC SDK 12.0](https://github.com/FIRST-Tech-Challenge/FtcRobotController) and the
[Pedro Pathing 3.0.2 Quickstart](https://github.com/Pedro-Pathing/Quickstart), and written so
that students who are new to Java can read it, change it and own it.

> **Status: `v0.3.19`, first tests on the robot.** The code is written for our robot, the goBILDA
> StarterBot with mecanum wheels, with the device names from our Driver Station configuration.
> Pedro's drive numbers from the first calibration are in `pedro/Constants.java`; the drive
> tests are next. **Test: Flywheel Speed** runs on the robot, and numbers changed in FTC Dashboard's
> Configuration panel are used at once. New in `v0.3`: two optional cameras (a USB webcam that
> corrects the robot's position from the CELL tags, and the HuskyLens for ball colours), both
> switched off until fitted ([camera guide](../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/biobuzz/docs/CAMERA_GUIDE.md)).
> The Field Checks are hidden from the Driver Station for now. `v0.3.1`: Pedro reads the drive
> motor names and directions from `HardwareNames`, so each is changed in one place. `v0.3.2`: the
> intake directions as checked on the robot. `v0.3.3`: one test per camera (Test: HIVE Camera,
> Test: Object Camera). `v0.3.4`: the webcam picture size is 640 x 480.
> `v0.3.5`: the latest Pedro Quickstart tuners (pod offsets measured automatically).
> `v0.3.6`: two tests renamed, Test: Flywheel and Test: Launch state machine.
> `v0.3.7`: flywheel PIDF guide (`PIDF_TUNING.md`), PIDF 1.30 / 0.13 / 0 / 13.0, launch speed 4500 RPM.
> `v0.3.8`: **Tuning: Flywheel PIDF** measures the flywheel and works out its PIDF numbers.
> `v0.3.9`: tests renamed **Test: Flywheel Speed** and **Test: Launch Sequence**; Test: Flywheel Speed
> times each spin-up and keeps every run in `spin_up.csv`.
> `v0.3.10`: new **Launch sequence guide** (`LAUNCH_SEQUENCE_GUIDE.md`): how a launch works, every
> launch number and how they work together; **Test: Launch Sequence** measures how far each POLLEN
> slows the flywheel (a `DROP` event in the match log).
> `v0.3.11`: the flywheel numbers tuned on the robot (launch speed 6000 RPM), and `MIN_FEED_RPM` 5750
> so the windmill no longer stops after every POLLEN.
> `v0.3.12`: how to test Autonomous step by step (`AUTO_GUIDE.md`), and what to expect on blocks.
> `v0.3.13`: every `FieldConfig` setting explained, and how Auto picks its start position (`AUTO_GUIDE.md`).
> `v0.3.14`: the latest Pedro Quickstart Foresight tuner (more braking trials, up to full power).
> `v0.3.15`: new launch speed (4400 RPM), start, launch spot and LOADING ZONE places from the field, and `AUTO_GUIDE.md` to match.
> `v0.3.16`: new guide for drive tuning and "y looks flipped" (`PEDRO_TUNING.md`); guide numbers are now examples.
> `v0.3.17`: four Autonomous routines, picked in INIT (`AUTO_GUIDE.md`, with pictures); operator's X (hold) = unjam. Not run on the robot yet.
> `v0.3.18`: HIVE camera set up for our Arducam (MJPEG pictures, lens numbers in `CameraConfig`, `CAMERA_GUIDE.md`). Still switched off, not run on the robot yet.
> `v0.3.19`: calibration numbers for the Arducam, and a laptop script that works them out from pictures (`tools/calibrate_camera.py`). Not checked on our camera yet; it is still switched off.
> Field places and most speeds are still first guesses, marked `TODO(BioBuzz)` in the code.

## Start here

| You are… | Open |
| --- | --- |
| New to the code | [The student guide](../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/biobuzz/README.md), then [Getting started](../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/biobuzz/docs/GETTING_STARTED.md) (install, build, deploy) |
| Setting up a newly built robot | [New robot checklist](../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/biobuzz/docs/NEW_ROBOT_CHECKLIST.md): 14 steps from the wiring list to match-ready |
| Tuning the drive | [Pedro tuning](../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/biobuzz/docs/PEDRO_TUNING.md) and our [Pedro tuning kit](https://github.com/smrc-pune/pedropathing/tree/main/pedro-tuning-kit) |
| Learning to change code | [First changes](../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/biobuzz/docs/FIRST_CHANGES.md) (five small exercises), [How to add a mechanism](../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/biobuzz/docs/HOW_TO_ADD_A_MECHANISM.md) |
| On the drive team | [Controls](../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/biobuzz/docs/CONTROLS.md) (print it), [Match day](../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/biobuzz/docs/MATCH_DAY.md) |
| Chasing a problem | [Debugging](../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/biobuzz/docs/DEBUGGING.md), [Match logs](../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/biobuzz/docs/MATCH_LOGS.md) |
| A mentor, or curious about the design | [HLD](../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/biobuzz/docs/HLD.md) (big picture), [LLD](../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/biobuzz/docs/LLD.md) (every class), [Requirements](../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/biobuzz/docs/BioBuzz-Requirements.md) |

Every guide is in [`biobuzz/docs/`](../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/biobuzz/docs);
the student guide's section 12 lists them all.

## Where things are

```
TeamCode/src/main/java/org/firstinspires/ftc/teamcode/
  biobuzz/          OUR CODE: everything we write is in here
    README.md         the student guide: start here
    docs/             the guides
    teleop/  auto/    the match OpModes: BioBuzz TeleOp, BioBuzz Auto
    subsystems/       intake, shooter, vision: what OpModes ask the robot to do
    mechanisms/       one class per group of motors and servos
    configurations/   every number and device name (tuned live in FTC Dashboard)
    testing/  fieldchecks/   test OpModes and the Field Checks
  pedro/            Pedro Pathing's Quickstart files: drive constants and tuners
tools/plot_match.py graphs a match log on a laptop
tools/calibrate_camera.py works out the webcam's lens numbers on a laptop
UPSTREAM.md         every change we made to a file we did not write, and the merge log
```

Everything outside `biobuzz/` comes from the FTC SDK or the Pedro Quickstart. We keep those
files as they come, so updates merge cleanly. The SDK's own README is
[`README.md`](../README.md) at the top of the repository.

## How we work

- **`master` is the students' version.** It always builds, and it is what runs on the robot
  at practice.
- **One branch per task** (`maya-intake-power`), then a **pull request** to `master`. A mentor
  reviews it. Nobody commits to `master` directly.
- **`biobuzz-dev`** is where mentors build bigger changes. They reach `master` in tested
  batches, tagged as releases (`v0.1`, `v0.2`, ...).
- **Every code change updates the guides in the same commit**, so the docs never fall behind.
- Practice uses `master`. If you deploy anything else to try it, deploy `master` again before
  you hand the robot back.

## Build and deploy

```
git clone https://github.com/smrc-pune/biobuzz
```

Open the folder in Android Studio, wait for Gradle sync, then **Build → Make Project**.
Connect to the Control Hub and press **Run**. The full steps are
in [Getting started](../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/biobuzz/docs/GETTING_STARTED.md).
For a competition, use a release build: the student guide, section 13.

## Built on

- [FTC SDK](https://github.com/FIRST-Tech-Challenge/FtcRobotController) by *FIRST*
- [Pedro Pathing Quickstart](https://github.com/Pedro-Pathing/Quickstart) (path following)
- [FTC Dashboard](https://github.com/acmerobotics/ftc-dashboard) (live telemetry, tuning, field view)
- Our [Pedro tuning kit](https://github.com/smrc-pune/pedropathing/tree/main/pedro-tuning-kit)

The SDK's license is in [`LICENSE`](../LICENSE).
