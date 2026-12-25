# Autonomous guide

## How Auto works

`auto/BioBuzzAuto.java` is a list of steps (`enum Step`) and a `switch` in `runStep()`.
Each step starts something on its first loop, checks if it is done, and checks its own
timeout from `AutoConfig`. A timeout writes `TIMEOUT:<step>` to the log and moves on.
At `AutoConfig.PARK_BY_S` the robot goes to PARK, whatever it is doing.

Auto always does the same thing:

WAIT_DELAY → LEAVE → LAUNCH_PRELOADS → PARK → DONE

Leave the wall, launch the 4 preloads from our launch spot, park in our LOADING ZONE. Collecting
our GARDEN and launching again is a future improvement (`LLD.md`, section 14): add it once this
one works every time.

## Field frame and RED poses

```
  y = 144 +--------------------------------------+
          | reset corner                         |
          | LOADING ZONE (x 0-12, y 96-120)      |    origin = bottom-left corner (our GARDEN)
          |              +----------+            |    x to the right, y up, inches
          |              | CELL B   |            |    heading 0 deg = facing +x (the blue wall)
          |              |   HIVE   |            |    90 deg = facing the far wall
          |              | CELL A   |            |
          |              +----------+            |    RED drivers along the left wall
          |          launch spot (58, 11)        |
          | GARDEN   start (58, 10)              |
  y = 0   +--------------------------------------+
         x = 0                                 x = 144
```

Every place in `configurations/FieldConfig.java` is written **for RED**. For BLUE,
`FieldPaths.place(...)` turns it half a turn about the field centre (72, 72): x → 144 − x,
y → 144 − y, heading + 180°. You never write BLUE numbers.

## Measuring a pose

1. Put the robot exactly where you want it (its centre, the way it should face).
2. Measure from the **left wall** (x) and the **audience wall** (y) to the robot's **centre**,
   in inches. Tile seams are every 24 in: count tiles, then measure the rest.
3. Heading: 0° = facing the blue wall, 90° = facing the far wall, 180° = facing our wall.
4. Type the numbers into `FieldConfig` (for example `START_NEAR_GARDEN_X_IN`). Or check
   with the Dashboard: drive there in BioBuzz TeleOp after Auto and read the pose line.

TODO(BioBuzz): every place in `FieldConfig` is a first guess from the field picture.

## Every FieldConfig setting

All of them are in `configurations/FieldConfig.java`, written for RED, in inches and degrees.

> **The numbers in this guide are only examples** (from 2026-12-24), also the places in the
> drawing above. We keep measuring and moving them. The real ones are in `FieldConfig.java`.

**Start positions** (Auto only). The robot's centre and heading when it is placed on the field
before the match. Rule G304: touching our wall, on our side, not in the LOADING ZONE, touching
the 4 preloaded POLLEN. `AutoConfig.START` picks one ("Choosing the start position" below).

| Setting | Example | What it is |
| --- | --- | --- |
| `START_NEAR_GARDEN_X_IN` | 58 | `WALL_NEAR_GARDEN`: distance from the left wall to the robot's centre |
| `START_NEAR_GARDEN_Y_IN` | 10 | `WALL_NEAR_GARDEN`: distance from the audience wall (about half the robot: its back touches this wall) |
| `START_NEAR_GARDEN_HEADING_DEG` | 90 | `WALL_NEAR_GARDEN`: the way it faces (90 = toward the far wall) |
| `START_MIDDLE_X_IN` | 9 | `WALL_MIDDLE`: distance from the left wall (half the robot: its back touches this wall) |
| `START_MIDDLE_Y_IN` | 84 | `WALL_MIDDLE`: distance from the audience wall |
| `START_MIDDLE_HEADING_DEG` | 0 | `WALL_MIDDLE`: the way it faces (0 = toward the blue wall) |

These become the robot's pose at PLAY. The robot cannot see where it was put: it **believes**
these numbers. If the robot is placed 3 in off, every path ends 3 in off.

**Launch spot** (Auto LEAVE, and the driver's A button in TeleOp).

| Setting | Example | What it is |
| --- | --- | --- |
| `LAUNCH_SPOT_X_IN` | 58 | Where the robot stops to launch: distance from the left wall |
| `LAUNCH_SPOT_Y_IN` | 11 | Distance from the audience wall |
| `LAUNCH_SPOT_HEADING_DEG` | 90 | The way it faces there, **TeleOp A button only**. Auto ignores it: it turns to face the upward CELL instead (`FieldPaths.launchSpotAimed`, using the CELL places below and `LauncherConfig.AIM_OFFSET_DEG`) |

`LauncherConfig.LAUNCH_RPM` is tuned from this spot. Move the spot? Tune `LAUNCH_RPM` again.

**The start and the launch spot may be the same place.** Pedro stops with the error `Line cannot
have zero length` if a line starts and ends at the same point. So `Drive.driveTo(...)` checks first:
closer than `DriveConfig.MIN_PATH_IN` (example: 2 in), it makes no path. The robot holds the launch
spot and only turns to face the CELL, until it is within `DriveConfig.TURN_DONE_DEG`. INIT then
shows `Launch spot: already there`. In your own steps use `driveTo(...)` and `isAtTarget()` for a
straight drive to a place, not your own `Paths.line(...)`.

**LOADING ZONE park** (Auto PARK, and the driver's B button in TeleOp).

| Setting | Example | What it is |
| --- | --- | --- |
| `LOADING_APPROACH_X_IN` | 10 | A point the path curves **through** on the way in (the robot does not stop there) |
| `LOADING_APPROACH_Y_IN` | 48 | Same point, distance from the audience wall |
| `LOADING_PARK_X_IN` | 14 | Where the robot stops, partly inside our LOADING ZONE, with a gap to the wall |
| `LOADING_PARK_Y_IN` | 96 | Same, distance from the audience wall |
| `LOADING_PARK_HEADING_DEG` | 90 | The way it faces when parked (it turns slowly to this along the whole path) |

**Choosing the park place** (manual TU05, 10.5.4):
- **PARK**: the robot must be at least **partly** in our LOADING ZONE (RED: x 0-12, y 96-120).
- **LEAVE**: the robot must **not touch the wall** at the end of AUTO. Parked against the wall =
  no LEAVE points. A good `LOADING_PARK_X_IN` is half the robot's width plus about 5 in.
- **Our partner parks too**: agree who takes which end of the zone. The example (y = 96) is the
  end we arrive from; the far end stays free.

**The upward CELL** (where Auto aims, and the HIVE camera's position fix).

| Setting | Example | What it is |
| --- | --- | --- |
| `CELL_A_X_IN`, `CELL_A_Y_IN` | 59, 61 | The middle of CELL A (the one nearer the audience) |
| `CELL_B_X_IN`, `CELL_B_Y_IN` | 59, 88 | The middle of CELL B |
| `START_CELL_A_UP` | true | Which CELL faces up when the match starts (field setup). Auto aims at it at the launch spot |
| `CELL_A_FACING_DEG`, `CELL_B_FACING_DEG` | 0, 0 | Which way each CELL's tag strip runs. Only the HIVE camera uses these (`CAMERA_GUIDE.md`) |

**Safety limits.** In INIT, Auto shows a **PATH WARNING** for a path that breaks one (it still
runs: fix the numbers). The TeleOp A/B buttons check only the HIVE box, and refuse a path that hits it.

| Setting | Example | What it is |
| --- | --- | --- |
| `OWN_SIDE_MARGIN_IN` | 9 | The robot's centre must stay this far from the middle line (x = 72), so no part of the robot crosses it (G402) |
| `HIVE_KEEP_OUT_MIN_X_IN` / `MAX_X_IN` | 38 / 106 | The HIVE made bigger by half a robot: the robot's centre must stay outside this box (G409, G417) |
| `HIVE_KEEP_OUT_MIN_Y_IN` / `MAX_Y_IN` | 43 / 101 | Same box, y |

**Not used by Auto:**

| Setting | Example | What it is |
| --- | --- | --- |
| `RESET_CORNER_X_IN`, `_Y_IN`, `_HEADING_DEG` | 9, 135, 0 | TeleOp "set pose here" (driver holds D-pad left): the robot's centre when its back touches the left wall and its side touches the far wall |
| `FIELD_CENTRE_IN` | 72 | The middle of the field, which RED places are turned around for BLUE. **Do not change it** |

## Choosing the start position

The robot does **not** find its start position by itself. Two choices decide it:

1. **`AutoConfig.START`**: `WALL_NEAR_GARDEN` (the default) or `WALL_MIDDLE`. Agree on it
   with the alliance partner in the pits, so the two robots do not start in the same place.
   Set it in `configurations/AutoConfig.java` (then deploy) or in the Dashboard
   (http://192.168.43.1:8080/dash → AutoConfig → START). It **cannot** be changed with the
   gamepad at the field. A Dashboard change is lost when the app restarts.
2. **The alliance**: picked at the field in INIT with gamepad 1 D-pad left/right.

At PLAY, `FieldPaths.startPose(START, alliance)` reads the matching `START_...` numbers above
(turned half a turn for BLUE) and gives them to the drive as the robot's pose.

Then **put the robot exactly on that spot**. The INIT screen shows `Start / delay` (for example
`WALL_NEAR_GARDEN / 0.0 s`): check it matches where the robot really is before PLAY.

## Before the match

Set in `AutoConfig` (in the pits, file or Dashboard): `START` (see above) and `START_DELAY_S`
(0–10 s to wait after PLAY, to stay out of the partner's way). In INIT the screen shows them,
and a **PATH WARNING** if a path leaves our side (G402) or hits the HIVE (G409, G417). The
paths are drawn on the Dashboard field.

## Adding a step

1. A value in `enum Step` (with a comment). 2. A `case` in `runStep()`: first loop / done /
timeout. 3. A timeout in `AutoConfig`. 4. The step table in `LLD.md`, section 9.2.
Exercise 5 in `FIRST_CHANGES.md` walks through one.

## Adding a start position

1. Places in `FieldConfig` (`START_..._X_IN`, `_Y_IN`, `_HEADING_DEG`). Rule G304: touching
the wall, our side, not in the LOADING ZONE. 2. A value in `AutoConfig.Start`. 3. An `if` in
`FieldPaths.startPose(...)`.

## Testing Autonomous

There is no simulator: Auto is tested on the robot, from the safest test to the most real.
Do the steps in order; each one needs the ones before it.

**First, these must be done:**
- The drive is tuned (`PEDRO_TUNING.md`). The paths are only as good
  as the tuning.
- The start position and the launch spot in `FieldConfig` are **measured**, not guessed
  ("Measuring a pose" above). A wrong start is the most common cause of a bad Auto.
- The launch works on its own: **Test: Launch Sequence** (`LAUNCH_SEQUENCE_GUIDE.md`).
  Auto gives the whole launch `AutoConfig.LAUNCH_TIMEOUT_MS` (6 s).

| Step | Where | What you do | Good when |
| --- | --- | --- | --- |
| 1. INIT only | anywhere | BioBuzz Auto: press INIT, **not** PLAY. Pick RED, then BLUE (gamepad 1 D-pad left/right), and each `AutoConfig.START` | No **PATH WARNING**; the Dashboard field draws every path where you expect |
| 2. On blocks | wheels off the floor, 4 POLLEN in the hopper | Press PLAY. Watch the **Step** line | The steps run in order, the 4 POLLEN launch, the robot stops at DONE (see below: TIMEOUTs are expected here) |
| 3. On the floor, slowly | on the field, robot exactly on the start position | Lower `maxPathSpeed` in `pedro/Constants.java`, run Auto, **put it back** | It leaves, stops on the launch spot facing the upward CELL, launches, parks in our LOADING ZONE; no `TIMEOUT` in the log |
| 4. Full speed | same | Normal speed, each start position, RED and BLUE | Same as step 3, 3 times in a row; POLLEN land in the CELL |
| 5. Auto, then TeleOp | same | Right after Auto, start BioBuzz TeleOp | It says **"Pose from auto ... S2 ready"**; driver A drives to the launch spot |

**On blocks, the robot does not know it is moving.** It finds where it is with the Pinpoint
odometry pods, and on blocks they are off the floor too. So in step 2:
- the drawn robot on the Dashboard field **stays at the start**: it does not follow the path;
- LEAVE never arrives if it has a path to drive: the wheels spin until `DRIVE_TIMEOUT_MS` (4 s),
  then `TIMEOUT:LEAVE`, and Auto goes on to the launch. If INIT said `Launch spot: already there`,
  LEAVE only turns: when the robot already faces the CELL it is done at once, with no TIMEOUT;
- PARK does the same: `TIMEOUT:PARK` after `PARK_TIMEOUT_MS` (4 s), then DONE;
- the whole run takes at most about 4 + the launch + 4 s, well before `PARK_BY_S` (26 s).

Those TIMEOUTs are normal on blocks. What step 2 checks: the steps and their order, the
timeouts, the launch inside Auto, and that nothing is FAULTED. Any other TIMEOUT, an ALERT,
or POLLEN left in the hopper: fix it before step 3.

**After every run, read the match log** (`MATCH_LOGS.md`): each step change is a
`CHANGE:Auto` event with its reason, and a step that ran out of time is a `TIMEOUT:<step>`
event. `python tools/plot_match.py --match logs/<Auto file>.csv` shows Auto and the TeleOp
after it on one time axis, with the path the robot drove.

**Field Checks 07–09** (brake, line, square) test how exactly the robot drives, before you
trust a path. They are hidden for now: delete `@Disabled` in the file to bring one back.

