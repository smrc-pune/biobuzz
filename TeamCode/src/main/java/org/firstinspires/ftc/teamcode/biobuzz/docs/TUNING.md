# Tuning

Two kinds of tuning: **drive tuning** with Pedro Pathing's own tuners (once, then after big
changes), and **mechanism tuning** live in the Dashboard.

## Start here: the first numbers

A new robot needs only these numbers, in this order. **Everything else already has a sensible
starting value: leave it until a guide or a mentor asks you to change it.** Type each good value
into its file and commit it (see "Mechanism tuning" below).

| # | Number | File (`configurations/`) | How | Good when |
| --- | --- | --- | --- | --- |
| 1 | Every device name, and each motor's and continuous servo's `..._REVERSED` | `HardwareNames` | Names exactly as in the Robot Controller configuration. Then **Test: Parts**, one device at a time (`NEW_ROBOT_CHECKLIST.md`, steps 1–4). These are `final`: change the file and deploy, not the Dashboard | No device MISSING; stick up moves each mechanism "forward" |
| 2 | `COLLECT_POWER`, `REVERSE_POWER`, `SIDE_COLLECT_POWER`, `SIDE_REVERSE_POWER` | `IntakeConfig` | **Test: Intake** | Pulls a ball in every time without jamming, also from the front corners; spits it out |
| 3 | `FEED_POWER` | `FeederConfig` | **Test: Feeder** (hold A) | The windmill turns the right way and pushes each ball fully toward the flywheel |
| 3b | `HOLD_BACK_POWER` | `FeederConfig` | **Test: Feeder** (hold X), pushing 4 balls in by hand. If it jams even at the lowest power that turns the windmill, set `HOLD_BACK_ON` = false | No ball reaches the flywheel (also not carried around the other side), all 4 fit, nothing jams |
| 4 | `LAUNCH_SPOT_X_IN`, `LAUNCH_SPOT_Y_IN` | `FieldConfig` | Pick a spot with a clear view of the HIVE and measure it (`AUTO_GUIDE.md`, "Measuring a pose") | You can put the robot back on it every time (mark it with tape) |
| 5 | `LAUNCH_RPM`, then `FEED_TOTAL_MS` | `LauncherConfig` | **Test: Launch Sequence**, robot on the launch spot facing the CELL. Short: +100; long: −100 (move `MIN_FEED_RPM` with it). Then `FEED_TOTAL_MS`: just long enough to empty a full hopper. First a mentor makes the flywheel reach its speed (`SPEED_F`, `SPEED_P` in **Tuning: Flywheel PIDF**, `PIDF_TUNING.md`) | All 4 balls land in the CELL |
| 6 | Only for the cameras you fit: the webcam's `WEBCAM_*` numbers and `WEBCAM_CALIBRATED`; the HuskyLens's `RED_NECTAR_ID`, `BLUE_NECTAR_ID`, `POLLEN_ID` | `CameraConfig` | `CAMERA_GUIDE.md`, then **Test: HIVE Camera** / **Test: Object Camera** | "On the field" within 2 in of the real spot; each ball colour seen as itself |
| 7 | `START_NEAR_GARDEN_*`, `START_MIDDLE_*` | `FieldConfig` | Measure where the robot is placed for Auto | The robot is placed exactly there before every Auto |
| 8 | `START`, `START_DELAY_S` | `AutoConfig` | **Every match**, agreed with our alliance partner | The INIT screen shows the plan you agreed |

Move the launch spot (4)? Then tune `LAUNCH_RPM` (5) again.

## Drive tuning (Pedro Pathing)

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

### The two odometry pods, and "y looks flipped"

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

## Mechanism tuning (live in the Dashboard)

Open http://192.168.43.1:8080/dash → Configuration. Run the mechanism's test OpMode and change
numbers while it runs. **Then type the good values into the config file, and commit them to
git with the date and the field type** (for example "launch speed, home field, 2026-11-02").

| What | Test OpMode | Numbers | Good |
| --- | --- | --- | --- |
| Intake power | Test: Intake | `IntakeConfig.COLLECT_POWER`, `REVERSE_POWER`, `SIDE_COLLECT_POWER`, `SIDE_REVERSE_POWER` | Pulls a ball in reliably, without jamming |
| Feeder power | Test: Feeder | `FeederConfig.FEED_POWER`, `UNJAM_POWER`, `HOLD_BACK_POWER` | Feed pushes each ball fully toward the flywheel; unjam frees a stuck ball; hold back keeps every ball off the flywheel |
| Flywheel speed control | Tuning: Flywheel PIDF, then Test: Flywheel Speed (Graph view: `launcher_rpm`, `launcher_target_rpm`) | X measures the top speed and the full-power time to `LAUNCH_RPM`, and shows `LauncherConfig.SPEED_F` and a starting `SPEED_P` (I = 0); then in Test: Flywheel Speed raise `SPEED_P` (the TrialBot needed 30); check `TICKS_PER_REV` (step by step: `PIDF_TUNING.md`) | Reaches the target within 1 s ("Spin-up time" in Test: Flywheel Speed), little overshoot ("Top RPM"), recovers quickly after a ball |
| Launch speed | Test: Launch Sequence, robot on our launch spot (`FieldConfig.LAUNCH_SPOT`) facing the CELL. Short: raise it 100 at a time; long: lower it | `LauncherConfig.LAUNCH_RPM` | All 4 balls land in the CELL from the launch spot |
| Launch timing | Test: Launch Sequence | `FEED_TOTAL_MS`, `MIN_FEED_RPM`, `SPIN_UP_TIMEOUT_MS` | A full hopper (4 balls) empties, none short, the windmill stops soon after the last ball (how the numbers work together: `LAUNCH_SEQUENCE_GUIDE.md`) |
| Aim | BioBuzz TeleOp, hold RB | `DriveConfig.AIM_P`, `AIM_D`; `LauncherConfig.AIM_OFFSET_DEG` | Turns to face the CELL quickly, without wobbling |
| HIVE camera (webcam) | Test: HIVE Camera, then Field Check 12 | `CameraConfig` (`WEBCAM_*`, `CELL_FRAME_MIRRORED`), `FieldConfig` (`CELL_*`), the calibration file | See `CAMERA_GUIDE.md` |
| Object camera (HuskyLens) | Test: Object Camera, then Field Check 12 | `CameraConfig` (learned colour ids) | See `CAMERA_GUIDE.md` |
| Camera position fix | BioBuzz TeleOp with `TelemetryConfig.HIVE_CAMERA` on ("Camera fix" line), then the match log's `POSE_FIX` / `POSE_FIX_REFUSED` events | `CameraConfig.FIX_*` (start strict; loosen one at a time only when the log shows good fixes being refused) | Fixes happen when stopped near the launch spot, each a few inches or less; no `jump too big` refusals in normal play |
