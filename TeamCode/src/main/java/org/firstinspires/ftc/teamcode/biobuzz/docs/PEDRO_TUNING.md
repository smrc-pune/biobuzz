# Pedro tuning

How to tune the **drive** with Pedro Pathing, so the robot knows where it is and follows its
paths. Do it with a mentor: once on a new robot, then again after a big change to the wheels,
pods or weight. (Intake, feeder, launcher and cameras: `TUNING.md`. The flywheel: `PIDF_TUNING.md`.)

| You want to... | Go to |
| --- | --- |
| Tune the drive from the start | "The tuning steps" below, then the kit's checklist |
| Find out why the position is wrong, or "y looks flipped" | "The two odometry pods" at the end of this page |

## The tuning steps

Drive tuning follows our **Pedro tuning kit**, kept in its own repository:
**[smrc-pune/pedropathing → pedro-tuning-kit](https://github.com/smrc-pune/pedropathing/tree/main/pedro-tuning-kit)**. It has:

| Kit file | What it is |
| --- | --- |
| [`Tuning_Checklist.md`](https://github.com/smrc-pune/pedropathing/blob/main/pedro-tuning-kit/docs/pedro-tuning/Tuning_Checklist.md) (+ PDF) | **The steps.** Stages 0–5, a gate after each stage, a sign-off log. Print it |
| [`Pedro_Pathing_Constants_Explained.md`](https://github.com/smrc-pune/pedropathing/blob/main/pedro-tuning-kit/docs/pedro-tuning/Pedro_Pathing_Constants_Explained.md) (+ PDF) | Why each value in `Constants.java` matters; what to do when a test fails |
| [`tuning-checker/index.html`](https://github.com/smrc-pune/pedropathing/blob/main/pedro-tuning-kit/docs/pedro-tuning/tuning-checker/index.html) | Download it (GitHub shows its source; use **Download raw file**), open it in any browser, paste 2–3 Foresight runs: it checks, compares and averages them. Works offline |
| [Staged `Tuning.java`](https://github.com/smrc-pune/pedropathing/blob/main/pedro-tuning-kit/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/pedro/Tuning.java) | Replaces our `pedro/Tuning.java`. One part per stage, switched on as you go |

Our `pedro/Constants.java` and `pedro/Tuning.java` are filled in since the first calibration
(2026-12-05). **Position looks wrong, or "y flipped"?** Read "The two odometry pods" below first.

**Before Stage 0, once (a mentor; already done on our robot, except the kit's staged
`Tuning.java`):** give `Constants.java` its full structure, as in the
DecodeBot code: three config blocks with **exactly** these names, `drivetrainConfig`
(mecanum, motor names and directions from `HardwareNames`), `localizerConfig` (Pinpoint, name
`HardwareNames.PINPOINT`) and `foresightConfig`, and the factory `create(hardwareMap)`. The
kit's checklist needs those three names. Copy the kit's staged `Tuning.java` over ours (back
the old one up first: Stage 0 says how). Record both in `UPSTREAM.md`. From then on, only
VALUES change in `Constants.java`.

**Then work through the kit's checklist, top to bottom.** Do not start a stage until the
gate before it passes. If you change an earlier stage, redo every gate after it.

| Stage | What | Its gate (what good looks like) |
| --- | --- | --- |
| 0 | Before you start: battery, room, Pinpoint on an I2C port **other than 0**, sticker side up, pods in X and Y ports | All boxes ticked |
| 1 | Mecanum Procedure: each motor's direction → paste over `drivetrainConfig` | Sticks drive straight, strafe straight, turn in place; tape **FRONT** on the robot |
| 2 | Pinpoint Procedure: pod directions and offsets → paste over `localizerConfig` | Push FRONT → x up; push left → y up; offsets match a ruler; 48 in reads 48; spin test returns near 0 |
| 3 | Foresight Procedure (10 steps), run **2–3 times**, averaged in the tuning checker → paste over `foresightConfig` | Runs agree; no 0 or `NaN`; the checker's checks pass |
| 4 | Wire it in: `new Foresight(foresightConfig)` in `create()`, not `null` | Tests opens Hold and Line without "Algorithm is required" |
| 5 | Tests: Hold, Line, Curved, Interpolation | Holds its spot; 5 Line laps on the tape; smooth curve |

Fill in the kit's **sign-off log** as you pass each gate, and commit `pedro/Constants.java`
with the date. Keep `drivetrainConfig` reading the motor names and directions from
`HardwareNames` (the kit says this is fine) and put the directions Stage 1 found into
`HardwareNames.MOTOR_DRIVE_*_REVERSED`, so Pedro, Robot Check and Test: Parts all agree.

**Then check our side:** "DRIVE NOT SET UP" is gone, and **Test: Drive** drives
field-centric (`NEW_ROBOT_CHECKLIST.md`, step 7).

**Then record the home baseline:** run Field Checks 01–12 at home, and copy the values
Field Check 13 shows into the `BASELINE_` values in `FieldCheckConfig` with the date
(`BASELINE_FORWARD_DECEL` and `BASELINE_STRAFE_DECEL` are the same numbers as
`naturalForwardDeceleration` / `naturalStrafeDeceleration`). Re-record after every re-tune
or hardware change.

**A Field Check FAIL tells you which tuner to run:** 03–05 → the hardware first, then the
kit's Stage 2 (Pinpoint); 07 → use the measured deceleration for this event; 08–09 → the kit's Stage 3 (Foresight).

## The two odometry pods, and "y looks flipped"

Stand **behind** the robot, facing the same way it drives forward. Left and right below are yours.

| Pod | Its wheel rolls when the robot moves | Pinpoint port | Offset setting | Where to measure | + means | − means |
| --- | --- | --- | --- | --- | --- | --- |
| **Forward pod** | forward / back | **X** | `xPodOffset` | how far **sideways** from the robot's centre | left | right |
| **Sideways pod** | left / right | **Y** | `yPodOffset` | how far **forward or back** from the robot's centre | in front | behind |

**Do these in order. Stop at the first one that fails and fix it.** Use Pedro's Tests → **Pose
Test**, push the robot by hand, and restart the test before each check.

| # | Do this | Good | Not good? |
| --- | --- | --- | --- |
| 1 | Push forward, no turning | x goes up, y stays near 0 | y changes instead: the two pod cables are swapped. x goes down: flip `xPodDirection` |
| 2 | Push to its left, no turning | y goes up, x stays near 0 | y goes down: flip `yPodDirection` |
| 3 | Turn it half a turn on the spot | x and y end near 0 | An **offset** is wrong, often its + or −. Measure both pods with a ruler |

**The trap:** the Odometry Test says "yPod Direction: Flipped" when y is below 0 **after it has
turned**. A wrong offset does that too. If checks 1 and 2 are good and 3 is not, do not flip a
direction: fix the offset.

The directions and offsets are in `pedro/Constants.java`, `localizerConfig`. All the steps are in
the kit's checklist, **Stage 2**. If you change one, redo the gates of Stages 3 to 5.
