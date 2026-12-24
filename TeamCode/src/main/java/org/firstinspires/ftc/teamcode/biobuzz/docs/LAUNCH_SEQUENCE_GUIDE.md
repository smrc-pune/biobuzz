# Launch sequence guide

How the robot launches a hopper of POLLEN: what happens step by step, what each number
does, how the numbers work together, and how to tune them. Read it before you change a
launch number, or when a launch goes wrong. (NECTAR launches the same way: the robot does
not know which one is next.)

The code: `statemachines/LaunchStateMachine.java` (the steps), `mechanisms/Launcher.java`
(the flywheel), `mechanisms/Feeder.java` (the windmill). The numbers:
`configurations/LauncherConfig.java` and `configurations/FeederConfig.java`.

> **The numbers in this guide are only examples.** We keep tuning the robot, so the real numbers
> change. Look them up in the two config files, and never copy a number from here into the code.
> The examples all use `LAUNCH_RPM` 6000, so you can follow one launch through the whole guide.

## 1. The two parts

- **The flywheel** (`Launcher`): a fast wheel that throws each POLLEN into the CELL. Its
  speed is in RPM (turns per minute). The motor controller holds the speed for us, using
  the PIDF numbers (`PIDF_TUNING.md`).
- **The windmill** (`Feeder`): 4 paddles on a continuous servo. While it turns, each paddle
  pushes the next POLLEN into the flywheel. When it stops, a paddle usually blocks the way, but
  the servo can stop at any angle and leave a gap. So while the intake is on, and before the
  first POLLEN of a launch, it turns slowly **backwards** ("hold back") and pushes the POLLEN
  away from the flywheel. `FeederConfig.HOLD_BACK_ON` = false switches this off.

The robot **cannot count POLLEN**. So it does not launch "4 POLLEN": it turns the windmill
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
| `IDLE` | stopped (slowly backwards while the intake is on) | `IDLE_RPM` (0 = stopped) | someone starts a launch |
| `SPINNING_UP` | slowly backwards before the first POLLEN, then stopped | speeding up to `LAUNCH_RPM` | **up to speed** (and no TIP pause) → `FEEDING`; or `SPIN_UP_TIMEOUT_MS` runs out → `IDLE` |
| `FEEDING` | turning (`FEED_POWER`) | holding `LAUNCH_RPM` | windmill has turned `FEED_TOTAL_MS` in total → `IDLE` "hopper empty"; flywheel below `MIN_FEED_RPM` → `SPINNING_UP` "flywheel too slow"; a TIP → `SPINNING_UP` "HIVE tipped" |

Who starts a launch: the operator's right trigger (TeleOp), Auto's `LAUNCH_PRELOADS` step,
A in **Test: Launch Sequence**.

## 3. A launch of 4 POLLEN, step by step

Example numbers: `LAUNCH_RPM` 6000, `SPEED_TOLERANCE_RPM` 100, `MIN_FEED_RPM` 5750.

```
RPM
6100 |- - - - - - - - - - - - - - - - - - - - - - - - - - -   up-to-speed window
6000 |          ______       ____       ____       ____         (5900 to 6100)
5900 |- - - - -/- - - \- - -/- - \- - -/- - \- - -/- - \- - -  START line: feeding starts
5750 |........./.......\.../......\.../......\.../......\....  STOP line (MIN_FEED_RPM)
     |        /         \_/        \_/        \_/        \
     |       /       POLLEN 1   POLLEN 2   POLLEN 3   POLLEN 4
   0 |______/
      SPINNING_UP  FEED  SPIN  FEED  SPIN FEED  SPIN FEED  -> IDLE
```

1. **Start.** `SPINNING_UP`: the windmill turns slowly backwards, the flywheel speeds up.
2. **Up to speed.** When the flywheel is between 5900 and 6100 (`isUpToSpeed()`), go to
   `FEEDING`: the windmill turns.
3. **A POLLEN goes in.** To throw the POLLEN, the flywheel gives it some of its spin, so the
   flywheel slows down for a moment. We call this the **drop** (section 3.1 shows how to
   measure it).
   - If it stays at 5750 or more, the windmill keeps turning: the next POLLEN follows at once.
   - If it drops below 5750, the windmill stops (`SPINNING_UP`, "flywheel too slow") until
     the flywheel is back in the 5900–6100 window. Then it feeds again.
4. **Done.** When the windmill has turned for `FEED_TOTAL_MS` **in total** (the waiting in
   `SPINNING_UP` does not count), go to `IDLE`: "hopper empty".

Each time it goes back to `SPINNING_UP`, the `SPIN_UP_TIMEOUT_MS` clock starts again. If
the flywheel does not get back into the window in time, the launch stops: an urgent ALERT
`LAUNCHER TIMEOUT: <rpm> of <target> RPM`, both gamepads rumble, and POLLEN stay in the hopper.

### 3.1 Measuring the drop

Two numbers tell you how the flywheel copes with a POLLEN:

- **Drop**: how far the speed falls when a POLLEN goes through. `drop = LAUNCH_RPM − lowest RPM`.
- **Recovery time**: how long it takes to climb back to the start line (5900 in the example).

You need the drop for section 5, and you measure it again after every PIDF change.

**Test: Launch Sequence measures it for you.** Once the flywheel has been up to speed in a
launch, each time it falls below the start line (5900, section 5.1) is one **dip**. When the
flywheel is back at the start line, the test shows the dip on the Driver Station and writes
it to the match log:

```
Drops (launch 3)   5710 (-290) 0.42 s | 5805 (-195) 0.21 s | 5760 (-240) 0.30 s
Biggest drop       290 RPM, gap 150: bigger than the gap: the windmill may stop
```

Each dip is `lowest RPM (-drop) recovery time`. "never" as the recovery time means the
launch ended (timeout, or "hopper empty") before the flywheel came back. In the match log
each dip is one `DROP` event, for example:

```
EVENT,12.84,DROP:launch=3 dip=1 lowest_rpm=5710 drop=290 recovery_s=0.42 windmill_stopped=yes launch_rpm=6000 start_line=5900 min_feed_rpm=5750 p=1.145 f=11.450 battery_v=12.6
```

(`windmill_stopped=yes`: the dip went below `MIN_FEED_RPM`, so the windmill stopped.
`recovery_s=-1.00` = never came back. The numbers here are only an example.)

What the test does **not** count:
- the first spin-up from 0 (that is not a POLLEN);
- dips that stay above the start line: they cannot stop the windmill, so they do not matter;
- dips less than 25 RPM below the start line: that is noise in the speed reading.

Two POLLEN very close together can make **one** dip. Launch 3 times and use the
**biggest** drop. It reads the speed every loop, so it catches dips that the graph and the
log (every 50 ms) can miss.

**By hand, with the Dashboard graph (to see the shape):**

1. Charged battery. Run **Test: Launch Sequence** with 4 POLLEN in the hopper.
2. Open the Dashboard (`http://192.168.43.1:8080/dash`), **Graph** view, and pick
   `launcher_rpm` and `launcher_target_rpm`.
3. Press A. You see the flywheel climb, then a dip for each POLLEN, like the picture above.
4. For each dip, read the lowest point. Write it down:

   | POLLEN | Lowest RPM | Drop (`LAUNCH_RPM` − lowest) | Time back to the start line |
   | --- | --- | --- | --- |
   | 1 | 5830 | 170 | 0.3 s |
   | 2 | ... | ... | ... |

   (The numbers in the first row are only an example.)
5. Do it 3 times. Use the **biggest** drop you saw.

**From the match log (on a laptop, afterwards):** every run of Test: Launch Sequence writes a
match log (`MATCH_LOGS.md`). Run `python tools/plot_match.py logs/<file>.csv`: the
"launcher speed" graph shows the same dips, with the `CHANGE:Launch` events as lines, so
you can see which dip made the windmill stop. Or open the CSV and look for the lowest
`launcher_rpm` after each change to `FEEDING`.

**Good to know:**
- The log and the graph take a reading every 50 ms (`LogConfig.RATE_HZ` = 20). A dip is
  short, so the real lowest point can be a little lower than what you see. Leave some spare.
- A low battery makes the drop bigger and the recovery slower. Measure on a charged battery,
  then check once on a tired one.
- To check the drop really comes from the POLLEN, launch once with an **empty** hopper: the
  line should stay flat.

## 4. Every number

All in `LauncherConfig` unless marked `FeederConfig`. Change them live in the Dashboard,
then type good values into the file (Dashboard edits are lost when the app restarts).
The **Example** column shows what a value looks like, not our value now.

| Number | Example | What it does | Too low | Too high |
| --- | --- | --- | --- | --- |
| `LAUNCH_RPM` | 6000 | The ONE launch speed, tuned from our launch spot | POLLEN land short | POLLEN land long; the flywheel may not reach it (timeouts) |
| `SPEED_TOLERANCE_RPM` | 100 | How close to `LAUNCH_RPM` counts as "up to speed" | Never up to speed: timeouts | Feeds while still too slow: the first POLLEN lands short |
| `MIN_FEED_RPM` | 5750 | The windmill keeps turning while the flywheel is at least this fast | Feeds while too slow: POLLEN after the first land short | Stops after every POLLEN (slow launches); at or above the start line the windmill jerks on and off |
| `SPIN_UP_TIMEOUT_MS` | 2500 | How long to wait for "up to speed", each time, before giving up | Gives up while the flywheel is still getting there | A flywheel that cannot get there wastes match time |
| `FEED_TOTAL_MS` | 2000 | How long the windmill turns in total: long enough to empty 4 POLLEN | POLLEN left in the hopper ("hopper empty", but it isn't) | The windmill turns long after the last POLLEN (wasted time) |
| `TIP_PAUSE_MS` | 1500 | After "HIVE tipped", no feeding for this long (game manual 10.5.1) | Against the rules | Wasted time |
| `IDLE_RPM` | 5500 | Flywheel speed between launches: the next launch starts from here, not from 0 | Slower spin-up (0 = stopped: every launch spins up from 0) | Faster spin-up, but uses battery all match |
| `SPEED_P`, `SPEED_I`, `SPEED_D`, `SPEED_F` | 1.145 / 0 / 0 / 11.45 | How the motor holds the speed (`PIDF_TUNING.md`) | Big drop, slow to recover after a POLLEN | Overshoot, the speed wobbles |
| `TICKS_PER_REV` | 28 | Encoder ticks per flywheel turn: turns the motor's reading into RPM | The RPM shown is wrong, so every RPM number above is wrong | |
| `FeederConfig.FEED_POWER` | 1.0 | Windmill power while feeding. **1.0 is the most**: it cannot go faster | The windmill turns slowly, POLLEN trickle in | (cannot be above 1.0) |
| `FeederConfig.UNJAM_POWER` | −0.5 | Windmill power backwards, to free a stuck POLLEN (operator's X in a match; B in Test: Feeder) | | |
| `FeederConfig.HOLD_BACK_ON` | true | Turn slowly backwards while the intake is on and before the first POLLEN. false = just stop | | |
| `FeederConfig.HOLD_BACK_POWER` | −0.15 | How fast it turns backwards then (Test: Feeder, hold X) | (closer to 0) The servo doesn't turn: POLLEN get through | (further from 0) POLLEN jam, or the 4th does not fit |

## 5. How the numbers work together

### 5.1 `SPEED_TOLERANCE_RPM` and `MIN_FEED_RPM`: the start line and the stop line

These two numbers make two lines on the RPM graph (example numbers):

```
  LAUNCH_RPM + SPEED_TOLERANCE_RPM   6100  - - - top of the up-to-speed window
  LAUNCH_RPM                         6000  ===== target
  LAUNCH_RPM − SPEED_TOLERANCE_RPM   5900  - - - START line: feeding may start
                                            |  the GAP (150): room for the drop
  MIN_FEED_RPM                       5750  ..... STOP line: feeding stops below this
```

- **The start line** (`LAUNCH_RPM − SPEED_TOLERANCE_RPM`) is where the windmill is allowed
  to **start** turning. `SPEED_TOLERANCE_RPM` sets it.
- **The stop line** (`MIN_FEED_RPM`) is where the windmill must **stop** turning.
- **The gap** between them is how far the flywheel may drop on a POLLEN without stopping
  the windmill.

Feeding can start as soon as the flywheel crosses the start line, while it is still
climbing. So in the worst case a POLLEN hits the flywheel **at the start line**, and the
flywheel ends up at `start line − drop`. Compare that with the stop line:

- **drop smaller than the gap** → the windmill never stops: all 4 POLLEN go in one quick run.
- **drop bigger than the gap** → the windmill stops after a POLLEN, waits for the flywheel
  to climb back to the start line, then feeds again. Safe, but slower: each stop costs the
  recovery time.

**Examples** (all with `LAUNCH_RPM` 6000, and a measured drop of 200):

| | `SPEED_TOLERANCE_RPM` | Start line | `MIN_FEED_RPM` | Gap | What happens |
| --- | --- | --- | --- | --- | --- |
| A (used in this guide) | 100 | 5900 | 5750 | 150 | A POLLEN that hits at 5900 takes it to 5700, below 5750: a short stop. A POLLEN that hits at 6000 takes it to 5800: no stop. **Works**; sometimes a stop |
| B | 100 | 5900 | 5650 | 250 | Lowest point 5900 − 200 = 5700, above 5650: **never stops**. Good, as long as a POLLEN launched at 5700 still lands (check below) |
| C | 100 | 5900 | 5950 | −50 | The stop line is **above** the start line. Feeding starts at 5910, but 5910 is below 5950, so it stops at once, then starts again: the **windmill jerks on and off** and the log fills with "flywheel too slow". Broken |
| D | 300 | 5700 | 5750 | −50 | Same problem as C, from the other side: a wide tolerance pulls the start line below the stop line. Broken. Also, the first POLLEN can go at 5700 and land short |
| E | 30 | 5970 | 5750 | 220 | Large gap, but the flywheel must be within 30 of the target to start. If the PIDF holds 5950 steady, it **never starts**: `spin-up timeout`. A narrow tolerance needs a well-tuned PIDF |
| F | 100 | 5900 | 5300 | 600 | Never stops, but POLLEN 2–4 can go in at 5400: they **land short** |
| G (happened to us, 2026-12-19) | 100 | 5900 | 5900 | 0 | The stop line **on** the start line: any dip at all stops the windmill, so it stopped after every POLLEN. Fixed on 2026-12-22 by setting `MIN_FEED_RPM` to 5750 (A) |

**Rules to pick them:**

1. **The stop line must be below the start line**:
   `MIN_FEED_RPM < LAUNCH_RPM − SPEED_TOLERANCE_RPM`. Otherwise it breaks like C or D.
2. **`SPEED_TOLERANCE_RPM`: just wider than the wobble.** On the Dashboard graph, watch the
   flywheel at `LAUNCH_RPM` with no POLLEN. If it wobbles ±40, a tolerance of 100 is fine;
   much narrower and it may never be "up to speed" (E). The window also has a top: an
   overshoot above 6100 delays feeding until the speed comes back down.
3. **The gap: about your measured drop** (section 3.1). Gap ≥ drop: no stops. Gap a bit
   smaller: an occasional short stop, which is fine.
4. **`MIN_FEED_RPM` must still score.** Check it: set `LAUNCH_RPM` to your `MIN_FEED_RPM`
   for a moment and launch from our launch spot. If the POLLEN still land in the CELL, the
   stop line is safe. If they land short, raise `MIN_FEED_RPM` (and accept more stops), or
   make the drop smaller with a better PIDF.
5. **Move all three together.** When you change `LAUNCH_RPM`, move `MIN_FEED_RPM` by the
   same amount, so the gap stays the same. Start with `MIN_FEED_RPM` about 250 below
   `LAUNCH_RPM`, then adjust it with the rules above.

### 5.2 The other links

**The PIDF decides the drop and how fast the flywheel comes back.** With a weak `SPEED_P`
the drop is big and the flywheel recovers slowly, or settles below the start line and never
gets back. Then the launch goes: POLLEN 1 → "flywheel too slow" → `SPINNING_UP` … →
`SPIN_UP_TIMEOUT_MS` → IDLE with POLLEN left. **It looks like the windmill is too weak, but
the flywheel is the problem.** Tune the PIDF first (`PIDF_TUNING.md`).

**`FEED_TOTAL_MS` counts only windmill time.** Stops to let the flywheel recover do not
use it up. So a slow-recovering flywheel makes the launch long, but does not leave POLLEN
behind (unless it times out).

**`FEED_TOTAL_MS` depends on `FEED_POWER`.** A slower windmill needs more time for 4 POLLEN.
If you lower `FEED_POWER`, raise `FEED_TOTAL_MS`.

**`SPIN_UP_TIMEOUT_MS` must be longer than the real spin-up time.** Test: Flywheel Speed shows
the spin-up time (and a CHECK line when it is longer than the timeout). On a low battery
the spin-up is slower: leave spare time. Auto also has its own limit for the whole launch,
`AutoConfig.LAUNCH_TIMEOUT_MS`: keep it longer than `FEED_TOTAL_MS` plus a few spin-ups.

**`LAUNCH_RPM` must be one the flywheel can reach.** Tuning: Flywheel PIDF measures the top
speed at full power. Keep `LAUNCH_RPM` well below it (with a low battery the top is lower),
or no PIDF can hold it. To work out the top speed from `SPEED_F`:
`32767 ÷ SPEED_F` = ticks per second, then `× 60 ÷ TICKS_PER_REV` = RPM. **Example:** `SPEED_F`
11.45 gives 32767 ÷ 11.45 ≈ 2860 ticks/s, about 6100 RPM. With `LAUNCH_RPM` 6000 that leaves very little room for
the flywheel to recover after a POLLEN, and none on a tired battery: if the drops are big or
the recovery is "never", lower `LAUNCH_RPM` (and move `MIN_FEED_RPM` with it).

## 6. Tuning order

Do them in this order: each one needs the ones before it. Use a charged battery.

| Step | Test OpMode | Number(s) | Good when |
| --- | --- | --- | --- |
| 1 | Test: Feeder | `FeederConfig.FEED_POWER` | Each paddle pushes a POLLEN fully toward the flywheel, no jams |
| 2 | Tuning: Flywheel PIDF | `TICKS_PER_REV`, `SPEED_F` | Top speed measured, well above `LAUNCH_RPM` |
| 3 | Test: Flywheel Speed | `SPEED_P` (then `SPEED_I` = 0) | Reaches `LAUNCH_RPM` within 1 s, little overshoot (`PIDF_TUNING.md`) |
| 4 | Test: Launch Sequence, on our launch spot facing the CELL | `LAUNCH_RPM` (100 at a time), with `MIN_FEED_RPM` about 250 below it | All 4 POLLEN land in the CELL |
| 5 | Test: Launch Sequence ("Biggest drop" line) | Measure the drop (section 3.1), then `SPEED_TOLERANCE_RPM` and `MIN_FEED_RPM` (section 5.1) | POLLEN 2–4 land as well as POLLEN 1, with few or no stops |
| 6 | Test: Launch Sequence | `FEED_TOTAL_MS` | 4 POLLEN always empty, the windmill stops soon after the last |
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
(`MATCH_LOGS.md`). The reasons tell you which number to look at.

| You see | Reason in the log | Why | Fix |
| --- | --- | --- | --- |
| Nothing launches, ALERT `LAUNCHER TIMEOUT` | `spin-up timeout` (no FEEDING before it) | The flywheel never gets within `SPEED_TOLERANCE_RPM` of `LAUNCH_RPM` | Compare `rpm / target`: PIDF (`SPEED_P`), `TICKS_PER_REV`, the battery; or `LAUNCH_RPM` above what the flywheel can reach |
| 1–2 POLLEN go, then it stops with POLLEN left, ALERT `LAUNCHER TIMEOUT` | `flywheel too slow`, then `spin-up timeout` | The flywheel slows on a POLLEN and cannot get back to the start line | Tune `SPEED_P` first (step 3). Not `FEED_POWER` |
| Stops with POLLEN left, no ALERT | `hopper empty` | `FEED_TOTAL_MS` is shorter than the windmill needs for 4 POLLEN | Raise `FEED_TOTAL_MS` (step 6) |
| The windmill jerks on and off, many changes a second | `flywheel too slow` and `up to speed`, over and over | The stop line is at or above the start line (section 5.1, C and D) | `MIN_FEED_RPM` below `LAUNCH_RPM − SPEED_TOLERANCE_RPM` |
| The windmill stops after every POLLEN | `flywheel too slow` once per POLLEN; `DROP ... windmill_stopped=yes` | The drop is bigger than the gap, or the flywheel recovers slowly | Measure the drop (3.1); lower `MIN_FEED_RPM` a little if it still scores; tune `SPEED_P` |
| POLLEN 1 lands well, the rest short | (no stops) | `MIN_FEED_RPM` too low: feeds while the flywheel is slow | Raise `MIN_FEED_RPM` (section 5.1, F) |
| All POLLEN short or long | | `LAUNCH_RPM`, or not on our launch spot, or a missed TIP press (wrong CELL) | Launch from the launch spot (driver's A); press TIP every time; retune `LAUNCH_RPM` |
| The first POLLEN flies early, before the flywheel is up to speed | | It touched the flywheel: hold back is off or too weak, or the windmill carried it around the other side | `HOLD_BACK_ON` = true; `HOLD_BACK_POWER` further from 0 (Test: Feeder, hold X). Carried around: block that side with a guard |
| POLLEN jam while the intake runs, or the 4th does not fit | | The windmill pushes back too hard | `HOLD_BACK_POWER` closer to 0, or `HOLD_BACK_ON` = false |
| The windmill turns, a POLLEN doesn't move | | Jammed or mechanical | In a match: operator holds X (unjam), then launches again. On the bench: Test: Feeder, B = unjam; check the paddles and the hopper |
| The windmill visibly struggles or stalls with 4 POLLEN in | | The servo has not enough torque: `FEED_POWER` is already 1.0 | Hardware: paddle friction, hopper slope, a stronger servo |
| Launch pressed, nothing happens | WARN `launch ignored: ...` | Already launching, or the feeder or launcher is FAULTED | Read the warning; Robot Check |
| A pause after pressing TIPPED | `HIVE tipped` | `TIP_PAUSE_MS`: the rules make us wait | Nothing: this is correct |

More symptoms and every ALERT: `DEBUGGING.md`.
