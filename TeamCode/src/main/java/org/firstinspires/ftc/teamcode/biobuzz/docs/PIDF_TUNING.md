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
([REV PIDF tuning guide](https://docs.revrobotics.com/first-global/fgc-pid)). **Tuning: Flywheel PIDF**
measures our flywheel and works them out for you (Step 1).

`Launcher.update()` sends new numbers as soon as they change in the Dashboard, so you tune
**live, while the flywheel spins**.

## Before you start

- A **charged battery** (12.5 V or more). The top speed, and so F, depends on it.
- Nothing in front of the flywheel, and no balls in the robot.
- Two OpModes (gamepad 1):

  | OpMode | Buttons | For |
  | --- | --- | --- |
  | **Tuning: Flywheel PIDF** (`testing/FlywheelPidfTuning.java`) | **X** = full power and measure, **B** = stop | Step 1, once: measure the top speed and get the numbers |
  | **Test: Flywheel** (`testing/LauncherTest.java`) | **A** = spin up to `LAUNCH_RPM`, **Y** = idle, **B** = stop | Steps 0 and 2: check the speed, adjust P live |

- Join the robot's Wi-Fi and open FTC Dashboard: **[http://192.168.43.1:8080/dash](http://192.168.43.1:8080/dash)**
  (`GETTING_STARTED.md`, section 5). Use the **Configuration** box (`LauncherConfig`), and the
  **Graph** view with `launcher_rpm` and `launcher_target_rpm`.
- Optional: set `TelemetryConfig.DETAILS = true`. The "Launcher PIDF" line then shows the numbers
  the motor controller really uses.

## Step 0: check `TICKS_PER_REV`

Every speed is worked out from this number (28 for a goBILDA motor without a gearbox).
In **Tuning: Flywheel PIDF**, press **X** and compare the RPM shown with what the motor can do.
**About double or half** of what it should be → `TICKS_PER_REV` is wrong. Fix it first.
(The ticks per second, and so the PIDF numbers, do not depend on it.)

## Step 1: measure, and get the numbers (Tuning: Flywheel PIDF, once)

1. Run **Tuning: Flywheel PIDF**. Press **X**: the flywheel runs at full power with no speed
   control.
2. Wait until **Top speed** stops rising (about 3 s), then press **B**.
3. The telemetry shows `SPEED_F`, `SPEED_P`, `SPEED_I` and `SPEED_D`, worked out with REV's
   formulas:

   ```
   F = 32767 ÷ top speed in ticks per second
   P = 0.1 × F        I = 0.1 × P        D = 0
   ```

   Example: top speed 2520 ticks/s → F = 13.00, P = 1.30, I = 0.13.
4. Type them into `LauncherConfig` in the Dashboard's Configuration box.
5. Stop it, run **Test: Flywheel** and press **A**. **Good:** the RPM levels off close to
   `LAUNCH_RPM`. Well below → raise `SPEED_F` a little in the Dashboard. Above → lower it a little.

## Step 2: raise P if it is too slow (Test: Flywheel)

1. In **Test: Flywheel**, press **B**, then **A**, and watch the climb on the graph.
2. Too slow to reach the target? Double `SPEED_P` in the Dashboard (and keep I at 0.1 × P):
   1.3 → 2.6 → 5 → 10 → 20 …
3. When the RPM **overshoots and wobbles** around the target, go back to the last value that
   did not.

**Good:** reaches the target within about **1 s**, overshoots very little, and the telemetry shows
`isUpToSpeed()` true ("READY", within `SPEED_TOLERANCE_RPM`).

## I and D

Keep I at 0.1 × P, and D at 0; a flywheel rarely needs more. If the speed stays 50–100 RPM short
after Step 2, raise F a little. That is simpler than raising I.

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
