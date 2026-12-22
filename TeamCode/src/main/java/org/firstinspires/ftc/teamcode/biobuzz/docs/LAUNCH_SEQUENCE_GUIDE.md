# Launch sequence guide

How the robot launches a hopper of balls: what happens step by step, what each number
does, how the numbers work together, and how to tune them. Read it before you change a
launch number, or when a launch goes wrong.

The code: `statemachines/LaunchStateMachine.java` (the steps), `mechanisms/Launcher.java`
(the flywheel), `mechanisms/Feeder.java` (the windmill). The numbers:
`configurations/LauncherConfig.java` and `configurations/FeederConfig.java`.

## 1. The two parts

- **The flywheel** (`Launcher`): a fast wheel that throws each ball into the CELL. Its speed
  is in RPM (turns per minute). The motor controller holds the speed for us, using the
  PIDF numbers (`PIDF_TUNING.md`).
- **The windmill** (`Feeder`): 4 paddles on a continuous servo. While it turns, each paddle
  pushes the next ball into the flywheel. When it stops, the paddles hold the balls back.

The robot **cannot count balls**. So it does not launch "4 balls": it turns the windmill
long enough for 4, and only while the flywheel is fast enough.

## 2. The steps (states)

```
           start()               up to speed
   IDLE ------------> SPINNING_UP ----------------> FEEDING
    ^                  |      ^                      |    |
    |  timeout/cancel  |      +-- flywheel too slow -+    |
    +------------------+          (or a HIVE TIP)         |
    +--------------- fed FEED_TOTAL_MS in total ----------+
```

| State | Windmill | Flywheel | Leaves when... |
| --- | --- | --- | --- |
| `IDLE` | stopped | `IDLE_RPM` (0 = stopped) | someone starts a launch |
| `SPINNING_UP` | stopped | speeding up to `LAUNCH_RPM` | **up to speed** (and no TIP pause) → `FEEDING`; or `SPIN_UP_TIMEOUT_MS` runs out → `IDLE` |
| `FEEDING` | turning (`FEED_POWER`) | holding `LAUNCH_RPM` | windmill has turned `FEED_TOTAL_MS` in total → `IDLE` "hopper empty"; flywheel below `MIN_FEED_RPM` → `SPINNING_UP` "flywheel too slow"; a TIP → `SPINNING_UP` "HIVE tipped" |

Who starts a launch: the operator's right trigger (TeleOp), Auto's `LAUNCH_PRELOADS` step,
A in **Test: Launch Sequence**.

## 3. A launch of 4 balls, step by step

With today's numbers: `LAUNCH_RPM` 4500, `SPEED_TOLERANCE_RPM` 100, `MIN_FEED_RPM` 4250.

```
RPM
4600 |- - - - - - - - - - - - - - - - - - - - - - - - - -   up-to-speed window
4500 |          ______      ____      ____      ____         (4400 to 4600)
4400 |- - - - -/- - - \- - /- - \- - /- - \- - /- - \- - -
4250 |........./.......\../......\../......\../......\...   MIN_FEED_RPM: windmill stops below
     |        /         \/        \/        \/        \
     |       /         ball 1    ball 2    ball 3    ball 4
   0 |______/
      SPINNING_UP  FEED  SPIN FEED  SPIN FEED  SPIN FEED  -> IDLE
```

1. **Start.** `SPINNING_UP`: the windmill holds the balls, the flywheel speeds up.
2. **Up to speed.** When the flywheel is between 4400 and 4600 (`isUpToSpeed()`), go to
   `FEEDING`: the windmill turns.
3. **A ball goes in.** The ball takes energy from the flywheel, so it slows down.
   - If it stays at 4250 or more, the windmill keeps turning: the next ball follows at once.
   - If it drops below 4250, the windmill stops (`SPINNING_UP`, "flywheel too slow") until
     the flywheel is back in the 4400–4600 window. Then it feeds again.
4. **Done.** When the windmill has turned for `FEED_TOTAL_MS` **in total** (the waiting in
   `SPINNING_UP` does not count), go to `IDLE`: "hopper empty".

Each time it goes back to `SPINNING_UP`, the `SPIN_UP_TIMEOUT_MS` clock starts again. If
the flywheel does not get back into the window in time, the launch stops: an urgent ALERT
`LAUNCHER TIMEOUT: <rpm> of <target> RPM`, both gamepads rumble, and balls stay in the hopper.

## 4. Every number

All in `LauncherConfig` unless marked `FeederConfig`. Change them live in the Dashboard,
then type good values into the file (Dashboard edits are lost when the app restarts).

| Number | Now | What it does | Too low | Too high |
| --- | --- | --- | --- | --- |
| `LAUNCH_RPM` | 4500 | The ONE launch speed, tuned from our launch spot | Balls land short | Balls land long; the flywheel may not reach it (timeouts) |
| `SPEED_TOLERANCE_RPM` | 100 | How close to `LAUNCH_RPM` counts as "up to speed" | Never up to speed: timeouts | Feeds while still too slow: the first ball lands short |
| `MIN_FEED_RPM` | 4250 | The windmill keeps turning while the flywheel is at least this fast | Feeds while too slow: balls after the first land short | Stops after every ball (slow launches); above `LAUNCH_RPM − SPEED_TOLERANCE_RPM` it stops at once |
| `SPIN_UP_TIMEOUT_MS` | 2500 | How long to wait for "up to speed", each time, before giving up | Gives up while the flywheel is still getting there | A flywheel that cannot get there wastes match time |
| `FEED_TOTAL_MS` | 2000 | How long the windmill turns in total: long enough to empty 4 balls | Balls left in the hopper ("hopper empty", but it isn't) | The windmill turns long after the last ball (wasted time) |
| `TIP_PAUSE_MS` | 1500 | After "HIVE tipped", no feeding for this long (game manual 10.5.1) | Against the rules | Wasted time |
| `IDLE_RPM` | 0 | Flywheel speed between launches | (0 = stopped: every launch spins up from 0) | Saves spin-up time, but uses battery |
| `SPEED_P`, `SPEED_I`, `SPEED_D`, `SPEED_F` | 1.30 / 0.13 / 0 / 13.0 | How the motor holds the speed (`PIDF_TUNING.md`) | Slow to reach the speed, slow to recover after a ball | Overshoot, the speed wobbles |
| `TICKS_PER_REV` | 28 | Encoder ticks per flywheel turn: turns the motor's reading into RPM | The RPM shown is wrong, so every RPM number above is wrong | |
| `FeederConfig.FEED_POWER` | 1.0 | Windmill power while feeding. **1.0 is the most**: it cannot go faster | The windmill turns slowly, balls trickle in | (cannot be above 1.0) |
| `FeederConfig.UNJAM_POWER` | −0.5 | Windmill power backwards, to free a stuck ball (Test: Feeder) | | |

## 5. How the numbers work together

**The two lines: 4400 to start feeding, 4250 to stop.** Feeding starts at
`LAUNCH_RPM − SPEED_TOLERANCE_RPM` (4400) and stops below `MIN_FEED_RPM` (4250). The gap
between them lets the flywheel lose a little speed on each ball without stopping the
windmill. Keep `MIN_FEED_RPM` about 250 below `LAUNCH_RPM` (so 150 below the 4400 line):

- `MIN_FEED_RPM` **above** `LAUNCH_RPM − SPEED_TOLERANCE_RPM`: feeding starts and stops in
  the same moment, over and over.
- `MIN_FEED_RPM` **far below**: balls 2–4 go in while the flywheel is slow, so they land short.
- **Change `MIN_FEED_RPM` every time you change `LAUNCH_RPM`.**

**The PIDF decides how fast the flywheel comes back after a ball.** With a weak `SPEED_P`
the flywheel recovers slowly, or settles below 4400 and never gets back into the window.
Then the launch goes: ball 1 → "flywheel too slow" → `SPINNING_UP` … → `SPIN_UP_TIMEOUT_MS`
→ IDLE with balls left. **It looks like the windmill is too weak, but the flywheel is the
problem.** Tune the PIDF first (`PIDF_TUNING.md`).

**`FEED_TOTAL_MS` counts only windmill time.** Stops to let the flywheel recover do not
use it up. So a slow-recovering flywheel makes the launch long, but does not leave balls
behind (unless it times out).

**`FEED_TOTAL_MS` depends on `FEED_POWER`.** A slower windmill needs more time for 4 balls.
If you lower `FEED_POWER`, raise `FEED_TOTAL_MS`.

**`SPIN_UP_TIMEOUT_MS` must be longer than the real spin-up time.** Test: Flywheel Speed shows
the spin-up time (and a CHECK line when it is longer than the timeout). On a low battery
the spin-up is slower: leave spare time. Auto also has its own limit for the whole launch,
`AutoConfig.LAUNCH_TIMEOUT_MS` (6000): keep it longer than `FEED_TOTAL_MS` plus a few spin-ups.

**`LAUNCH_RPM` must be one the flywheel can reach.** Tuning: Flywheel PIDF measures the top
speed at full power. Keep `LAUNCH_RPM` well below it (with a low battery the top is lower),
or no PIDF can hold it.

## 6. Tuning order

Do them in this order: each one needs the ones before it. Use a charged battery.

| Step | Test OpMode | Number(s) | Good when |
| --- | --- | --- | --- |
| 1 | Test: Feeder | `FeederConfig.FEED_POWER` | Each paddle pushes a ball fully toward the flywheel, no jams |
| 2 | Tuning: Flywheel PIDF | `TICKS_PER_REV`, `SPEED_F` | Top speed measured, well above `LAUNCH_RPM` |
| 3 | Test: Flywheel Speed | `SPEED_P` (then `SPEED_I` = 0) | Reaches `LAUNCH_RPM` within 1 s, little overshoot (`PIDF_TUNING.md`) |
| 4 | Test: Launch Sequence, on our launch spot facing the CELL | `LAUNCH_RPM` (100 at a time), with `MIN_FEED_RPM` about 250 below it | All 4 balls land in the CELL |
| 5 | Test: Launch Sequence | `MIN_FEED_RPM` | Balls 2–4 land as well as ball 1, without a stop after every ball |
| 6 | Test: Launch Sequence | `FEED_TOTAL_MS` | 4 balls always empty, the windmill stops soon after the last |
| 7 | Test: Flywheel Speed | `SPIN_UP_TIMEOUT_MS` | About 1.5 × the slowest spin-up you saw on a low battery |

**Test: Launch Sequence** (gamepad 1): A = launch, B = cancel, Y = spin up early, X = "HIVE
tipped", D-pad down = stop all. Watch the **Launch** line (the state), the **Fed** line
(counts up to `FEED_TOTAL_MS`) and the **Launcher** line (`rpm / target`, `READY` when up
to speed). Turn on `TelemetryConfig.HISTORY` to see the last change and **why**.

Then commit the numbers with the date and the field (for example "launch speed, home
field, 2026-12-22").

## 7. When a launch goes wrong

Every state change goes in the match log as a `CHANGE` event, with the reason, for
example `EVENT,41.20,CHANGE:Launch: FEEDING -> SPINNING_UP  (flywheel too slow)`
(`MATCH_LOGS.md`).
The reasons tell you which number to look at.

| You see | Reason in the log | Why | Fix |
| --- | --- | --- | --- |
| Nothing launches, ALERT `LAUNCHER TIMEOUT` | `spin-up timeout` (no FEEDING before it) | The flywheel never gets within `SPEED_TOLERANCE_RPM` of `LAUNCH_RPM` | Compare `rpm / target`: PIDF (`SPEED_P`), `TICKS_PER_REV`, the battery; or `LAUNCH_RPM` above what the flywheel can reach |
| 1–2 balls go, then it stops with balls left, ALERT `LAUNCHER TIMEOUT` | `flywheel too slow`, then `spin-up timeout` | The flywheel slows on a ball and cannot get back to 4400 | Tune `SPEED_P` first (step 3). Not `FEED_POWER` |
| Stops with balls left, no ALERT | `hopper empty` | `FEED_TOTAL_MS` is shorter than the windmill needs for 4 balls | Raise `FEED_TOTAL_MS` (step 6) |
| The windmill stops and starts after every ball | `flywheel too slow` many times | `MIN_FEED_RPM` too close to `LAUNCH_RPM`, or the flywheel recovers slowly | Lower `MIN_FEED_RPM` a little; tune `SPEED_P` |
| Ball 1 lands well, the rest short | (no stops) | `MIN_FEED_RPM` too low: feeds while the flywheel is slow | Raise `MIN_FEED_RPM` |
| All balls short or long | | `LAUNCH_RPM`, or not on our launch spot, or a missed TIP press (wrong CELL) | Launch from the launch spot (driver's A); press TIP every time; retune `LAUNCH_RPM` |
| The windmill turns, a ball doesn't move | | Jammed or mechanical | Test: Feeder, B = unjam; check the paddles and the hopper |
| The windmill visibly struggles or stalls with 4 balls in | | The servo has not enough torque: `FEED_POWER` is already 1.0 | Hardware: paddle friction, hopper slope, a stronger servo |
| Launch pressed, nothing happens | WARN `launch ignored: ...` | Already launching, or the feeder or launcher is FAULTED | Read the warning; Robot Check |
| A pause after pressing TIPPED | `HIVE tipped` | `TIP_PAUSE_MS`: the rules make us wait | Nothing: this is correct |

More symptoms and every ALERT: `DEBUGGING.md`.
