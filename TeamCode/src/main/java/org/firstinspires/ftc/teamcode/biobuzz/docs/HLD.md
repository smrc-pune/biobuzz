# BioBuzz Software – High-Level Design (HLD)

> **For mentors.** Students: you do not need this file to get started. Begin with the
> student guide, `biobuzz/README.md` ("Start here").

Oct 26, 2026 (updated Dec 7, 2026) · **Matches the code (steps 1–13, the two cameras and the camera position fix built; not yet run on the robot)** · goes with Requirements v2.17 and `LLD.md`

This document explains how the BioBuzz robot software fits together. It is written for our team: 7th graders who are new to Java. Read it once from top to bottom. Use `LLD.md` when you need the details of one file.

Words in CAPITALS (POLLEN, CELL, …) are game words from the BIOBUZZ Competition Manual.

---

## 1. The game and what the robot must do

**BIOBUZZ in one paragraph.** Two alliances of two robots collect POLLEN (yellow balls, 2.8 in) and NECTAR (red or blue balls, 3.6 in). They LAUNCH them into the upward-facing CELL of their HIVE, in the middle of the field. A robot can launch from anywhere: there are no launch zones. When enough balls land in the CELL, the HIVE TIPS: the other CELL now faces up, the alliance scores 20 points, and their human player may put one more NECTAR on the field. In the last 60 seconds, alliances can also put NECTAR into the FLOWERS on the walls, and every robot tries to PARK in its LOADING ZONE.

**Match timeline**

```
 0:00          0:30   0:38                          1:38           2:18   2:38
  |---- AUTO ----|-tr-|------------- TELEOP --------------|--------------|----|
  robot alone    8 s   drivers                    60 s left:      20 s left:  end
  LEAVE, launch  no    collect, launch, TIP       NECTAR unlocked, PARK
  preloads, PARK move                             FLOWERS open
  (times since the start of AUTO; TeleOp's own clock runs 2:00 -> 0:00)
```

**Points we plan to score**

| Action | Auto | TeleOp | How |
| --- | --- | --- | --- |
| LEAVE (not touching the wall at the end of AUTO) | 3 | – | Auto parks clear of the wall |
| HIVE TIP | 20 each | 20 each | Launch into the upward CELL |
| Ball left in an upward CELL at the end | – | 2 each | Launching |
| PARK in the LOADING ZONE | 5 | 5 | Last auto step; a one-button assist in TeleOp |
| GARDEN (ball in the GARDEN at the end) | – | 1 each | Pushing balls, no special code |
| FLOWER | – | – | **Not planned**: the robot has no FLOWER placer |

**Ranking points we aim for:** SWARM (LEAVE + PARK ≥ 16 per alliance) and POLLINATOR (4 and 7 TIPS).

**Game rules the software must respect** (details in the Requirements, Game requirements)

| Rule | Software must |
| --- | --- |
| G304.H, G403: no movement after INIT, nor between AUTO and TELEOP | Never move anything in TeleOp INIT; in Auto INIT only grip the preloads |
| G407: control at most 4 balls | Nothing in software: the hopper physically holds at most 4 |
| G408: never control opponent NECTAR | Nothing in software: the drive team avoids it, and reverses the intake if one gets in |
| G402: stay on your own side in AUTO | Check every auto path at INIT |
| G409, G417: don't touch the HIVE or catch what it drops | Keep paths away from the HIVE |

---

## 2. The robot

The robot is the goBILDA StarterBot with mecanum wheels (`3200-2627-0004`), plus a Pinpoint with 2 odometry pods added by the team (`DESIGN-REVIEW.md`, section 14), and up to two cameras, each optional (section 15). Device names are goBILDA's (`HardwareNames`).

| Part of the robot | Job in the game | Hardware |
| --- | --- | --- |
| **Drive** | Mecanum drivetrain; field-centric driving; Pedro Pathing paths | 4 drive motors, 19.2:1 (Control Hub), goBILDA Pinpoint with 2 odometry pods |
| **Intake** | Picks up POLLEN from the tiles and the FLOWER Retrieval Opening, and NECTAR from the LOADING ZONE (TODO(BioBuzz): check that a NECTAR fits the StarterBot's intake and windmill) | One roller motor, 50.9:1 (Expansion Hub), and 2 continuous servos turning the side wheels at the front corners (Expansion Hub) |
| **Feeder** | Pushes the balls from the hopper into the launcher, one after another, while the flywheel is fast enough | A 4-paddle windmill on one continuous servo (Expansion Hub) |
| **Launcher** | Flywheel that launches POLLEN or NECTAR into the upward CELL | One flywheel motor with encoder, 1:1 (bare motor, 28 ticks per turn), 96 mm wheel and a curved hood (Expansion Hub) |
| **HIVE camera** (optional) | Looks up at the AprilTags under the CELLS: which CELL it sees and where the robot is, to correct the position before launching | A USB webcam (the team's: Arducam OV9281, global shutter) |
| **Object camera** (optional) | Recognises NECTAR (red, blue) and POLLEN (yellow) by colour | DFRobot HuskyLens, I2C |

The hopper (where up to 4 balls wait) has no sensors, so the robot does not know how many balls it holds or their colours. A Storage mechanism with sensors is a future improvement.

Limits (R503, R701): at most 8 motors and 8 servos, a Control Hub and at most one Expansion Hub. Today: 6 motors (4 drive, intake, launcher), so the Expansion Hub is needed, and 3 servos (windmill, 2 intake side wheels); `HardwareNames` keeps the count.

---

## 3. How the code fits together

```
  +----------------------------------+   +----------------------------------+
  | teleop/BioBuzzTeleOp  (S1, S2)   |   | auto/BioBuzzAuto  (S3)           |
  |  gamepad 1 -> driving            |   |  a list of steps                 |
  |  gamepad 2 -> mechanisms         |   |  each step: start, check, timeout|
  +----------------+-----------------+   +----------------+-----------------+
                   |  robot.intake.toggle()               |
                   |  robot.shooter.launch()             |
                   v  robot.driveToSpot.launchSpot()      v
  +--------------------------------------------------------------------------+
  | Robot   builds everything; update() once per loop:                       |
  |         1. every subsystem  2. Drive  3. health  4. match log            |
  +------+-------------------------------------------------+-----------------+
         | updates each subsystem                          | drives
         v                                                 v
  subsystems/   (the menus OpModes call)              drive/
   intake    IntakeSubsystem   owns Intake             Drive       (sticks, paths, pose)
   shooter   ShooterSubsystem  owns Feeder, Launcher,  DriveToSpot (S2: drive itself to a spot)
                               LaunchStateMachine      FieldPaths  (every path on the field)
   vision    VisionSubsystem   owns HiveCamera,              |
                               ObjectCamera                  |
                                                             v
         | each loop: its state machines,       ..........................................
         | then its mechanisms                  : Pedro Pathing   (off the shelf)        :
         v                                      : follows paths, holds the robot still,  :
  statemachines/ --commands--> mechanisms/      : knows where the robot is. Set up in    :
   LaunchStateMachine           Intake Feeder   : the Quickstart's pedro/Constants.java  :
   (extends StateMachine)       Launcher ...    :........................................:
                                (extend Mechanism)
                                     |
         v                                                  v
  ..........................................................................
  : FTC SDK + FTC Dashboard   (off the shelf)                               :
  : hardwareMap, motors, servos, sensors, cameras, gamepads, telemetry      :
  :        -> Control Hub + Expansion Hub                                    :
  :..........................................................................:

  solid boxes = our code        dotted boxes = libraries we use as they come; we never edit them

  used everywhere:  configurations/  (every number and name we tune)
                    helpers/         (tools: timers, gamepad reading, match info, logging)
```

**Why a subsystem updates its mechanisms, not the state machines.** A part may call any part below it, never one above. Every mechanism needs its `update()` once per loop even when no state machine is using it: the cameras read every loop, and the launcher holds its speed. A mechanism used by two state machines must still be updated exactly once. So each mechanism belongs to exactly ONE subsystem, which updates it once per loop, and state machines only give mechanisms commands (`feeder.feedOne()`).

**Why subsystems (v2.8).** Robot used to hold every mechanism, every state machine and a method for every action, which made `Robot.java` the hardest file to read. Now each job of the robot is one short file (`ShooterSubsystem` is the shooter's whole menu), and Robot only builds and updates. This is NOT the old design that the design review removed (one "brain" per mechanism with fake states): a subsystem has no states, a state machine is still one job that may use several mechanisms, and it lives in the subsystem that owns all of them. That keeps the Mediator rule in one place per job: inside a subsystem, a menu command cancels the state machine that shares its mechanism.

**What each part does, and must never do**

| Part | Does | Must never |
| --- | --- | --- |
| OpMode (`teleop/`, `auto/`, `testing/`) | Reads the gamepads (only OpModes do). Calls subsystem menus (`robot.shooter.launch()`) and `robot.drive` / `robot.driveToSpot`. Calls `robot.update()` and telemetry once per loop. Auto keeps its list of steps | Touch a mechanism, motor or servo |
| `Robot` | Builds Drive, DriveToSpot and the subsystems. Runs `update()` in a fixed order. Health checks, match log, telemetry header | Read gamepads. Know what is inside a subsystem |
| Subsystem (`subsystems/`) | One job of the robot. OWNS its mechanisms and the state machines that use them; updates, stops, shows and logs them. Its public methods are the menu. Stops a menu command and a state machine from fighting over one mechanism | Have states of its own. Use another subsystem's mechanism |
| State machine (`statemachines/`) | One job that takes time, maybe using several mechanisms (for example "launch": spin up, then feed while the flywheel is fast enough). It gives mechanisms commands | Call another state machine, or a mechanism's `update()`. Read gamepads |
| `Drive`, `DriveToSpot` and `FieldPaths` (`drive/`) | Driving: sticks, paths, where the robot is; the S2 buttons. Drive is the only code that talks to Pedro | Decide when to drive a path (the OpMode decides) |
| Mechanism (`mechanisms/`) | One group of devices, with action words (`collect()`, `stop()`) and questions (`isUpToSpeed()`) | Remember states or wait. Know about other mechanisms |
| Libraries (Pedro, FTC SDK, Dashboard) | Do the hard work: path following, talking to hardware, the Dashboard | Get edited by us (Pedro only gets tuned numbers in `pedro/Constants.java`) |

**Where does my code go?**

| If it... | It goes in |
| --- | --- |
| happens when a button is pressed | TeleOp: `handleDriver()` or `handleOperator()` |
| moves or reads one group of devices | that mechanism's file |
| is something an OpMode asks for | a menu method in the subsystem that owns the mechanism |
| takes several steps over time, or needs two mechanisms together | a state machine, started by a subsystem menu method |
| must always happen, in every OpMode | `Robot.update()` |
| is a place or a path on the field | `FieldConfig` (places) and `FieldPaths` (paths) |
| is a number someone will tune | a `...Config` file |

**Who changes which files.** Students change the **student zone**: `configurations/` (except `HealthConfig` and `LogConfig`), `subsystems/` (except `Subsystem.java`), `mechanisms/` (except `Mechanism.java`), `statemachines/` (except `StateMachine.java`), `teleop/`, `auto/`, `drive/FieldPaths.java`, `drive/DriveToSpot.java`, the marked spot in `Robot.java`, and the tests. The **mentor zone** (`Subsystem.java`, `Mechanism.java`, `StateMachine.java`, `Drive.java`, `helpers/`, `fieldchecks/`, `HealthConfig`, `LogConfig`, `pedro/`) works quietly in the background. Every file says which zone it is in on its first line.

---

## 4. The building blocks

**Robot** builds everything when the OpMode starts: Drive, DriveToSpot, then the subsystems. Robot keeps the subsystems in one list, written by name:

```java
subsystems = new Subsystem[] { intake, shooter, vision };
```

and goes through it with a "for each" loop, so there are no index numbers to remember:

```java
for (Subsystem subsystem : subsystems) {
    subsystem.update();
}
```

**Every subsystem extends `Subsystem`.** In its constructor it names what it owns; `Subsystem` (mentor zone) does the updating, stopping, telemetry and logging:

```java
public ShooterSubsystem(HardwareMap hardwareMap, Drive drive) {
    super("shooter");
    feeder = new Feeder(hardwareMap);
    launcher = new Launcher(hardwareMap);
    launchStateMachine = new LaunchStateMachine(feeder, launcher, drive);
    addMechanism(feeder);
    addMechanism(launcher);
    addStateMachine(launchStateMachine);
}
public void launch(int count) {
    launchStateMachine.start(count);   // the menu
}
```

| Subsystem | Owns | Menu (examples) |
| --- | --- | --- |
| `robot.intake` | Intake | `toggle()`, `collect()`, `reverse()`, `stop()`, `isOn()` |
| `robot.shooter` | Feeder, Launcher, LaunchStateMachine | `launch()`, `cancelLaunch()`, `spinUp()`, `unjam()`, `stopUnjam()`, `holdPreloads()`, `isLaunching()`, `getAimHeadingDeg()` |
| `robot.vision` | HiveCamera, ObjectCamera | questions only (which CELL is seen, where the robot is; which colours are seen) |

Inside a subsystem, a mechanism is used by its name: `intake.collect()`.

**Every mechanism extends `Mechanism`.** You only fill in up to five methods; `Mechanism` (mentor zone) does the safety around them:

```
What you write in your mechanism         What Mechanism does around it
  update()        every loop               skips it if the mechanism is FAULTED, catches any error
  stop()          safe state (motors off)  catches any error
  addDetails(t)   your telemetry lines     shows "FAULTED: reason" instead, when faulted
  addLogValues()  your match-log values    adds the faulted flag
  isTelemetryOn() your TelemetryConfig switch  hides your lines when it is off (FAULTED always shows)
```

If something goes wrong inside a mechanism (for example a cable comes out), that mechanism is marked **FAULTED**, stops, and an ALERT names it. The rest of the robot keeps running.

**State machines** all `extend StateMachine` (a plain base class, like `Mechanism`) and fill in `update()`, `cancel()`, `isBusy()`, `addTelemetry()` and `addLogData()`, so a subsystem can run any of them. They all look the same inside: 1. the list of states, 2. commands (`start()`, `cancel()`), 3. `update()` with DO / CHECK / GO in each state, 4. bookkeeping (`goTo()`, `isBusy()`, telemetry). Every state that waits has a timeout.

| State machine | Uses | Job |
| --- | --- | --- |
| `LaunchStateMachine` | Feeder, Launcher | Spin up to the launch speed, then turn the windmill while the flywheel is fast enough, until the hopper is empty; wait a moment after a TIP |

The intake needs no state machine: the operator turns it on and off.

**Drive** is not a mechanism: stop-all never stops the wheels. It has driver actions (`driveWithSticks`, `resetHeading`, `switchDriveMode`) and path actions (`followPath`, `isDrivingItself`, `isPathDone`, `holdHere`, `stopDrivingItself`). **FieldPaths** builds every path, for Auto and for the TeleOp assist buttons. They are the only two files that use Pedro.

**The HIVE.** Which of our two CELLS faces up, and how many TIPS we have, are kept in `MatchInfo` with the alliance, so TeleOp knows what happened in Auto. The operator presses a button at each TIP.

---

## 5. Driving: three stages

| Stage | Who drives | Needs |
| --- | --- | --- |
| **S1 Manual** | The driver: field-centric sticks, Y = heading reset, X = field/robot-centric | The heading only |
| **S2 Assisted** | The driver, plus buttons that drive one short fixed path (to our favourite launch spot, to our LOADING ZONE). The robot holds still at the end. **Any stick takes the robot back straight away** | The full position (x, y, heading) |
| **S3 Autonomous** | Auto's list of steps | The start position |

S1 and S2 are the same TeleOp: assists are just buttons. **TeleOp starts as S1 when there is no position from Auto** (the robot restarted, or no Auto ran): assist buttons say "position unknown" until the driver uses "set pose here".

All three stages are built. S2's assists and S3's Auto use the same `FieldPaths` and `FieldConfig` places, so a place fixed for Auto is fixed for the assists too.

---

## 6. Controls

**Gamepad 1 (driver)** – driving only

| Control | Action |
| --- | --- |
| Left stick / right stick X | Move (field-centric) / turn |
| Y | "The robot faces away from the drivers now" (heading reset, field-centric back on) |
| X | Switch field-centric / robot-centric |
| A | S2: drive to our favourite launch spot |
| B | S2: drive to our LOADING ZONE (park, or pick up NECTAR) |
| Right bumper (hold) | Aim: keep facing the upward CELL while driving |
| D-pad left (hold 1 s) | Set pose here: robot sitting in our reset corner (back on the left wall, side on the far wall) |
| Back / Share | Mark a moment in the match log |
| D-pad left/right (INIT only) | Switch alliance RED / BLUE |

**Gamepad 2 (operator)** – mechanisms only. Built as below; TODO(BioBuzz): confirm once the robot is built. Printable diagram: `docs/CONTROLS.md`.

| Control | Action |
| --- | --- |
| A | Intake on / off |
| B (hold) | Reverse the intake (spit out, also for opponent NECTAR) |
| X (hold) | Unjam: the windmill turns backwards to free a stuck POLLEN. Stops a launch: let go, then launch again |
| Right trigger | Launch: empty the hopper |
| Left bumper | "Our HIVE just TIPPED" |
| Y | Spin the launcher up early |
| D-pad down | **Stop all mechanisms** |
| Back / Share | Mark a moment in the match log |

---

## 7. Autonomous plan

Auto is one OpMode. In INIT the drive team picks the alliance (RED or BLUE) and the **routine** (one plan, gamepad 1 D-pad up/down). The start delay is agreed with the alliance partner before the match and set in `AutoConfig`. Each step starts something on its first loop, then checks "done?" and "out of time?". A **park-by guard** jumps to PARK at `AutoConfig.PARK_BY_S`, whatever step is running, because PARK and LEAVE feed the SWARM ranking point.

The OpMode is the same for every routine:

```
WAIT_DELAY -> RUN_ROUTINE -> PARK -> DONE
```

Each routine is one class in `auto/routines/` with its own steps (it extends `AutoRoutine`). There are four: `NEAR_WALL_START_LAUNCH_LOADING_ZONE_PARK` (go to the launch spot, launch 4), `ALLIANCE_WALL_START_LOADING_ZONE_PARK` (no launch: the backup), one that also collects our GARDEN and launches again, and one that launches from the far wall after our partner's TIP. A `FieldConfig ..._MEASURED` switch takes one of the last two out of the picker. Walls are named from our side: near = our GARDEN's wall, far = across from it, alliance = our drivers' wall. Because the OpMode does the parking, no routine can forget it.

The robot launches from our launch spot, facing the upward CELL, where `LAUNCH_RPM` was tuned. A step that runs out of time writes `TIMEOUT` to the match log and moves on. How to change poses and steps: `docs/AUTO_GUIDE.md`.

Every position is written once, **for RED**, in `FieldConfig`. For BLUE, `FieldPaths` turns it 180° around the middle of the field (`mirrorX(72).mirrorY(72)`), because the field looks the same from both sides after a half turn. Every path is checked at INIT: it must stay on our side (G402) and away from the HIVE (G409, G417).

---

## 8. Vision (two cameras, each optional)

> Requirements v2.16–v2.17 (`DESIGN-REVIEW.md`, section 15). Built; not yet run on the robot, and off until each camera is fitted and the webcam calibrated.

The AprilTags are only under the CELLS, facing down; there are none on the walls. So the camera that finds the robot's position looks **up**. A second camera, the HuskyLens, recognises balls by colour. The team decides, by strategy, whether to fit none, one or both: each has an on/off switch in `HardwareNames`.

| Camera | Device | Sees | Used for |
| --- | --- | --- | --- |
| HIVE camera (looks up), `HiveCamera` | A USB webcam: the team's Arducam OV9281; any webcam works (the code says "webcam") | Each CELL's four tags as one group (a "cluster"): which CELL, its direction and distance | Correcting the robot's x/y on the field (the "pose fix") before launching |
| Object camera, `ObjectCamera` | HuskyLens, in colour mode | Red NECTAR, blue NECTAR, yellow POLLEN: which, and where in its picture | Telemetry and the match log at first; nothing acts on it yet |

Each camera is a mechanism. It only answers questions; Robot decides what to do with the answers. Robot uses one answer: when the robot is nearly still and the HIVE camera sees our upward CELL clearly, it corrects the robot's x and y (never the heading: the Pinpoint's is better). The aim button and the drive-to-spot buttons already work from the position, so they get more accurate with no change. The fix is careful on purpose: a wrong fix is worse than none, so it has limits (`CameraConfig`), each fix is logged, and one switch turns it off.

A camera that is switched off is never looked for. A camera that is switched on but missing or unplugged is FAULTED, and everything else keeps working.

---

## 9. What the drive team sees

```
 mechanisms, state machines, Drive
        |  telemetry lines, match-log values, warnings, ALERTs
        v
      Robot ----> Driver Station screen + FTC Dashboard (field drawing, graphs)
        |  ------> match log file (20 rows a second + every event)
        |  ------> an urgent ALERT -> the OpMode rumbles the gamepad
        v
 drive team (screen, rumble)      pits (Log Viewer)      laptop (plot tool)
```

The first telemetry line always shows: alliance, time left, loop time, battery, FIELD or ROBOT driving with the heading, and S1 only / S2 ready. The second line shows the game: intake on or off, launcher READY, the upward CELL, TIPS, and how many NECTAR the human player may enter. The newest ALERT shows right under it. Gamepads rumble for an urgent ALERT, at 1:00 left (both) and at 0:20 left (gamepad 1: time to PARK).

---

## 10. Growing the robot during the season

| To add... | Do this (step-by-step checklists in `LLD.md`, section 11) |
| --- | --- |
| A mechanism | Copy `template/TemplateMechanism.java`; add its names to `HardwareNames`; add a `...Config`; in the subsystem that owns it, `addMechanism(...)` and a menu method; copy the test OpMode; add a button that calls the menu method |
| A state machine | Copy `template/TemplateStateMachine.java`; in the subsystem that owns its mechanisms, `addStateMachine(...)` and a menu method that starts it |
| A subsystem (a new job) | Copy `template/TemplateSubsystem.java`; one field, one build line and one list entry in Robot (`ADD A SUBSYSTEM HERE`) |
| An assist button (S2) | A place in `FieldConfig`, a path in `FieldPaths`, a method in `DriveToSpot`, one line in TeleOp |
| An auto step | One name in the `Step` list and one `case`, with its timeout in `AutoConfig` |

---

**Before and after matches** (details in `docs/TROUBLESHOOTING.md`): Field Checks 01–13 on a new field, Robot Check before every match, Log Viewer in the pits, `tools/plot_match.py` on a laptop.

## 11. Risks and fallbacks

| Risk | What happens |
| --- | --- |
| Odometry (Pinpoint) fails mid-match | Drive switches to robot-centric with a rumble and an ALERT; assists say "position unknown"; the driver drives as S1 |
| Heading drifts | Y (facing away) on gamepad 1; a sudden jump switches to robot-centric with an ALERT |
| Position lost after a restart | TeleOp starts as S1; "set pose here" in our reset corner, or the HIVE camera seeing our upward CELL while the robot is still, brings S2 back |
| HIVE camera gives a wrong position (bad calibration, mount, CELL position or lighting) | The fix's limits refuse big jumps and log them; Field Check 12 finds it before matches; `CameraConfig.POSE_FIX_ON = false` turns the fix off |
| A camera is unplugged | It is FAULTED with an ALERT; the robot plays without it (no pose fix, or no colours) |
| A mechanism's cable comes out | That mechanism is FAULTED and stops; an ALERT names it; the rest keeps working |
| Opponent NECTAR picked up | The operator holds B to push it back out (G408) |
| Upward CELL wrong (TIP button missed) | The operator presses the TIP button again; the screen shows which CELL is up |
| Auto runs late | The park-by guard: PARK always happens |
| Loop gets slow | ALERT; first fix is bulk reads (LLD, Future improvements) |
| Low battery | "LOW" on the INIT screen; during play an ALERT and rumble; logged in every row for the debrief |

---

## 12. For mentors and curious students: the design patterns

Professional programmers have names for designs that work well. You don't need these names to work on the code, but here is where each one is, in its simplest form:

| Pattern | In our code | In one sentence |
| --- | --- | --- |
| **Layered architecture** | OpMode → subsystems → state machines → mechanisms | Each layer only calls the layer below it |
| **Game Loop** and **Update Method** | `loop()` → `robot.update()` → every `update()` | Every loop, everything takes one small step; nothing waits |
| **Composition** | `Robot` has subsystems; `ShooterSubsystem` has a Feeder, a Launcher and a LaunchStateMachine | Build big things out of small parts, each in its own file |
| **Facade** | each subsystem, `Drive` | One simple front for many parts behind it |
| **Adapter** | `Intake`, `Launcher`, `HiveCamera`, `ObjectCamera`, `GamepadInput` | Turns device calls into game words |
| **Template Method** | `Mechanism.runUpdate()` calls your `update()`; `Subsystem.update()` runs your state machines, then your mechanisms; a subsystem runs any class that `extends StateMachine` | The base class fixes the order and the safety; you fill in the steps |
| **State pattern** (enum + switch) | `LaunchStateMachine`, Auto's steps | The object behaves differently depending on its current state |
| **Mediator** | A subsystem's menu methods cancel its state machine when they share a mechanism (`spinUp()` waits while launching) | Parts that could clash don't talk to each other; one coordinator does |
| **Dependency injection** | `new LaunchStateMachine(feeder, launcher, drive)` | A class is given what it needs; it doesn't go and find it |
| **Factory method** | `FieldPaths.curveToLoadingZone(from, isRed)` | One method makes every path of one kind, so everyone gets the same one |
| **Third-party library** | Pedro Pathing, FTC SDK, FTC Dashboard | Use well-tested code as it comes, behind one or two of our own classes |

**Not used, on purpose:** the Command pattern and command schedulers (FTCLib, NextFTC), interfaces and lambdas. They are powerful, but they hide what runs when, and our team is new to Java. Where several classes must look the same to the code that runs them, they extend one plain team base class instead (`Mechanism`, `Subsystem`, `StateMachine`, `AutoRoutine`).
