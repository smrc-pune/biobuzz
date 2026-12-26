# BioBuzz Robot Code – Start Here

This guide explains how the BioBuzz code is organised and how one loop of the robot
flows through it. Read it before you open any Java file. You do not need to know Java
yet: every file starts with a comment that says what it does in plain English.

> **Keep this guide up to date.** When you add or change a file, update the matching
> section here in the same commit. The "What is built so far" table at the end says
> what exists today. The full design is in `docs/HLD.md` (big picture) and
> `docs/LLD.md` (every file).

## Start here: your first week

Read these four, in this order. You do not need anything else to get started.

| # | Read | Then you can... |
| --- | --- | --- |
| 1 | This guide, sections 1–4 | name the parts of the code and follow one loop through them |
| 2 | `docs/GETTING_STARTED.md` | build the code, put it on the robot and run an OpMode |
| 3 | `docs/FIRST_CHANGES.md` | make five small changes yourself |
| 4 | `docs/CONTROLS.md` | say what every button does |

**When the robot is built:** the first numbers to tune are in `docs/TUNING.md`, "Start here:
the first numbers". Everything else already has a sensible starting value.
**The other guides** are for when you need them (section 12). The ones marked **For mentors**
(the design documents) explain why the code is built this way; you do not need them to start.

---

## 1. The big idea in 60 seconds

The robot runs a **loop**: the same few steps, about 50 times a second, until the
match ends. Nothing in the code ever waits or sleeps. Each pass is a few milliseconds.

Every pass of the loop does three things, always in this order:

```
  1. READ + COMMAND   read the gamepads, tell the robot what you want   (handleDriver(), handleOperator())
  2. UPDATE           every part of the robot takes ONE small step      (robot.update())
  3. SHOW             telemetry on the Driver Station and Dashboard     (t.update())
```

---

## 2. The parts of the code

**Each part only calls the parts below it, never the ones above.**

```
  OpModes          BioBuzzTeleOp, BioBuzzAuto, tests    read gamepads, call robot.intake.toggle() ...
       |
       v
  Robot            Robot.java                           builds everything; update() once per loop
       |                                   |
       v                                   v
  subsystems       intake, shooter, vision         drive/  Drive, DriveToSpot, FieldPaths
  (the menus)      robot.shooter.launch()                   |
       |                |                                   v
       v                v                          ..............................
  state machines --> mechanisms                    : Pedro Pathing (off the     :
  (jobs that take    (Intake, Feeder, Launcher,    : shelf: we never edit it)   :
   time)              HiveCamera, ObjectCamera)    :............................:
                         |
                         v
  ........................................................
  : FTC SDK (off the shelf): motors, servos, sensors,    :
  : cameras, gamepads  ->  Control Hub + Expansion Hub   :
  :......................................................:
```

| Part | Job | Never does |
| --- | --- | --- |
| OpMode | Reads the gamepads, calls subsystem menus (`robot.intake.toggle()`), then `robot.update()` and telemetry | Touch mechanisms or motors |
| Robot | Builds the drive and the subsystems. Updates them once per loop; health, match log, telemetry header | Read gamepads. Know what is inside a subsystem |
| Subsystem | One job of the robot (intake, shooter, vision). OWNS its mechanisms and the state machines that use them. Its methods are the menu OpModes call | Have states of its own. Use another subsystem's mechanism |
| State machine | A job that takes time ("launch": spin up, then feed while the flywheel is fast enough). Gives mechanisms commands | Call another state machine |
| Mechanism | One group of devices, with action words (`collect()`) and questions (`isUpToSpeed()`) | Remember states or wait |
| Drive + FieldPaths | Driving: sticks, paths, where the robot is. The only code that uses Pedro | Decide when to drive a path |
| DriveToSpot | The S2 buttons: the robot drives itself to a spot (`robot.driveToSpot.launchSpot()`). Checks the pose and the HIVE, then starts a path | Drive with the sticks |

**Why subsystems?** Each one is a short file you can read by itself. To find what a
button does, follow the dots: `robot.shooter.launch()` is the `launch` method in
`subsystems/ShooterSubsystem.java`. And because a mechanism belongs to ONE subsystem,
two commands can only fight over a motor inside that one file.

**Why so strict?** Because then a bug can only be in one place.

**Who changes which files.** The first line of every file says which zone it is in.

| Student zone (you will change these) | Mentor zone (read, don't change) |
| --- | --- |
| `configurations/` (except `HealthConfig.java`, `LogConfig.java`), `subsystems/` (except `Subsystem.java`), `mechanisms/` (except `Mechanism.java`), `statemachines/` (except `StateMachine.java`), `teleop/`, `auto/`, `drive/FieldPaths.java`, `drive/DriveToSpot.java`, the "ADD A SUBSYSTEM HERE" spot in `Robot.java`, `testing/` | `subsystems/Subsystem.java`, `mechanisms/Mechanism.java`, `statemachines/StateMachine.java`, `drive/Drive.java`, `helpers/`, `configurations/HealthConfig.java` and `LogConfig.java` (set from match logs), `pedro/` |

---

## 3. Where everything lives

```
teamcode/
  pedro/                    Pedro Pathing Quickstart files. NOT ours: do not move or add files.
    Constants.java          Pedro's robot setup (filled in at drive tuning)
  biobuzz/                  ALL our code
    README.md               this guide
    Robot.java              the whole robot in one object: drive, assists and the subsystems
    configurations/         numbers and names only
      HardwareNames.java      every device name, and the hub and port it plugs into
      DriveConfig.java        stick deadzone, "away from drivers" headings
      FieldConfig.java        every place we drive to (written for RED): starts, launch spot, CELLS, GARDEN
      AutoConfig.java         the Autonomous plan (routine, delay), step time limits, PARK_BY_S
      ControlsConfig.java     trigger threshold, hold times, rumble lengths, button list
      HealthConfig.java       limits for ALERTs (low battery, slow loop, heading jump) and Robot Check
      IntakeConfig.java       intake powers
      FeederConfig.java       the windmill's powers (feed, unjam, hold back) and the HOLD_BACK_ON switch
      LauncherConfig.java     flywheel speed control, the launch speed, launch timing, aim offset
      CameraConfig.java       both cameras: the webcam's size, exposure, mount position; the CELL AprilTag
                              numbers; the HuskyLens's learned colour ids
      LogConfig.java          match log on/off, rows per second, how many files to keep
      TelemetryConfig.java    what shows on screen
      TemplateConfig.java     numbers for the templates (copy it with them)
      FieldCheckConfig.java   field name, home baseline and tolerances for the Field Checks
    drive/
      Drive.java              the drivetrain: sticks, paths, pose (talks to Pedro)
      FieldPaths.java         every path the robot drives by itself
      DriveToSpot.java            the S2 buttons: drive to the launch spot / LOADING ZONE, set pose here
      CameraPoseFix.java      corrects x and y from the HIVE camera when it is safe (Robot runs it)
    subsystems/             the menus OpModes call: robot.intake..., robot.shooter..., robot.vision
      Subsystem.java          what every subsystem has in common (updates, stops, shows, logs its parts)
      IntakeSubsystem.java    owns Intake: toggle(), collect(), reverse(), stop()
      ShooterSubsystem.java   owns Feeder + Launcher + LaunchStateMachine: launch(), spinUp(), aim
      VisionSubsystem.java    owns HiveCamera and ObjectCamera, each optional (answers questions only)
    mechanisms/
      Mechanism.java          what every mechanism has in common (FAULTED safety)
      Intake.java             the roller + 2 side wheels that pick up balls
      Feeder.java             the windmill that pushes balls into the flywheel
      Launcher.java           the flywheel: spins up to the one launch speed
      HiveCamera.java         USB webcam looking up at the CELL tags: where the robot is (answers only)
      ObjectCamera.java       HuskyLens: red NECTAR, blue NECTAR, POLLEN by colour (answers only)
    statemachines/
      StateMachine.java       what every state machine has in common (base class, like Mechanism)
      LaunchStateMachine.java "launch": spin up, feed while fast enough, until empty
    teleop/
      BioBuzzTeleOp.java      the match TeleOp: both gamepad maps (S1 and S2)
    auto/
      BioBuzzAuto.java        the match Autonomous (S3): pick a routine, delay, run it, PARK
      routines/               one file for each Autonomous routine
        AutoRoutine.java                    what every routine has in common (base class)
        LaunchLoadingZoneParkRoutine.java   normal: launch 4, then park
        LoadingZoneParkRoutine.java         backup: no launch, only park
        LaunchGardenCollectLaunchLoadingZoneParkRoutine.java   launch, collect our GARDEN, launch again (not after a TIP)
        WaitHiveTipLaunchLoadingZoneParkRoutine.java           launch from the far wall after our partner's TIP
        TemplateRoutine.java                copy it to make a new routine
    testing/
      DriveTest.java          "Test: Drive" – drive only, to check the drivetrain
      PartsTest.java          "Test: Parts" – move one motor or servo (also continuous) at a time
      RobotCheck.java         "Robot Check" – the one-minute check before every match
      LogViewer.java          "Log Viewer" – summaries of the last 10 match logs
      IntakeTest.java, FeederTest.java, LauncherTest.java   one mechanism each
      FlywheelPidfTuning.java   "Tuning: Flywheel PIDF" – measure the flywheel: F, a starting P, full-power time
      HiveCameraTest.java     "Test: HIVE Camera" – the webcam: CELL tags, where the robot is
      ObjectCameraTest.java   "Test: Object Camera" – the HuskyLens: NECTAR and POLLEN colours
      LaunchTest.java         "Test: Launch Sequence" – with real POLLEN; measures the drop
    fieldchecks/            "Field Check 01" ... "Field Check 13": is our tuning still good on THIS field?
    template/               files to COPY when you add something new
      TemplateSubsystem.java      a subsystem that owns one mechanism and one state machine
      TemplateMechanism.java      a mechanism with one motor
      TemplateStateMachine.java   a state machine with the four sections
      TemplateMechanismTest.java  a test OpMode for one mechanism (hidden with @Disabled)
    helpers/                tools (see section 8)
    docs/                   requirements, design documents, guides (see section 12)
```

**How a mechanism finds its devices.** The robot has two hubs: the **Control Hub**
(drive motors, Pinpoint) and the **Expansion Hub** (most mechanism motors). Each
mechanism gets its devices with the normal SDK call and a name from `HardwareNames`:

```java
roller = hardwareMap.get(DcMotorEx.class, HardwareNames.MOTOR_INTAKE);
```

The comment next to each name in `HardwareNames.java` says which hub and port it uses,
so that file is also our wiring sheet. Our robot is the goBILDA StarterBot, so we use
goBILDA's names (`left_front_drive`, `intake`, `windmillServo`, ...). The windmill and
the two intake side wheels are **continuous** servos: in the Robot Controller app,
configure them as "Continuous Rotation Servo".

---

## 4. One loop, step by step

This is the most useful thing in this guide. When something goes wrong, follow the
same path and look at each step.

### "The driver pushes the stick" (S1)

```
BioBuzzTeleOp.loop()
 |
 |-- handleDriver()
 |     driver.areSticksMoved()                          READ: a stick is pushed (tiny values = 0)
 |     robot.drive.driveWithSticks(fwd, right, turn)    COMMAND: Drive turns the stick direction to
 |                                                      match the field, then tells Pedro
 |-- handleOperator()                                   (gamepad 2: mechanisms)
 |
 |-- robot.update()                                     UPDATE
 |     every subsystem's update()                       intake, shooter, vision take one step
 |     drive.update()                                   Pedro reads the Pinpoint and
 |                                                      sets the four motor powers
 |-- showTelemetry()                                    SHOW
       robot.addTelemetry(t), t.update()                header line, drive mode, pose,
                                                        field drawing on the Dashboard
```

### "The driver presses A" (S2: drive to our launch spot)

1. `handleDriver()` reads `driver.isAPressed()` once and keeps the answer.
2. It calls `robot.driveToSpot.launchSpot()` (in `drive/DriveToSpot.java`). It checks two things:
   - Is the robot's position known? If not: refused, a warning on screen, a short rumble.
   - Would the path hit the HIVE? If so: refused the same way.
3. Otherwise `FieldPaths.lineTo(...)` makes a straight path from where the robot
   is, and `drive.followPath(...)` starts it. Pedro drives it, then holds the robot still.
   Already at the spot (`DriveConfig.MIN_PATH_IN`)? No path: the robot only turns to face
   the launch heading (Pedro stops with an error on a path of zero length).
4. Each loop after that, the sticks are not used while the robot drives itself...
5. ...until the driver moves **any** stick: then `driveWithSticks(...)` runs again and
   the driver has the robot back, in the same loop.

### "The operator pulls the right trigger" (launch)

```
BioBuzzTeleOp.handleOperator()
 |     operator.isRightTriggerPressed()                 READ (once per pull)
 |     robot.shooter.launch()                           COMMAND (subsystems/ShooterSubsystem.java)
 |        launchStateMachine.start()                    the state machine: IDLE -> SPINNING_UP
 |-- robot.update()
 |     0. shooter.setIntakeOn(...)   intake on: the windmill turns slowly backwards (not during a launch)
 |     1. intake.update()       the roller and side wheels
 |     2. shooter.update()      first its state machine, then its mechanisms:
 |          launchStateMachine.update()   SPINNING_UP: launcher.spinUp()  (to LAUNCH_RPM)
 |                                        and feeder.holdBack(): no ball touches the flywheel yet
 |                                        ... up to speed -> FEEDING: feeder.feed() (windmill turns)
 |                                        ... too slow -> SPINNING_UP: feeder.hold(), then FEEDING again
 |                                        ... fed FEED_TOTAL_MS in total -> IDLE "hopper empty"
 |          feeder, launcher runUpdate()  the launcher reads its speed
 |     3. vision.update()       the cameras read
 |     4. drive.update()
```

### "The driver presses Y"

Y means "the robot is facing away from the drivers right now". `robot.drive.resetHeading()`
sets the heading to the "away" angle in `DriveConfig` and turns field-centric back on.

---

## 5. The life of an OpMode

An OpMode is a program you pick on the Driver Station. The FTC SDK calls its
methods for us, at these moments:

```
 press INIT ──> init()          ONCE: build the Robot. Nothing may move!
                init_loop()     OVER AND OVER until PLAY: pick the alliance here
 press PLAY ──> start()         ONCE: start the clock and the match log; alliance and starting pose
                loop()          OVER AND OVER: this is the match (section 4)
 press STOP ──> stop()          ONCE: every mechanism to a safe state; close the match log
```

| Step | What BioBuzzTeleOp does |
| --- | --- |
| `init()` | Builds the `Robot`. |
| `init_loop()` | Gamepad 1 D-pad left/right switches the alliance (RED / BLUE). Shows the battery voltage ("LOW - swap the battery" under 12.0 V) and whether there is a position from Autonomous. |
| `start()` | `robot.startMatch(...)`: starts the 2:00 clock, the health checks and the match log. Tells Drive the alliance. With a position from Auto: S2 ready. Without: S1 only, and the robot is assumed to face away from the drivers. |
| `loop()` | `handleDriver()`, `handleOperator()`, `robot.update()`, `rumbleForEvents()`, telemetry. |
| `stop()` | `robot.endMatch()`: every mechanism safe, then the log's `# END` line. |

---

## 6. Driving: S1 and S2

**Field-centric** (the normal mode): push the stick away from you and the robot moves
away from you, whichever way it is facing. **Robot-centric**: "forward" is the robot's
own front. Used only when the driver presses X, or when the heading can't be trusted.

| Stage | Who drives |
| --- | --- |
| **S1 Manual** | The driver, with the sticks |
| **S2 Assisted** | The driver, plus A and B: the robot drives itself to a fixed place. **Any stick takes the robot back** |
| S3 Autonomous | The robot, in BioBuzz Auto (section 6a) |

S2 needs to know where the robot is. After Autonomous it does. If Autonomous did not run,
TeleOp starts as **S1 only** (the header says so). To turn the assists on: drive into our
**reset corner** (back against our wall, side against the far wall) and hold D-pad left
for 1 second. The gamepad buzzes and the header says "S2 ready".

| Gamepad 1 | Action |
| --- | --- |
| Left stick | Move |
| Right stick X | Turn |
| Y | "Robot faces away from the drivers now" – resets the heading, field-centric on |
| X | Switch field-centric / robot-centric |
| A | S2: drive to our launch spot |
| B | S2: drive to our LOADING ZONE |
| D-pad left (hold 1 s) | Set pose here (robot in our reset corner) |
| Back / Share | Mark this moment in the match log ("something odd just happened") |
| D-pad left/right (INIT only) | Switch alliance RED / BLUE |

| Gamepad 2 | Action |
| --- | --- |
| A | Intake on / off |
| B (hold) | Spit out (reverse the intake); also how opponent NECTAR goes back out |
| X (hold) | Unjam: the windmill turns backwards to free a stuck POLLEN. Stops a launch: let go, then launch again |
| Right trigger | Launch: empty the hopper (they land best from our launch spot: driver's A) |
| Y | Spin the launcher up early |
| Left bumper | "Our HIVE just TIPPED": the other CELL faces up now |
| D-pad down | Stop all mechanisms |
| Back / Share | Mark this moment in the match log |

Gamepad 1 also has **right bumper (hold) = aim**: keep moving with the left stick while
the robot turns to face the upward CELL (needs S2: the position must be known).

**Rumbles:** a long buzz on both gamepads = an urgent ALERT (read the screen). Both buzz
at 1:00 left; gamepad 1 buzzes at 0:20 left: time to PARK.

All places are written **for RED** in `configurations/FieldConfig.java`. For BLUE,
`FieldPaths.place(...)` turns them half a turn around the middle of the field.

---

## 6a. Autonomous (S3)

`auto/BioBuzzAuto.java` is a list of steps, written like a state machine. It is the same for
every match:

```
WAIT_DELAY -> RUN_ROUTINE -> PARK -> DONE
                  |
                  +-- the routine you picked: one file in auto/routines/
                      1  NEAR_WALL_START_LAUNCH_LOADING_ZONE_PARK   normal
                           GO_TO_LAUNCH_SPOT -> LAUNCH
                      2  ALLIANCE_WALL_START_LOADING_ZONE_PARK      backup, no launch
                      3  NEAR_WALL_START_LAUNCH_GARDEN_COLLECT_LAUNCH_LOADING_ZONE_PARK
                      4  FAR_WALL_START_WAIT_HIVE_TIP_LAUNCH_LOADING_ZONE_PARK   after our partner's TIP
```

**Pictures of all four**, RED and BLUE: [`docs/AUTO_GUIDE.md`](docs/AUTO_GUIDE.md#pictures-of-the-routines).

**What the walls mean** (named from our side, so true for RED and BLUE):

| Name | Which wall | RED | BLUE |
| --- | --- | --- | --- |
| `NEAR_WALL` | the wall our GARDEN runs along | audience side | opposite the audience |
| `FAR_WALL` | the wall across from it | opposite the audience | audience side |
| `ALLIANCE_WALL` | the wall our drivers stand behind | red wall (left) | blue wall (right) |

Each step starts something on its first loop (a path, a launch), waits until it is done,
and gives up after its time limit in `AutoConfig` (a `TIMEOUT` line in the match log).
At `AutoConfig.PARK_BY_S` the robot goes to PARK whatever it is doing.

**Before the match** ask our partner: "Can we have the side with our GARDEN?" Yes = routine 1 (or 3),
no = routine 2 (or 4). Check 3 and 4 on the field first (`docs/AUTO_GUIDE.md`). **In INIT**, gamepad 1 picks the alliance (D-pad left/right) and the routine
(D-pad up/down). Then read the screen: `PLACE ROBOT` says which wall, and a **PATH WARNING**
means a path would leave our side or hit the HIVE. The paths are drawn on the Dashboard field.
Place the robot exactly at its start. The choice stays for the next match, so check it every time.
At the end, Auto saves its pose, so TeleOp starts in S2. New routines and paths:
`docs/AUTO_GUIDE.md`.

---

## 7. Subsystems, mechanisms and state machines

**A subsystem** is one file in `subsystems/` that `extends Subsystem`: one job of the
robot. Its constructor starts with `super("intake")`: that runs the `Subsystem` constructor
and gives the subsystem the name you see in telemetry, logs and fault messages (it must be
the first line). Then it says what it OWNS, with `addMechanism(...)` and
`addStateMachine(...)`. Its public methods are the **menu** OpModes call
(`robot.shooter.launch()`). `Subsystem` does the rest: every loop it updates its state
machines, then its mechanisms; `stop()` cancels and stops them all; it shows and logs
them. A subsystem has no states of its own, and never touches another subsystem's
mechanisms. If a menu command and a state machine use the same mechanism, the command
cancels the state machine first (only that one file has to know).

```
  ShooterSubsystem  (the menu: launch(), cancelLaunch(), spinUp(), isLaunching() ...)
     owns  Feeder, Launcher                     mechanisms: action words + questions
     owns  LaunchStateMachine                   a job that takes time; uses Feeder + Launcher
```

**A mechanism** is one file in `mechanisms/` that `extends Mechanism`. It has action
words and questions, and fills in up to three methods: `update()` (every loop),
`stop()` (safe state) and `addDetails(t)` (telemetry). A verb like `collect()` only
remembers what was asked; `update()` looks the power or speed up in its Config file EVERY
loop and sends it if it changed. That way a number changed in the Dashboard is used at once,
not only the next time a button is pressed. If it hits an error, it is marked
**FAULTED** and stops, and the rest of the robot keeps running.

**A state machine** is one file in `statemachines/` for a job that takes time. It
`extends StateMachine`, just as a mechanism `extends Mechanism`, and fills in `update()`,
`cancel()`, `isBusy()`, `addTelemetry()` and `addLogData()` with `@Override`, so its
subsystem can run any state machine the same way. Fill in all five (the template has them). A **state**
is what it is doing right now; it changes state only in `goTo(state, "reason")`. Every file
has the same four sections: 1. the list of states, 2. commands (`start()`, `cancel()`),
3. `update()` with `// DO`, `// CHECK`, `// GO` in each state, 4. bookkeeping (`isBusy()`,
telemetry). It waits with a `StateTimer` (`timer.isTimeUp(500)`), never by sleeping, and
every waiting state has a timeout.

**Today's robot:** three subsystems. `intake` owns Intake; `shooter` owns Feeder, Launcher
and `LaunchStateMachine` (the one state machine); `vision` owns up to two cameras: HiveCamera
(a USB webcam looking up at the CELL tags) and ObjectCamera (the HuskyLens, NECTAR and POLLEN
colours). Each has its own test OpMode in `testing/` (Test: HIVE Camera, Test: Object Camera).
**Each camera is optional:** while its switch in `HardwareNames` (`USE_HIVE_WEBCAM`,
`USE_OBJECT_HUSKYLENS`) is `false`, the code never looks for it, so every OpMode runs without it.
When it is `true` but the camera is missing or not answering at INIT, it is marked FAULTED and
the robot still runs. Setting them up: `docs/CAMERA_GUIDE.md`.
Each mechanism's telemetry has an on/off switch in `TelemetryConfig` (its `isTelemetryOn()`).
**Which CELL is up:** `MatchInfo` remembers it; the operator's left bumper flips it at each
TIP. The aim button follows the upward CELL. The launcher has ONE speed
(`LauncherConfig.LAUNCH_RPM`), tuned from our launch spot.

**To add one**, copy the files in `template/` and follow `docs/HOW_TO_ADD_A_MECHANISM.md`.
A new mechanism or state machine usually goes into an EXISTING subsystem (one
`addMechanism(...)` line and a menu method there); `Robot.java` does not change. Only a new
job of the robot gets a new subsystem, at the `ADD A SUBSYSTEM HERE` spot in `Robot.java`.

**Every `if` and every method gets braces on their own lines.** Even when only one line runs,
write it with `{` and `}` and the body on its own line, like every file in this folder:

```java
if (isFaulted()) {
    return;
}

public boolean isOn() {
    return intake.isCollecting();
}
```

That way you can always see what the `if` controls, and adding a second line later cannot
break it.

---

## 8. The helpers

| Helper | What it is for |
| --- | --- |
| `StateTimer` | Stopwatch for "how long have we been in this state?" |
| `StateLog` | Remembers changes and warnings; shows them on telemetry |
| `GamepadInput` | Reads one gamepad. `isAPressed()` = once per press, `isAHeld()` = every loop while held, `wasBReleased()` = once when let go, `isDpadLeftHeldFor(1000)` = once after holding 1 s. Sticks have the deadzone applied |
| `AllianceColor` | The two alliances as an `enum`: `AllianceColor.RED`, `AllianceColor.BLUE` |
| `MatchInfo` | `MatchInfo.alliance` (RED until chosen), and the HIVE: which CELL is up, TIPS – kept from Auto into TeleOp |
| `PoseMemory` | Carries the robot's position from Autonomous into TeleOp |
| `DashboardTelemetry` | One telemetry that shows on the Driver Station AND FTC Dashboard |
| `FieldDrawing` | Draws the robot, its path and the upward CELL on the Dashboard field (BioBuzz field picture); `graph(...)` adds numbers to the Dashboard graph |
| `BatteryMonitor` | The battery's real voltage, measured by the hubs (the lowest of the two), read at most every 100 ms |
| `MatchClock` | Match time left. Robot owns one: `robot.clock.getTimeLeftText()` = "1:42" |
| `HealthMonitor` | Watches loop time, battery, the Pinpoint and the heading every loop, and raises ALERTs |
| `Alerts` | `Alerts.raise("text", urgent)`: shows under the header, goes in the log; urgent = rumble |
| `MatchLogger` | Writes every run to a CSV file (see below) |
| `LogSummary` | Reads one log file and sums it up (for Log Viewer) |
| `FieldCheckHelper` | What every Field Check shares: PASS / WARN / FAIL grades, results kept for the Summary, FIELDCHECK events in the log |

**The match log.** Every run of BioBuzz TeleOp writes a file to
`/sdcard/FIRST/data/biobuzz-logs/` on the Control Hub, named by time, OpMode and alliance,
for example `2026-10-18_14-32-05_BioBuzzTeleOp_RED.csv`. It has 20 DATA rows a second
(pose, heading, battery, loop time, sticks, Pinpoint status, ...) and an EVENT row for
everything that happens (changes, warnings, ALERTs, assists, MARK presses). A file that
does not end with `# END` means the OpMode crashed or the robot lost power. Copy the
files to a laptop with Android Studio's Device Explorer and open them in a spreadsheet.
To log a value from a new mechanism, fill in its `addLogValues()`.
**Edge detection (important!).** The loop is much faster than your finger. If the
code asked "is A down?", one press would count dozens of times. `isAPressed()` is
true only on the one loop when the button goes from up to down. Read each button
**once per loop** into a local `boolean`, then use that variable.

---

## 9. What is built so far

| Step | What | Status |
| --- | --- | --- |
| 1 | Repository, Gradle (FTC Dashboard) | Done |
| 2 | Helpers: StateTimer, StateLog, GamepadInput, AllianceColor, MatchInfo, PoseMemory, DashboardTelemetry, FieldDrawing | Done |
| 3 | New design (Requirements v2.3): Robot, Drive, FieldPaths, Mechanism, BioBuzzTeleOp with S1 and S2, Test: Drive | Done (not yet run on the robot; FieldConfig places are first guesses) |
| 4 | Match log, match clock, ALERTs; health checks: loop time, low battery, Pinpoint, heading jump (Requirements v2.6) | Done (not yet run on the robot) |
| 5 | Robot Check, Test: Parts, Log Viewer, templates | Done (not yet run on the robot) |
| 6 | Field Checks 01–13, FieldCheckHelper, FieldCheckConfig | Done (no home baseline recorded yet). Hidden from the Driver Station for now (`@Disabled`, 2026-12-08) |
| 7 | Autonomous (S3): BioBuzzAuto, AutoConfig, start positions, GARDEN and auto paths, own-side and HIVE checks at INIT, park-by guard | Done (places in FieldConfig are guesses from the field picture) |
| 8 | Mechanisms: Intake, Feeder, Launcher, HIVE camera, front camera; LaunchStateMachine; aim button; gamepad 2 map; one test each | Done (device names, ports and numbers are first guesses: TODO(BioBuzz)) |
| 9 | Guides (section 12), TROUBLESHOOTING.md, HLD/LLD updated, UPSTREAM.md, tools/plot_match.py | Done |
| 10 | Subsystems (Requirements v2.8): `Robot` split into `intake`, `shooter`, `vision` and `assists`; `Subsystem` and `StateMachine` base classes, `TemplateSubsystem` | Done (OpModes now call `robot.shooter.launch(4)`, ...) |
| 11 | Easier to read (Requirements v2.9): `Assists` renamed `DriveToSpot` (`robot.driveToSpot.launchSpot()`; "set pose here" is now `robot.drive.setPoseAtResetCorner()`); every `if` / `else` and every method has `{ }` on its own lines | Done |
| 12 | One launch speed (Requirements v2.11): `LauncherConfig.LAUNCH_RPM` replaces the speed-by-distance table, tuned from our launch spot; `launcher.spinUp()` | Done (the table is a future improvement: `docs/LLD.md`, section 14) |
| 13 | Simpler (Requirements v2.12): ONE camera, the HuskyLens looking up at the CELL tags (the webcam is gone: BIOBUZZ has tags only under the CELLS); Auto has one plan (leave, launch 4, park); fewer telemetry lines at first (intake, feeder, camera and history off) | Done |
| 14 | Easier to start (Requirements v2.13): a "Start here" reading order at the top of this guide; "Start here: the first numbers" in `docs/TUNING.md`; the design documents marked **For mentors**; `HealthConfig` and `LogConfig` moved to the mentor zone | Done |
| 15 | CELL AprilTags (Requirements v2.14): the manual's numbers in `CameraConfig` (red 30–33 / 34–37, blue 38–41 / 42–45), which tag to train as each HuskyLens ID, and Test: Camera names the CELL it sees | Done |
| 17 | Two cameras, each optional (Requirements v2.16, `docs/DESIGN-REVIEW.md` section 15): the HIVE camera is a USB webcam (ours: Arducam OV9281) reading the CELL tag groups with the SDK, answering where the robot is under our upward CELL; the HuskyLens becomes the object camera (red NECTAR, blue NECTAR, POLLEN); a switch for each in `HardwareNames`; Test: Camera and Field Checks 01 and 12 cover both. **Robot configuration: `hiveCamera` is now a Webcam, the HuskyLens is `objectCamera`** | Done (not yet run on the robot; both switched off until fitted) |
| 18 | The camera position fix (Requirements v2.17, GR14): `drive/CameraPoseFix.java`, called by `Robot.update()`, corrects x and y from the HIVE camera when the robot is nearly still and every limit in `CameraConfig` (`FIX_*`) holds; events `POSE_FIX`, `POSE_FIX_REFUSED`, `CELL_MISMATCH` | Done (not yet run on the robot; off until the webcam is calibrated: `WEBCAM_CALIBRATED`) |
| 16 | The real robot (Requirements v2.15): the goBILDA StarterBot with mecanum wheels. goBILDA's device names; intake side wheels; the windmill feeder on a continuous servo, so `robot.shooter.launch(4)` becomes `robot.shooter.launch()`; Pinpoint + pods being added (`docs/DESIGN-REVIEW.md`, section 14) | In progress: design decided; `HardwareNames` has goBILDA's names and the 3 continuous servos; Test: Parts spins continuous servos (left stick); the intake runs its two side wheels with the roller (`IntakeConfig.SIDE_*`); the feeder is the windmill on a continuous servo, `robot.shooter.launch()` feeds while the flywheel is fast enough for `FEED_TOTAL_MS`, launcher numbers from goBILDA; Field Check 11 also runs a launch (the windmill turns); all guides updated. Next: on the robot (`NEW_ROBOT_CHECKLIST.md`) |
| 19 | One test per camera: Test: Camera is split into **Test: HIVE Camera** (`testing/HiveCameraTest.java`, the webcam) and **Test: Object Camera** (`testing/ObjectCameraTest.java`, the HuskyLens), so each camera is checked on its own | Done |
| 20 | Hold back: the windmill turns slowly backwards while the intake is on and while the flywheel speeds up for the first ball, so no POLLEN is thrown too early. Switch `FeederConfig.HOLD_BACK_ON` (on), power `HOLD_BACK_POWER`; try it with Test: Feeder (hold X). Operator's **X (hold) = unjam** in BioBuzz TeleOp | Done (not yet run on the robot) |
| 21 | Autonomous routines (Requirements v2.18, `docs/DESIGN-REVIEW.md` section 16): one OpMode, one file per routine in `auto/routines/`, picked in INIT. Four routines: launch + park; park only; launch, collect our GARDEN, launch again; launch from the far wall after a TIP. Check the last two on the field first (`docs/AUTO_GUIDE.md`, "Checking routines 3 and 4") | Done (not yet run on the robot) |

**Releases** (tags on `master`; how they are made: Requirements, "Branches and releases")

| Tag | Date | What |
| --- | --- | --- |
| `v0.1` | 2026-10-24 | First student version: steps 1–11, Pedro 3.0.2. Not run on the robot yet |
| `v0.1.1` | 2026-10-24 | The repository's own front page (`.github/README.md`). Docs only |
| `v0.1.2` | 2026-10-24 | Every decision from Oct 23–24 written into the design docs (Requirements v2.10, design review section 10). Docs only |
| `v0.1.3` | 2026-10-26 | One launch speed: `LauncherConfig.LAUNCH_RPM`, tuned from our launch spot, replaces the speed-by-distance table (Requirements v2.11, design review section 11). Not run on the robot yet |
| `v0.1.4` | 2026-10-26 | Simpler: one camera (the HuskyLens looking up at the CELL tags; the webcam is removed), one Auto plan (leave, launch 4, park), fewer telemetry lines at first (Requirements v2.12, design review section 12). Not run on the robot yet |
| `v0.1.5` | 2026-10-26 | Easier to start: a "Start here" reading order, "the first numbers" in `TUNING.md`, the design documents marked For mentors, `HealthConfig` and `LogConfig` in the mentor zone (Requirements v2.13, design review section 13). Docs and comments only |
| `v0.1.6` | 2026-10-26 | The CELL AprilTag numbers from the manual (TU06, 9.9) in `CameraConfig`, which tag to train as each HuskyLens ID, and Test: Camera names the CELL it sees (Requirements v2.14). Not run on the robot yet |
| `v0.1.7` | 2026-11-16 | Quickstart update: Pedro's tuning library 1.0.1 → 1.0.3 (the Tuning OpModes); Pedro stays 3.0.2. No team code changed. Not run on the robot yet |
| `v0.2` | 2026-11-16 | The real robot: the goBILDA StarterBot with mecanum wheels (Requirements v2.15, design review section 14). goBILDA's device names; the intake's two side wheels; the windmill feeder on a continuous servo, so `robot.shooter.launch(4)` is now `robot.shooter.launch()`, which feeds while the flywheel is fast enough; launcher numbers from goBILDA; Test: Parts spins continuous servos; Field Check 11 runs a launch. **Configure the 3 servos as Continuous Rotation Servo.** Not run on the robot yet |
| `v0.2.1` | 2026-12-07 | First robot tests. **Live tuning works:** numbers changed in FTC Dashboard's Configuration panel are used at once (the Dashboard is now Slothboard, because Pedro's tuning library brings in Sloth; mechanisms read their Config every loop, so you don't press the button again). Pedro's drive numbers from the first calibration in `pedro/Constants.java`; device names from our Driver Station configuration in `HardwareNames`; the trialbot folder removed (it did not compile). **Pull, build once with internet, then deploy** |
| `v0.3` | 2026-12-08 | **Two optional cameras** (Requirements v2.16–v2.17, design review section 15): the HIVE camera is now a USB webcam (ours: Arducam OV9281) that reads the CELL tags and **corrects the robot's x and y** when it is nearly still (`drive/CameraPoseFix.java`, strict limits in `CameraConfig`); the HuskyLens is now the object camera (red NECTAR, blue NECTAR, POLLEN). Each has a switch in `HardwareNames` (`USE_HIVE_WEBCAM`, `USE_OBJECT_HUSKYLENS`), both **off**; the position fix also waits for `WEBCAM_CALIBRATED`. Test: Camera shows both. **Robot configuration: `hiveCamera` is now a Webcam; rename the HuskyLens `objectCamera`.** The Field Checks are hidden from the Driver Station for now (`@Disabled`). The feeder windmill is not reversed. Cameras not run on the robot yet |
| `v0.3.1` | 2026-12-08 | `pedro/Constants.java` reads the drive motor names, their directions and the Pinpoint name from `HardwareNames`: flip a `MOTOR_DRIVE_..._REVERSED` there and both Pedro and Robot Check follow. Same values as before, so the robot drives the same |
| `v0.3.2` | 2026-12-08 | Intake directions from the robot: `MOTOR_INTAKE_REVERSED` and `SERVO_INTAKE_LEFT_REVERSED` now `true`, `SERVO_INTAKE_RIGHT_REVERSED` now `false` (`HardwareNames`) |
| `v0.3.3` | 2026-12-10 | One test per camera: Test: Camera is split into **Test: HIVE Camera** (the webcam, `testing/HiveCameraTest.java`) and **Test: Object Camera** (the HuskyLens, `testing/ObjectCameraTest.java`), so each camera is checked on its own. The guides name the right test |
| `v0.3.4` | 2026-12-10 | The HIVE webcam picture size is now 640 x 480 (`CameraConfig.WEBCAM_HEIGHT_PX` 400 → 480) |
| `v0.3.5` | 2026-12-13 | Pedro Quickstart tuner fixes (`369b4dc`): the Pinpoint tuner can measure the pod offsets by spinning the robot itself, and checks for swapped pods. Only the tuners changed; the drive numbers in `pedro/Constants.java` are the same. Re-run the Pinpoint offsets step once to confirm our offsets (see `UPSTREAM.md`) |
| `v0.3.6` | 2026-12-14 | Two tests renamed so the name says what they test: Test: Launcher is now **Test: Flywheel** (`testing/LauncherTest.java`) and Test: Launch is now **Test: Launch state machine** (`testing/LaunchTest.java`). The guides use the new names |
| `v0.3.7` | 2026-12-14 | New guide **`docs/PIDF_TUNING.md`**: tune the flywheel's PIDF step by step with Test: Flywheel. Flywheel PIDF starting numbers from REV's formulas: `LauncherConfig.SPEED_P/I/D/F` 1.30 / 0.13 / 0 / 13.00 (were 40 / 0 / 0 / 12.5). Launch speed `LAUNCH_RPM` 4500, `MIN_FEED_RPM` 4250 (were 2680 and 2570). Not checked on the robot yet: test with Test: Flywheel and Test: Launch state machine |
| `v0.3.8` | 2026-12-14 | New OpMode **Tuning: Flywheel PIDF** (`testing/FlywheelPidfTuning.java`, its own "Tuning" group): X runs the flywheel at full power and measures its top speed, B stops; it shows `SPEED_F`, `SPEED_P`, `SPEED_I`, `SPEED_D` from REV's formulas to type into `LauncherConfig`, and adds each measurement to `/sdcard/FIRST/data/biobuzz-tuning/pidf_tuning.csv`. `PIDF_TUNING.md`: "Manual tuning" (as before), then "Tuning with the OpMode". Not run on the robot yet |
| `v0.3.9` | 2026-12-17 | Two tests renamed: Test: Flywheel is now **Test: Flywheel Speed** (`testing/LauncherTest.java`) and Test: Launch state machine is now **Test: Launch Sequence** (`testing/LaunchTest.java`); the guides use the new names. **Test: Flywheel Speed** times each spin-up (B, then A): the time to `LAUNCH_RPM`, a CHECK line when slower than `SPIN_UP_TIMEOUT_MS`, the top RPM and overshoot; each run is a `SPIN_UP` event in the match log and one row in `/sdcard/FIRST/data/biobuzz-tuning/spin_up.csv` (kept, never deleted). **Tuning: Flywheel PIDF** also shows the full-power time to `LAUNCH_RPM` and the battery's lowest and highest, and gives I = 0 (new `pidf_tuning.csv` columns; an older file is renamed `pidf_tuning_old_<date>.csv`). `LauncherConfig` numbers unchanged. Not run on the robot yet |
| `v0.3.10` | 2026-12-22 | New guide **`docs/LAUNCH_SEQUENCE_GUIDE.md`**: a launch step by step (the 4-POLLEN timeline), every launch number (too low / too high), how they work together (the start line `LAUNCH_RPM − SPEED_TOLERANCE_RPM` against the stop line `MIN_FEED_RPM`, with examples), the tuning order and a symptom table keyed to the log reasons. `MIN_FEED_RPM` advice is now about 250 below `LAUNCH_RPM` (was 100). **Test: Launch Sequence** measures each dip below the start line during a launch: lowest RPM, drop and recovery time on telemetry, the biggest drop against the gap, and one `DROP` event per dip in the match log. `LauncherConfig` numbers unchanged. Not run on the robot yet |
| `v0.3.11` | 2026-12-22 | Flywheel numbers tuned on the robot (2026-12-19): `LauncherConfig` PIDF 1.145 / 0 / 0 / 11.45, `IDLE_RPM` 5500, `LAUNCH_RPM` 6000. **`MIN_FEED_RPM` 5750** (was 5900, the same as the start line 6000 − 100, so the windmill stopped after every POLLEN). `LAUNCH_SEQUENCE_GUIDE.md` uses these numbers, with the 5900 case as an example. Note: F 11.45 means a top speed of about 6100 RPM, so 6000 leaves little room to recover after a POLLEN: measure the drop with Test: Launch Sequence |
| `v0.3.12` | 2026-12-22 | `docs/AUTO_GUIDE.md`, **"Testing Autonomous"**: what must be done first (drive tuning, measured poses, the launch), then five steps: INIT only, on blocks, on the floor slowly, full speed, Auto then TeleOp. **On blocks** the odometry pods are off the floor too, so the drawn robot stays at the start and `TIMEOUT:LEAVE` and `TIMEOUT:PARK` are expected (the guides said the robot follows the path). `NEW_ROBOT_CHECKLIST.md` step 12 updated. Docs only |
| `v0.3.13` | 2026-12-23 | `docs/AUTO_GUIDE.md`, **"Every FieldConfig setting"**: a table per group (start positions, launch spot, LOADING ZONE park, CELLs, safety limits, TeleOp-only) with the current number and what it moves; Auto ignores `LAUNCH_SPOT_HEADING_DEG` (it aims at the upward CELL). **"Choosing the start position"**: `AutoConfig.START` (file or Dashboard, not the gamepad) plus the INIT alliance pick; the robot believes the `START_...` numbers, so place it exactly. A PATH WARNING does not stop Auto; TeleOp A/B check only the HIVE box. Docs only |
| `v0.3.14` | 2026-12-23 | Pedro Quickstart merged to `d06a187` (PR #161, logged in `UPSTREAM.md`): the Foresight tuner's braking steps run 10 trials (was 5), forward braking up to full power (0.35–1.0), strafe 0.4–1.0, and no longer stop on a trial that braked under 0.5 in. Only `pedro/procedures/ForesightTuner.java` changed; our `Constants.java`, `Tuning.java` and team code unchanged. Not run on the robot |
| `v0.3.15` | 2026-12-24 | Numbers the team changed on 2026-12-22 and 2026-12-23. `LauncherConfig`: PIDF 1.162 / 0 / 0 / 11.62, `LAUNCH_RPM` 4400 (was 6000), `MIN_FEED_RPM` 4150, `IDLE_RPM` 4000, `FEED_TOTAL_MS` 4000 (was 2000). `FieldConfig` (RED): `START_NEAR_GARDEN` 58, 10, 90° (back on the **audience wall** now), launch spot 58, 11, 90°, LOADING ZONE approach 10, 48 and park 10, 106, 90°. `docs/AUTO_GUIDE.md` tables and field drawing match these numbers. Check on the robot: from `WALL_NEAR_GARDEN` the launch spot is only 1 in from the start, so make sure LEAVE finishes |
| `v0.3.16` | 2026-12-24 | New guide **`docs/PEDRO_TUNING.md`**: drive tuning, split out of `TUNING.md`, with a table of the two odometry pods and three checks for "y looks flipped". The numbers in `LAUNCH_SEQUENCE_GUIDE.md` and `AUTO_GUIDE.md` are now marked as examples: the real ones are in the config files. Guides only: the robot runs the same (the "DRIVE NOT SET UP" message names the new guide) |
| `v0.3.17` | 2026-12-26 | Operator's X (hold) = **unjam** (step 20): the windmill turns backwards to free a stuck POLLEN. **Fix:** Auto stopped with Pedro's error `Line cannot have zero length` when the start and the launch spot were the same place; now the robot only turns there (`Drive.driveTo`, `DriveConfig.MIN_PATH_IN`). The driver's A button has the same check. **PARK place** moved (`FieldConfig.LOADING_PARK`): a gap to the wall, so Auto keeps its LEAVE points, and room for our partner in the LOADING ZONE. **Autonomous routines** (step 21): pick one in INIT with gamepad 1 D-pad up/down (four to pick from; the GARDEN one asks the HIVE camera, if it is on, whether the first launch TIPPED the HIVE); every `FieldConfig` place worked out for our 18 x 18 in robot from the manual, starts now 9 in from the wall (check them on the field); `AutoConfig.ROUTINE` replaces `AutoConfig.START`. The old choice "start on the drivers' wall, then launch" is gone. Not run on the robot yet |
| `v0.3.18` | 2026-12-26 | **HIVE camera:** asks for MJPEG pictures (the Arducam sends 640 x 480 only that way), and its lens numbers are in `CameraConfig` (`WEBCAM_FOCAL_...`, `WEBCAM_CENTRE_...`), tunable in the Dashboard. They are a starting guess for the Arducam, not measured, so `WEBCAM_CALIBRATED` stays false (`docs/CAMERA_GUIDE.md`, steps 3 and 5). Not run on the robot yet |
| `v0.3.19` | 2026-12-26 | **HIVE camera:** calibration numbers for the Arducam in `CameraConfig` (they were a guess), still to be checked with a tape measure. Not run on the robot yet. New laptop script `tools/calibrate_camera.py`: the webcam's lens numbers from pictures (`docs/CAMERA_GUIDE.md`, step 5) |
| (next) | | Windmill **hold back** (step 20): no POLLEN reaches the flywheel early. `FeederConfig.HOLD_BACK_ON` switches it off. Not run on the robot yet |

> **Important:** Pedro's `pedro/Constants.java` has the numbers from the first calibration
> (2026-12-05). If an OpMode that drives ever stops at INIT with "DRIVE NOT SET UP",
> `Constants.create()` is returning null again: see `docs/DEBUGGING.md`.
>
> **The robot is built? Start with `docs/NEW_ROBOT_CHECKLIST.md`.** It goes step by step
> from the wiring list to a match-ready robot, and says which step clears each `TODO(BioBuzz)`.
>
> **Also:** BioBuzz TeleOp (and every OpMode that builds `Robot`) now needs EVERY device
> in `HardwareNames`, including the mechanisms. A missing one stops INIT
> with "Unable to find a hardware device...". The cameras are the exception: each has an
> on/off switch, and a missing one is only FAULTED (`docs/CAMERA_GUIDE.md`). Until the mechanisms are built and in the
> robot configuration, drive with "Test: Drive".

---

## 10. When something goes wrong

> **Hidden for now (2026-12-08):** every Field Check has `@Disabled`, so none shows on the Driver
> Station. To use one again, delete its `@Disabled` line in `fieldchecks/` and deploy.

**On a new field** (the first practice slot at an event), run **Field Check 01** to **12**
in order (group "Field Checks"), then **Field Check 13: Summary**. Each one says on screen
what the crew does. PASS = fine, WARN = look at it, FAIL = fix it before matches. They
compare with our **home baseline** in `FieldCheckConfig`, so record one at home first.

**Before every match**, run **Robot Check** (group "Tests"): battery, Pinpoint, a 10 s
still-test of the gyro, each drive wheel, and the match log. It ends with
**READY FOR MATCH** only if every step passes. **Test: Parts** moves one motor or servo
at a time, to check a cable or a direction. **Log Viewer** shows the last 10 runs: how
long each ran, its ALERTs, the worst loop time, the lowest battery, and whether it ended
cleanly.

In the pits, you can also start any of these tests from a laptop, in FTC Dashboard's
**OpMode** box, and watch its telemetry and graphs there. See `docs/DEBUGGING.md`,
"Run tests from FTC Dashboard".

A number you change in the Dashboard's **Config** box is used at once, in every OpMode:
each mechanism looks its numbers up again in `update()`, every loop (see section 7).

1. **Read the telemetry first.** The header line shows alliance, time left, loop time,
   battery voltage, drive mode, heading and "S1 only" or "S2 ready". Any ALERT is right
   under it. A full battery reads about 13 V at rest; it drops while the motors work hard.
   The Drive lines show who is driving, the Pinpoint status, the pose and any WARNING.
   Turn on `TelemetryConfig.HISTORY` to also see each part's last change and WHY.
2. **Follow the loop** (section 4): was the button read? Was the subsystem method called?
   Was it refused (look for a WARNING)? What did Drive tell Pedro?
3. **`Unable to find a hardware device with name "..."`** at INIT: a name in
   `configurations/HardwareNames.java` doesn't match the Robot Controller
   configuration. Check the hub and port in the comment next to that name. If every
   Expansion Hub device is missing, check that hub's power and its RS-485 cable.
4. **Field-centric points the wrong way:** face the robot away from the drivers and
   press Y. Use "Test: Drive" to check.
5. **A or B does nothing but buzz:** the position is unknown (S1 only), or the path
   would hit the HIVE. The WARNING line says which. Use "set pose here".
6. **The robot drives to the wrong place:** check the numbers in `FieldConfig`, and that
   the right alliance was picked during INIT.
7. **A button does nothing:** check it is read only once per loop.
8. **"ROBOT" suddenly in the header, with an ALERT:** the Pinpoint had a problem or the
   heading jumped. Check the Pinpoint cable. Once the Drive line says "Pinpoint READY",
   face the robot away from the drivers and press Y. For the assists, "set pose here".
9. **After the match:** open the log. Look at the EVENT rows around the time the drive
   team noticed the problem (`t_s` is seconds since PLAY), and at `battery_v` and
   `loop_ms` just before it. Pressing Back during the match leaves a MARK to find.

---

## 11. Words you will see

| Word | Meaning |
| --- | --- |
| OpMode | A program you pick on the Driver Station (TeleOp, Autonomous, a test) |
| Loop | One pass of read → command → update → show. About 50 per second |
| Subsystem | One job of the robot (intake, shooter, vision): owns mechanisms and state machines; its methods are the menu |
| Mechanism | One group of devices (intake, launcher) with action words and questions |
| State machine | A job that takes time, done one small step per loop |
| State | What a state machine is doing right now (for example `SPINNING_UP`) |
| FAULTED | A mechanism that hit an error and stopped; the rest keeps going |
| Pose | Where the robot is: x and y in inches, heading in degrees |
| Pose known | We trust x and y (after Auto, or "set pose here"), so S2 can be used |
| Heading | Which way the robot faces |
| Field-centric | Stick directions follow the field, not the robot |
| S1 / S2 / S3 | Manual driving / assisted driving / autonomous |
| Assist | A button that makes the robot drive a short path by itself |
| Deadzone | Tiny stick values treated as 0, so the robot doesn't creep |
| Off the shelf | Code written by others that we use as it comes (Pedro Pathing, the FTC SDK) |
| Telemetry | Text the robot sends to the Driver Station and Dashboard |
| Dashboard | FTC Dashboard, a web page at `http://192.168.43.1:8080/dash` |
| Config | A file of numbers you can change live in the Dashboard |
| enum | A fixed list of names, like `AllianceColor { RED, BLUE }`; a typo is caught when the code is built |

---

## 12. The guides in `docs/`

**For students** (start with the four in "Start here"; the rest when you need them)

| Guide | Read it when you want to... |
| --- | --- |
| `GETTING_STARTED.md` | install Android Studio, build, deploy, run an OpMode, open the Dashboard |
| `FIRST_CHANGES.md` | do five small exercises: a speed, a button, a telemetry line, a state, an auto step |
| `CONTROLS.md` | know what every button does (print it for the drive team) |
| `TUNING.md` | tune the first numbers (start of the file), then the mechanisms |
| `PEDRO_TUNING.md` | tune the drive, with a mentor; find out why the position is wrong ("y looks flipped") |
| `PIDF_TUNING.md` | make the flywheel hold its speed: `LauncherConfig.SPEED_F`, then `SPEED_P`, step by step |
| `LAUNCH_SEQUENCE_GUIDE.md` | understand a launch step by step: what each launch number does, how they work together, the tuning order, what each log reason means |
| `NEW_ROBOT_CHECKLIST.md` | go from a newly built robot to a match-ready one, step by step (wiring, tests, tuning, camera, field places, Auto, baseline) |
| `HOW_TO_ADD_A_MECHANISM.md` | add a mechanism or a state machine from the templates |
| `AUTO_GUIDE.md` | see a picture of each Autonomous routine, measure poses, change Autonomous, add a step or a start position, test Auto step by step (INIT, on blocks, on the floor) |
| `MATCH_DAY.md` | check the robot on a new field, before and between matches; recovery buttons |
| `MATCH_LOGS.md` | copy and read match logs; use Log Viewer and `tools/plot_match.py` |
| `DEBUGGING.md` | find out what is wrong: the 6 questions, every ALERT, a symptom table |
| `TROUBLESHOOTING.md` | see the four troubleshooting stages on one page |
| `CAMERA_GUIDE.md` | switch on, mount and check each camera: calibrate the webcam (`tools/calibrate_camera.py`), train the HuskyLens |
| `GLOSSARY.md` | look up a word (code words, design patterns, game words) |

**For mentors** (the design, and keeping the project up to date)

| Guide | Read it when you want to... |
| --- | --- |
| `HLD.md`, `LLD.md` | the design: big picture, then every class |
| `BioBuzz-Requirements.md`, `DESIGN-REVIEW.md` | the rules the code follows, and why each decision was made |
| `UPDATING_PEDRO.md` | merge a new Pedro Pathing Quickstart release |

Changes to Quickstart files (outside `biobuzz/`) are listed in `UPSTREAM.md` at the
repository root. The repository's front page on GitHub is `.github/README.md`: it points
here. At each release, update its **Status** line.


---

## 13. Competition build

Android Studio normally builds a **debug** build. For competitions, use a **release**
build. It is the same code, but it runs a little faster, because Android can optimise
it more. Nothing in the project needs to change.

```
  pit (working on code)     ->  debug    (you can attach the debugger)
  competition matches       ->  release  (a little faster, no debugger)
```

**In Android Studio:**
1. Open **View → Tool Windows → Build Variants**.
2. Set **TeamCode** to `release` (FtcRobotController changes with it).
3. Press **Run** as usual (see `docs/GETTING_STARTED.md`, "Deploy to the robot").
4. Back in the pit, set it to `debug` again.

**In a terminal** (from the repository root):
```
./gradlew :TeamCode:assembleRelease   # makes TeamCode/build/outputs/apk/release/TeamCode-release.apk
./gradlew :TeamCode:installRelease    # makes it AND installs it on the connected Control Hub
```

**What stays the same:** FTC Dashboard, live Config changes, telemetry, the match logs
and Logcat. Every OpMode still shows on the Driver Station: the release build does not
shrink the code (`minifyEnabled` is off), so nothing is removed. Hiding the test
OpModes with one switch is a future improvement (`docs/LLD.md`, section 14).

**What you lose:** the debugger (breakpoints). Debug in the pit, not at the field.

**What you may see while it builds:** lines starting with `e:` about "an incompatible
version of Kotlin". They come from a check that only release builds run, and they do not
stop the build. The build worked if the APK file is there (about 51 MB, a little smaller
than debug).

**The signing key.** Android only installs an app over another one signed with the
same key. Our release build uses the shared FTC debug key (`libs/ftc.debug.keystore`),
the same as the debug build, so release and debug install over each other with no
uninstall. Keep it that way. A team key is possible (set the four `APK_SIGNING_*`
variables that `build.common.gradle` reads), but then:
- the first switch needs an uninstall of the app on the hub. The robot configuration
  files in `/sdcard/FIRST` are kept, but you may have to pick the active configuration
  again;
- every laptop that deploys needs the key file and the variables;
- the key file must never go into git.

**Check after installing:** the Driver Station connects, BioBuzz TeleOp and BioBuzz Auto
are in the lists, and **Robot Check** ends with READY FOR MATCH.
