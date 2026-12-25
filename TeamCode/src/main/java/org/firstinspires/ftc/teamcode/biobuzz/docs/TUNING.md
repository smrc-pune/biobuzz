# Tuning

Two kinds of tuning: **drive tuning** with Pedro Pathing's own tuners (once, then after big
changes: `PEDRO_TUNING.md`), and **mechanism tuning** live in the Dashboard (this guide).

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
| 7 | `AUDIENCE_WALL_START_*`, `DRIVER_WALL_START_*` | `FieldConfig` | Measure where the robot is placed for Auto | The robot is placed exactly there before every Auto |
| 8 | `START`, `START_DELAY_S` | `AutoConfig` | **Every match**, agreed with our alliance partner | The INIT screen shows the plan you agreed |

Move the launch spot (4)? Then tune `LAUNCH_RPM` (5) again.

## Drive tuning (Pedro Pathing)

It has its own guide: **`PEDRO_TUNING.md`**. Position looks wrong, or "y looks flipped"? Look there too.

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
