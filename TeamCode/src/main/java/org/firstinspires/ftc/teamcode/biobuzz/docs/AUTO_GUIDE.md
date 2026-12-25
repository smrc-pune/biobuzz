# Autonomous guide

## How Auto works

`auto/BioBuzzAuto.java` (the OpMode) is the same for every match:

```
WAIT_DELAY -> RUN_ROUTINE -> PARK -> DONE
```

**RUN_ROUTINE** runs the **routine** you picked: one file in `auto/routines/`, with its own steps.

| # | Routine (`AutoConfig.Routine`) | File | Its steps | Use it when |
| --- | --- | --- | --- | --- |
| 1 | `NEAR_WALL_START_LAUNCH_LOADING_ZONE_PARK` | `LaunchLoadingZoneParkRoutine` | GO_TO_LAUNCH_SPOT, LAUNCH | normal |
| 2 | `ALLIANCE_WALL_START_LOADING_ZONE_PARK` | `LoadingZoneParkRoutine` | none: it only parks | our partner needs that side, or our launcher is broken |
| 3 | `NEAR_WALL_START_LAUNCH_NEAR_WALL_GARDEN_COLLECT_LAUNCH_LOADING_ZONE_PARK` | `LaunchGardenCollectLaunchLoadingZoneParkRoutine` | GO_TO_LAUNCH_SPOT, LAUNCH, CHECK_HIVE_TIP, GO_TO_GARDEN, COLLECT; unless a TIP was seen: BACK_TO_LAUNCH_SPOT, LAUNCH_AGAIN | **LOCKED.** 4 more POLLEN. Keep `START_DELAY_S` at 0 |
| 4 | `NEAR_WALL_START_LAUNCH_ALLIANCE_WALL_GARDEN_COLLECT_LAUNCH_LOADING_ZONE_PARK` | the same file | the same | **LOCKED.** The same, if the intake collects better this way |
| 5 | `FAR_WALL_START_WAIT_HIVE_TIP_LAUNCH_LOADING_ZONE_PARK` | `WaitHiveTipLaunchLoadingZoneParkRoutine` | WAIT_HIVE_TIP, AIM, LAUNCH | **LOCKED.** Our partner has the GARDEN side and will TIP the HIVE |

**LOCKED** = its places are guesses, so the picker skips it ("Unlocking a routine" below).

**The name is the whole plan:** `<wall>_START`, then every action in order.

## What the walls mean

The walls are named from **our** side, so a name is true for both alliances:

| Name | Which wall | RED | BLUE |
| --- | --- | --- | --- |
| `NEAR_WALL` | the wall our GARDEN runs along | audience side | opposite the audience |
| `FAR_WALL` | the wall across from it | opposite the audience | audience side |
| `ALLIANCE_WALL` | the wall our drivers stand behind | red wall (left) | blue wall (right) |

The drive team does not need to remember this table: in INIT, `PLACE ROBOT` names the real wall,
for example `back on the NEAR WALL = AUDIENCE side`.

## How a routine runs

Each step starts something on its first loop, checks if it is done, and checks its own timeout
from `AutoConfig`. A timeout writes `TIMEOUT:<step>` to the log and moves on. When the routine is
finished, or at `AutoConfig.PARK_BY_S`, the OpMode goes to PARK. A routine cannot forget to park.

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
4. Type the numbers into `FieldConfig` (for example `NEAR_WALL_START_X_IN`). Or check
   with the Dashboard: drive there in BioBuzz TeleOp after Auto and read the pose line.

TODO(BioBuzz): every place in `FieldConfig` is a first guess from the field picture.

## Every FieldConfig setting

All of them are in `configurations/FieldConfig.java`, written for RED, in inches and degrees.

> **The numbers in this guide are only examples** (from 2026-12-24), also the places in the
> drawing above. We keep measuring and moving them. The real ones are in `FieldConfig.java`.

**Start positions** (Auto only). The robot's centre and heading when it is placed on the field
before the match. Rule G304: touching our wall, on our side, not in the LOADING ZONE, touching
the 4 preloaded POLLEN. Each routine uses one of them.
The distances are RED's ("What the walls mean" above).

| Setting | Example | What it is |
| --- | --- | --- |
| `NEAR_WALL_START_X_IN` | 58 | Routine 1: distance from the left wall to the robot's centre |
| `NEAR_WALL_START_Y_IN` | 10 | Routine 1: distance from the audience wall (about half the robot: its back touches this wall) |
| `NEAR_WALL_START_HEADING_DEG` | 90 | Routine 1: the way it faces (90 = toward the far wall) |
| `ALLIANCE_WALL_START_X_IN` | 9 | Routine 2: distance from the left wall (half the robot: its back touches this wall) |
| `ALLIANCE_WALL_START_Y_IN` | 84 | Routine 2: distance from the audience wall |
| `ALLIANCE_WALL_START_HEADING_DEG` | 0 | Routine 2: the way it faces (0 = toward the blue wall) |

These become the robot's pose at PLAY. The robot cannot see where it was put: it **believes**
these numbers. If the robot is placed 3 in off, every path ends 3 in off.

**Launch spot** (Auto's GO_TO_LAUNCH_SPOT, and the driver's A button in TeleOp).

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
shows `GO_TO_LAUNCH_SPOT: already there, only turns`. In your own steps use `driveTo(...)` and `isAtTarget()` for a
straight drive to a place, not your own `Paths.line(...)`.

**Far wall** (routine 5 starts and launches here; it parks at the far end of the zone). Guesses.

| Setting | Example | What it is |
| --- | --- | --- |
| `FAR_WALL_MEASURED` | false | true = measured and tested: unlocks routine 5 |
| `FAR_WALL_START_X_IN`, `_Y_IN`, `_HEADING_DEG` | 62, 134, 270 | The robot's centre with its back on the far wall. A FLOWER is on that wall at x = 48: do not touch it |
| `LOADING_PARK_FAR_END_Y_IN` | 120 | Its park place: the far end of the zone (X is `LOADING_PARK_X_IN`) |
| `LOADING_FAR_APPROACH_X_IN`, `_Y_IN` | 62, 110 | The bend: straight away from the wall first, because of that FLOWER |

**Our GARDEN** (routines 3 and 4). Guesses. `..._NEAR_WALL_...` is routine 3, `..._ALLIANCE_WALL_...` is routine 4.

| Setting | Example | What it is |
| --- | --- | --- |
| `GARDEN_..._MEASURED` | false | true = measured and tested: unlocks that routine |
| `GARDEN_..._LINEUP_X_IN`, `_Y_IN` | 36, 18 / 13, 33 | Where the robot stops first, facing the POLLEN. It needs room to turn here |
| `GARDEN_..._STOP_X_IN`, `_Y_IN` | 12, 10.5 / 12, 11 | The robot's centre when it has the last POLLEN |
| `GARDEN_..._HEADING_DEG` | 180 / 270 | The way it faces while it collects |
| `GARDEN_PARK_APPROACH_X_IN`, `_Y_IN` | 37, 40 | The bend of the park path if time runs out in the GARDEN: around the FLOWER on the alliance wall |

**LOADING ZONE park** (Auto PARK, and the driver's B button in TeleOp).

| Setting | Example | What it is |
| --- | --- | --- |
| `LOADING_APPROACH_X_IN` | 10 | The **bend** of the curve: the path is pulled toward this point, but does not pass through it. Routine 2 drives a straight line and does not use it |
| `LOADING_APPROACH_Y_IN` | 48 | Same point, distance from the audience wall |
| `LOADING_PARK_X_IN` | 14 | Where the robot stops, partly inside our LOADING ZONE, with a gap to the wall |
| `LOADING_PARK_Y_IN` | 96 | Same, distance from the audience wall |
| `LOADING_PARK_HEADING_DEG` | 90 | The way it faces when parked (it turns slowly to this along the whole path). Routine 2 keeps the heading it started with |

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

## Choosing the routine

**In the pits**, ask our alliance partner one question: *"Can we have the side with our GARDEN?"*
(our near wall). **Yes: routine 1. No: routine 2** (or 5, once it is unlocked).
Agree on `AutoConfig.START_DELAY_S` too: the robot waits this long after PLAY (0-10 s), for
example to let our partner launch first. Set it in the file (then deploy) or in the Dashboard.

**At the field**, press INIT. On gamepad 1:
1. **D-pad left/right**: the alliance.
2. **D-pad up/down**: the routine.
3. **Read the screen.** `PLACE ROBOT` says which wall, `Plan` says what it does.
4. **Put the robot exactly on that spot.** The robot cannot find its start by itself: it believes
   the `..._START_...` numbers in `FieldConfig`.

**The choice stays** for the next match, until somebody changes it or the app restarts (then it
is the one in `AutoConfig.java`). So read the screen before EVERY match.

A **PATH WARNING** means a path leaves our side (G402) or hits the HIVE (G409, G417). Auto still
runs: fix the numbers. The paths are drawn on the Dashboard field. The check does not know about
FLOWERS or our partner's robot: look at the drawing for those.

## Unlocking a routine

Routines 3, 4 and 5 are written but **LOCKED**: their places are guesses from the field picture.
Unlock one at a time, and only when routine 1 works 3 times in a row.

**First answer its question, by hand:**

| Routine | Question | If not |
| --- | --- | --- |
| 3 | Pushed along the near wall with the intake on, does the robot pick up all 4 POLLEN? | try 4 |
| 4 | Pushed down the alliance wall, does it? | do not use 3 or 4 |
| 3 and 4 | From the launch spot, does **Test: HIVE Camera** see the CELL that is up? Tip the HIVE by hand: does it see only the **other** CELL now? | leave the camera off; use 3 or 4 only if our first 4 do not TIP the HIVE |
| 5 | Do our partner's 4 TIP the HIVE, also when one misses? | use routine 2 |
| 5 | From the far wall, do our 4 land in the CELL that is up **after** the TIP? | use routine 2 |

**Then:**
1. Measure its places and type them into `FieldConfig`.
2. In the Dashboard set its `..._MEASURED` to true. INIT: pick it, look at every drawn path, RED
   and BLUE. No PATH WARNING, and clear of the FLOWERS and walls.
3. Run it slowly, then at full speed ("Testing Autonomous" below).
4. It works 3 times in a row? Set `..._MEASURED = true` in `FieldConfig.java` and deploy.

**Routines 3 and 4: did our first launch TIP the HIVE?** The robot checks before it goes to the
GARDEN (`CHECK_HIVE_TIP`). It waits `AutoConfig.HIVE_CHECK_MS`, then asks the HIVE camera:

| The camera sees | It means | After the GARDEN |
| --- | --- | --- |
| only the same CELL | no TIP | back to the launch spot, launch again, park |
| only our other CELL | TIP (counted for TeleOp: the operator does **not** press left bumper for it) | keep the 4 POLLEN for TeleOp, park (or launch them from the park place: below) |
| no CELL, or both | can't tell | keep the 4 POLLEN for TeleOp, park |
| (camera off or not working) | not checked | the regular flow: back to the launch spot, launch again, park |

Why not launch at the other CELL? It is much farther from our launch spot, and `LAUNCH_RPM` is not
tuned for it. **Without the camera the robot cannot know:** if our first 4 TIP the HIVE, the second
launch misses. To switch the check on: `HardwareNames.USE_HIVE_WEBCAM` (`CAMERA_GUIDE.md`); it only
reads which tags the camera sees. The answer is in the match log: `HIVE_CHECK`.

**Launching from the park place (switched OFF).** After a TIP, the CELL that is up is only about
46 in from our park place. With `AutoConfig.LAUNCH_FROM_PARK_AFTER_TIP = true`, routines 3 and 4
drive from the GARDEN to the park place, turn to that CELL and launch: the robot is then already
parked. It needs the camera (it must SEE the TIP). **Test the shot by hand first**, in TeleOp:

1. Tip the HIVE by hand, and put the robot on the park place (after Auto: driver's B).
2. Operator: left bumper once ("HIVE TIPPED"). Driver: hold right bumper to aim. Operator: right
   trigger.
3. 3 times with 4 POLLEN, RED and BLUE. Watch if the HIVE's frame is in the way.

Most of them go in? Set the switch to true in `AutoConfig.java`. If not, leave it off.

**Routines 3 and 4: time is tight.** If every step used its whole time limit, it would be about
30 s, so keep `START_DELAY_S` at 0. If it gets late, the park-by guard skips the last launch and parks.

**Routine 5: the robot does not see the TIP.** It launches at `AutoConfig.HIVE_TIP_WAIT_S` seconds
after PLAY and believes the HIVE has tipped. Ask our partner how many seconds they need, and add
about 3. The robot has then already counted that TIP: the operator must **not** press left bumper for
it in TeleOp. If the HIVE did NOT tip, the operator presses left bumper once to correct it.

## Adding a step

In the routine's file (`auto/routines/`): 1. A value in `enum Step` (with a comment). 2. A `case`
in `update()`: first loop / done / timeout. 3. A timeout in `AutoConfig`. 4. The step table in
`LLD.md`, section 9.2. Exercise 5 in `FIRST_CHANGES.md` walks through one.

## Adding a routine

Make one only when the ones we have work 3 times in a row, and only one at a time.

1. **Copy** `auto/routines/TemplateRoutine.java`. Name the class after its actions.
2. **Fill in** the steps, the start, the place text (RED and BLUE), the plan text, the park path,
   and `checkMyPaths(...)`: every path, so that INIT draws and checks it.
3. **Name it** in `AutoConfig.Routine`: `<wall>_START`, then every action in order.
4. **Add a `case`** in `BioBuzzAuto.makeRoutine()`.

New places go in `FieldConfig`, never in the routine: other routines and TeleOp share them.
Not measured yet? Add a `..._MEASURED = false` there and return it from `isMeasured()`: that locks it.

## Adding or bending a path

**Line or curve?** Use a line, unless something is in the way.

| | In `FieldPaths` | Example |
| --- | --- | --- |
| Line | `Paths.line(from, to)` | `lineToLoadingZone`: short, nothing in the way |
| Curve | `Paths.curve(from, approach, to)` | `curveToLoadingZone`: a line from the launch spot would hit the HIVE box |

**Bend a curve we have (no code):** press INIT, change `LOADING_APPROACH_X_IN` / `_Y_IN` in the
Dashboard, and watch the drawing. The farther the approach point is from the straight line, the
bigger the bend. The same numbers as the end point = no bend, a straight line. Type good numbers
back into `FieldConfig.java`.

**A new curve (a little code):** for example to a place of your own. The numbers are examples.

```java
// 1. FieldConfig: the bend and the end
public static double MY_PLACE_APPROACH_X_IN = 40;
public static double MY_PLACE_APPROACH_Y_IN = 20;
public static double MY_PLACE_X_IN = 20;
public static double MY_PLACE_Y_IN = 30;
public static double MY_PLACE_HEADING_DEG = 180;

// 2. FieldPaths: copy curveToLoadingZone and change the names
public static Path curveToMyPlace(Pose from, boolean isRed) {
    Pose bend = place(FieldConfig.MY_PLACE_APPROACH_X_IN, FieldConfig.MY_PLACE_APPROACH_Y_IN,
            FieldConfig.MY_PLACE_HEADING_DEG, isRed);
    Pose to = place(FieldConfig.MY_PLACE_X_IN, FieldConfig.MY_PLACE_Y_IN,
            FieldConfig.MY_PLACE_HEADING_DEG, isRed);
    return Paths.curve(from, bend, to).linear(from, to);
}

// 3. The routine: in the step that uses it, and in checkMyPaths(...)
robot.drive.followPath(FieldPaths.curveToMyPlace(robot.drive.getPose(), MatchInfo.isRed()));
```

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
| 1. INIT only | anywhere | BioBuzz Auto: press INIT, **not** PLAY. Pick RED, then BLUE (gamepad 1 D-pad left/right), and each routine (D-pad up/down) | No **PATH WARNING**; the Dashboard field draws every path where you expect |
| 2. On blocks | wheels off the floor, 4 POLLEN in the hopper | Press PLAY. Watch the **Step** line | The steps run in order, the 4 POLLEN launch, the robot stops at DONE (see below: TIMEOUTs are expected here) |
| 3. On the floor, slowly | on the field, robot exactly on the start position | Lower `maxPathSpeed` in `pedro/Constants.java`, run Auto, **put it back** | It leaves, stops on the launch spot facing the upward CELL, launches, parks in our LOADING ZONE; no `TIMEOUT` in the log |
| 4. Full speed | same | Normal speed, each routine, RED and BLUE | Same as step 3, 3 times in a row; POLLEN land in the CELL |
| 5. Auto, then TeleOp | same | Right after Auto, start BioBuzz TeleOp | It says **"Pose from auto ... S2 ready"**; driver A drives to the launch spot |

**On blocks, the robot does not know it is moving.** It finds where it is with the Pinpoint
odometry pods, and on blocks they are off the floor too. So in step 2:
- the drawn robot on the Dashboard field **stays at the start**: it does not follow the path;
- GO_TO_LAUNCH_SPOT never arrives if it has a path to drive: the wheels spin until `DRIVE_TIMEOUT_MS` (4 s),
  then `TIMEOUT:GO_TO_LAUNCH_SPOT`, and Auto goes on to the launch. If INIT said `already there, only turns`,
  it only turns: when the robot already faces the CELL it is done at once, with no TIMEOUT;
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

