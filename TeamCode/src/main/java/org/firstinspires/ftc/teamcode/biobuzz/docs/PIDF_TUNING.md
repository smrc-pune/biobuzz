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
| `SPEED_I` | Slowly removes an error that stays | Keep it at 0 (on the TrialBot any I made the flywheels overshoot) |
| `SPEED_D` | Damps fast changes | Leave at 0 |

**Our starting numbers** (`LauncherConfig`): P 1.30, I 0.13, D 0, F 13.00. They come from REV's
formulas: F = 32767 ÷ top ticks per second, P = 0.1 × F, I = 0.1 × P, D = 0
([REV PIDF tuning guide](https://docs.revrobotics.com/first-global/fgc-pid)). Only F is a good
number from these formulas. On the TrialBot (same F, 13) P had to be about 23 times REV's (30,
not 1.3), and any I made the flywheels overshoot and stay too fast, so I had to be 0. goBILDA's
StarterBot uses P 40, I 0.

`Launcher.update()` sends new numbers as soon as they change in the Dashboard, so you tune
**live, while the flywheel spins**.

**Two ways to get the numbers.** Both end with Steps 3 and 4 below.

| Way | OpMode | When |
| --- | --- | --- |
| [Manual tuning](#manual-tuning-test-flywheel-speed) | **Test: Flywheel Speed** (`testing/LauncherTest.java`) | You want to see each number's effect, or adjust P after the OpMode |
| [Tuning with the OpMode](#tuning-with-the-opmode-tuning-flywheel-pidf) | **Tuning: Flywheel PIDF** (`testing/FlywheelPidfTuning.java`) | The quick way: it measures the top speed and the full-power time, and works out F and a starting P for you |

## Before you start

- A **charged battery** (12.5 V or more). A low battery makes the same numbers give less speed.
- Nothing in front of the flywheel, and no balls in the robot.
- Join the robot's Wi-Fi and open FTC Dashboard: **[http://192.168.43.1:8080/dash](http://192.168.43.1:8080/dash)**
  (`GETTING_STARTED.md`, section 5). Use the **Configuration** box (`LauncherConfig`), and the
  **Graph** view with `launcher_rpm` and `launcher_target_rpm`.
- Optional: set `TelemetryConfig.DETAILS = true`. The "Launcher PIDF" line then shows the numbers
  the motor controller really uses.

## Manual tuning (Test: Flywheel Speed)

Deploy, run **Test: Flywheel Speed** (`testing/LauncherTest.java`).
Gamepad 1: **A** = spin up to `LAUNCH_RPM`, **Y** = idle speed, **B** = stop.

**Spin-up time and top RPM:** press **B**, wait for the flywheel to stop, then press **A**. The
telemetry shows how long it takes to get within `SPEED_TOLERANCE_RPM` of `LAUNCH_RPM` (what a
launch waits for). It keeps watching for 2 s more and shows the **Top RPM** and how far above the
target it went: the overshoot. Longer than `SPIN_UP_TIMEOUT_MS` → a real launch stops with
LAUNCHER TIMEOUT (a CHECK line says so). Overshoot of more than about 100 RPM → P is too high.

Each run is saved in the match log (`/sdcard/FIRST/data/biobuzz-logs/..._LauncherTest_...csv`)
as one `SPIN_UP` event, for example:

```
EVENT,12.4,SPIN_UP:run=2 end=done p=5.000 i=0.0000 d=0.000 f=13.000 target=4500 from_rpm=0 time_s=1.62 max_rpm=4560 overshoot=60 battery_v=12.9 min_battery_v=11.8
```

`min_battery_v` is the lowest battery voltage during the run: it drops while the motor speeds up
from stopped. `time_s=-1.00` means the target was never reached (`end=` says what stopped the
run). The DATA rows have the RPM 20 times a second, so the whole curve can be graphed later.

**The spin-up log.** Match logs are deleted after `LogConfig.KEEP_FILES` (100) files, so each run
is also one row in **`/sdcard/FIRST/data/biobuzz-tuning/spin_up.csv`**, next to `pidf_tuning.csv`,
which is never deleted (the telemetry's "Log" line says where it went). Copy it the same way:
`adb pull /sdcard/FIRST/data/biobuzz-tuning/`.

| Column | Is |
| --- | --- |
| `date`, `run`, `end` | when, the run number, and what ended it (`done`, `stopped (B)`, `STOP`, ...) |
| `battery_v`, `battery_min_v` | battery at A, and the lowest during the run |
| `motor`, `ticks_per_rev` | the flywheel motor (`HardwareNames`) and `LauncherConfig.TICKS_PER_REV` |
| `speed_p`, `speed_i`, `speed_d`, `speed_f` | the PIDF used for this run |
| `target_rpm`, `from_rpm` | the target, and the RPM when A was pressed |
| `time_s`, `spin_up_timeout_s` | the spin-up time (-1 = not reached), and `SPIN_UP_TIMEOUT_MS` in seconds |
| `max_rpm`, `overshoot_rpm` | the top RPM, and how far above the target it went |

Use it to compare PIDF numbers side by side, and to spot the same nummbers getting slower over the
weeks (battery, a worn motor, more friction). A file with older columns is renamed
`spin_up_old_<date>.csv` and a new one started.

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

1. Start with REV's P: `SPEED_P` = 0.1 × F, `SPEED_I` = 0, `SPEED_D` = 0 (F 13.00 → P 1.30).
   REV also says I = 0.1 × P, but on the TrialBot any I made the flywheels overshoot.
2. Press **B**, then **A**, and watch the climb on the graph and the **spin-up time**.
3. Too slow to reach the target, or slow to recover after a ball? Double P:
   1.3 → 2.6 → 5 → 10 → 20 … (the TrialBot ended at 30).
4. When the RPM **overshoots and wobbles** around the target, go back to the last value that
   did not.

**Good:** reaches the target about as fast as the **full-power time** from Tuning: Flywheel PIDF
(no PIDF is faster), overshoots very little, and the telemetry shows
`isUpToSpeed()` true ("READY", within `SPEED_TOLERANCE_RPM`).

### I and D

Keep I and D at 0; a flywheel rarely needs them. If the speed stays 50–100 RPM short
after Step 2, raise F a little. That is simpler than raising I.

## Tuning with the OpMode (Tuning: Flywheel PIDF)

**Tuning: Flywheel PIDF** does Step 1 and the start of Step 2 of the manual tuning for you. It
drives the flywheel motor directly at full power, with no speed control, and keeps the highest
speed it sees. It also times how long the flywheel takes to reach `LAUNCH_RPM` at full power: the
**full-power time**. Gamepad 1: **X** = full power and measure, **B** = stop.

1. Run **Tuning: Flywheel PIDF**. With the flywheel stopped, press **X**.
2. Wait until **Top speed** stops rising (about 3 s), then press **B**.
3. Check `TICKS_PER_REV`: the top RPM shown should be about what the motor can do. About double
   or half → fix `TICKS_PER_REV` (manual Step 0). The PIDF numbers do not depend on it.
4. Read **Full power to 4500 RPM**. No PIDF can spin up faster than this, so it is the shortest
   spin-up time possible.
   - `SPIN_UP_TIMEOUT_MS` must be longer, with room for a weaker battery (a CHECK line says when
     it is not). The TrialBot's two flywheels take about 2.7 s, so its timeout is 3500.
   - A long time (more than about 1 s) → raise `IDLE_RPM`, so the flywheel never starts from
     stopped after the first launch. A better PIDF cannot fix it.
   - "NOT reached" → `LAUNCH_RPM` is above what the motor can do: lower it, or check the battery.
5. The telemetry shows `SPEED_F`, `SPEED_P`, `SPEED_I` and `SPEED_D`. F uses REV's formula. P is
   REV's **starting** P (0.1 × F); it is usually too low. I and D are 0.
   Example: top speed 2520 ticks/s → F 13.00, P 1.30, I 0, D 0.
   **Battery** shows the voltage before X, and the lowest and highest while the motor ran.
6. Type them into `LauncherConfig` in the Dashboard's Configuration box. Each measurement is
   also saved (see "The tuning log" below), so nothing is lost if you stop too soon.
7. Stop it, run **Test: Flywheel Speed**, press **B**, then **A**. **Good:** the RPM levels off close
   to `LAUNCH_RPM`, and reaches it in about the full-power time. Much slower → raise P as in manual
   Step 2 (from point 2). On the TrialBot, P 1.3 was far too slow; P 30 was right.

### The tuning log

Each measurement adds one row to **`/sdcard/FIRST/data/biobuzz-tuning/pidf_tuning.csv`** on the
Control Hub (the telemetry says "Log: written to ..."). Copy it like a match log (`MATCH_LOGS.md`):
`adb pull /sdcard/FIRST/data/biobuzz-tuning/`, or Android Studio's Device Explorer.

| Column | Is |
| --- | --- |
| `date` | when it was measured |
| `battery_v`, `battery_min_v`, `battery_max_v` | battery before full power, and the lowest and highest while the motor ran |
| `motor`, `ticks_per_rev` | the motor (`HardwareNames`) and `LauncherConfig.TICKS_PER_REV` |
| `top_ticks_per_s`, `top_rpm` | the top speed |
| `launch_rpm` | `LauncherConfig.LAUNCH_RPM` when X was pressed |
| `full_power_s` | the full-power time to `launch_rpm` (`-1.00` = not reached) |
| `speed_p`, `speed_i`, `speed_d`, `speed_f` | the numbers it showed (P is REV's starting P, I and D are 0) |

Use it to compare: the same motor should give about the same top speed at the same battery
voltage. A top speed that keeps dropping → a worn motor, or more friction in the flywheel.
A file with older columns is renamed to `pidf_tuning_old_<date>.csv` and a new one started, so
every row matches its header.
The file is kept apart from the match logs, so Log Viewer does not show it and it is never
deleted.

## Step 3: check with balls

An empty flywheel is not enough. Run **Test: Launch Sequence** (`testing/LaunchTest.java`)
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
