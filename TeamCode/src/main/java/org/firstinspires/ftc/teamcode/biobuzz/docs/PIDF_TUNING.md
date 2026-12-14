# PIDF tuning – the flywheel speed

This guide tunes the four numbers that make the flywheel hold its speed: `SPEED_P`, `SPEED_I`,
`SPEED_D` and `SPEED_F` in `configurations/LauncherConfig.java`. Do it once on a new robot,
and again after a change to the flywheel (motor, gearing, wheel, weight).

> **Not for the drive.** The drive's PIDF numbers are tuned with our Pedro tuning kit
> (`TUNING.md`, "Drive tuning"). This guide is only for the flywheel.

## How it works

The flywheel motor runs in `RUN_USING_ENCODER` mode. `Launcher` sends it a target speed
(`setVelocity`) and the four PIDF numbers (`setVelocityPIDFCoefficients`). The **motor
controller in the hub** then holds the speed by itself, many times faster than our loop.

| Number | What it does | Tune it |
| --- | --- | --- |
| `SPEED_F` | "Feed forward": the power the controller gives for the speed we ask for. Does most of the work | First |
| `SPEED_P` | Pushes harder the further the speed is from the target, for example when a ball slows the wheel | Second |
| `SPEED_I` | Slowly removes an error that stays | Keep it at 0.1 × P |
| `SPEED_D` | Damps fast changes | Leave at 0 |

**Our starting numbers** (`LauncherConfig`): P 1.30, I 0.13, D 0, F 13.00. They come from REV's
formulas: F = 32767 ÷ top ticks per second, P = 0.1 × F, I = 0.1 × P, D = 0
([REV PIDF tuning guide](https://docs.revrobotics.com/first-global/fgc-pid)).

`Launcher.update()` sends new numbers as soon as they change in the Dashboard, so you tune
**live, while the flywheel spins**.

**Two ways to get the numbers.** Both end with Steps 3 and 4 below.

| Way | OpMode | When |
| --- | --- | --- |
| [Manual tuning](#manual-tuning-test-flywheel) | **Test: Flywheel** (`testing/LauncherTest.java`) | You want to see each number's effect, or adjust P after the OpMode |
| [Tuning with the OpMode](#tuning-with-the-opmode-tuning-flywheel-pidf) | **Tuning: Flywheel PIDF** (`testing/FlywheelPidfTuning.java`) | The quick way: it measures the top speed and works out F, P and I for you |

## Before you start

- A **charged battery** (12.5 V or more). A low battery makes the same numbers give less speed.
- Nothing in front of the flywheel, and no balls in the robot.
- Join the robot's Wi-Fi and open FTC Dashboard: **[http://192.168.43.1:8080/dash](http://192.168.43.1:8080/dash)**
  (`GETTING_STARTED.md`, section 5). Use the **Configuration** box (`LauncherConfig`), and the
  **Graph** view with `launcher_rpm` and `launcher_target_rpm`.
- Optional: set `TelemetryConfig.DETAILS = true`. The "Launcher PIDF" line then shows the numbers
  the motor controller really uses.

## Manual tuning (Test: Flywheel)

Deploy, run **Test: Flywheel** (`testing/LauncherTest.java`).
Gamepad 1: **A** = spin up to `LAUNCH_RPM`, **Y** = idle speed, **B** = stop.

### Step 0: check `TICKS_PER_REV`

Every speed is worked out from this number (28 for a goBILDA motor without a gearbox).
Press A and compare the RPM shown with what the motor can do. **About double or half** of what it
should be → `TICKS_PER_REV` is wrong. Fix it first.

### Step 1: find F (P, I, D all 0)

1. Set `SPEED_P = 0`, `SPEED_I = 0`, `SPEED_D = 0`.
2. Write down `LAUNCH_RPM`, then set it to **6000** (more than the motor can reach).
3. Press **A**. The motor now runs at full power. Read the RPM it levels off at: the **top RPM**.
4. Work out F:

   ```
   top ticks per second = top RPM × TICKS_PER_REV ÷ 60
   SPEED_F              = 32767 ÷ top ticks per second
   ```

   Example: top RPM 5800, `TICKS_PER_REV` 28 → 5800 × 28 ÷ 60 = 2707 → F = 32767 ÷ 2707 ≈ **12.1**.
5. Put `LAUNCH_RPM` back, set `SPEED_F`, press **B**, then **A**.

**Good:** the RPM levels off close to the target, usually a little below it.
Well below → raise F a little. Above → lower F a little.

### Step 2: add P and I

1. Start with REV's numbers: `SPEED_P` = 0.1 × F, `SPEED_I` = 0.1 × P, `SPEED_D` = 0
   (F 13.00 → P 1.30, I 0.13).
2. Press **B**, then **A**, and watch the climb on the graph.
3. Too slow to reach the target, or slow to recover after a ball? Double P (and keep I at
   0.1 × P): 1.3 → 2.6 → 5 → 10 → 20 …
4. When the RPM **overshoots and wobbles** around the target, go back to the last value that
   did not.

**Good:** reaches the target within about **1 s**, overshoots very little, and the telemetry shows
`isUpToSpeed()` true ("READY", within `SPEED_TOLERANCE_RPM`).

### I and D

Keep I at 0.1 × P, and D at 0; a flywheel rarely needs more. If the speed stays 50–100 RPM short
after Step 2, raise F a little. That is simpler than raising I.

## Tuning with the OpMode (Tuning: Flywheel PIDF)

**Tuning: Flywheel PIDF** does Step 1 and the start of Step 2 of the manual tuning for you. It
drives the flywheel motor directly at full power, with no speed control, and keeps the highest
speed it sees. Gamepad 1: **X** = full power and measure, **B** = stop.

1. Run **Tuning: Flywheel PIDF**. Press **X**.
2. Wait until **Top speed** stops rising (about 3 s), then press **B**.
3. Check `TICKS_PER_REV`: the top RPM shown should be about what the motor can do. About double
   or half → fix `TICKS_PER_REV` (manual Step 0). The PIDF numbers do not depend on it.
4. The telemetry shows `SPEED_F`, `SPEED_P`, `SPEED_I` and `SPEED_D`, worked out with REV's
   formulas. Example: top speed 2520 ticks/s → F 13.00, P 1.30, I 0.13, D 0.
5. Type them into `LauncherConfig` in the Dashboard's Configuration box. Each measurement is
   also saved (see "The tuning log" below), so nothing is lost if you stop too soon.
6. Stop it, run **Test: Flywheel** and press **A**. **Good:** the RPM levels off close to
   `LAUNCH_RPM` and reaches it within about 1 s. Too slow → raise P as in manual Step 2 (from
   point 2).

### The tuning log

Each measurement adds one row to **`/sdcard/FIRST/data/biobuzz-tuning/pidf_tuning.csv`** on the
Control Hub (the telemetry says "Log: written to ..."). Copy it like a match log (`MATCH_LOGS.md`):
`adb pull /sdcard/FIRST/data/biobuzz-tuning/`, or Android Studio's Device Explorer.

| Column | Is |
| --- | --- |
| `date` | when it was measured |
| `battery_v`, `battery_min_v` | battery before full power, and the lowest at full power |
| `motor`, `ticks_per_rev` | the motor (`HardwareNames`) and `LauncherConfig.TICKS_PER_REV` |
| `top_ticks_per_s`, `top_rpm` | the top speed |
| `speed_p`, `speed_i`, `speed_d`, `speed_f` | the numbers it showed |

Use it to compare: the same motor should give about the same top speed at the same battery
voltage. A top speed that keeps dropping → a worn motor, or more friction in the flywheel.
The file is kept apart from the match logs, so Log Viewer does not show it and it is never
deleted.

## Step 3: check with balls

An empty flywheel is not enough. Run **Test: Launch state machine** (`testing/LaunchTest.java`)
and watch the graph as each ball goes through:

| You see | Do |
| --- | --- |
| The RPM drops and comes back slowly | Raise `SPEED_P` a little |
| Later balls fall short | The wheel has not recovered between balls: raise `SPEED_P`, or give each ball more time (`FEED_TOTAL_MS`) |
| The RPM wobbles after each ball | Lower `SPEED_P` |
| `LAUNCHER TIMEOUT` alert | Never reached the speed in `SPIN_UP_TIMEOUT_MS`: battery, `SPEED_F`, `TICKS_PER_REV` (`DEBUGGING.md`) |

## Step 4: save the numbers

Numbers changed in the Dashboard are **lost when the robot restarts**. Type the good values into
`configurations/LauncherConfig.java` and commit them, with the date (for example "flywheel PIDF,
2026-12-14").

Then tune the launch speed itself: `TUNING.md`, "Start here", row 5.

## Troubleshooting

| Problem | Check |
| --- | --- |
| The "Launcher PIDF" line does not show your numbers | Press B, then A again. Still wrong: check you changed the numbers under `LauncherConfig` in the Dashboard |
| RPM is 0 while the wheel spins | Encoder cable not plugged into the same port as the motor |
| RPM reads negative or the wheel spins backwards | `HardwareNames` direction for the launcher motor (**Test: Parts**) |
| Two flywheel motors show different RPMs | Check the motors, belts and encoders before changing numbers: the same PIDF goes to both |
| Good at home, short at an event | Battery. Tune F at the voltage you have in matches |
