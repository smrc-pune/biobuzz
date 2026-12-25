# BioBuzz Software – Low-Level Design (LLD)

> **For mentors.** Students: you do not need this file to get started. Begin with the
> student guide, `biobuzz/README.md` ("Start here").

Oct 26, 2026 (updated Dec 7, 2026) · **Matches the code after steps 1–13** (not yet run on the robot) · goes with Requirements v2.17 and `HLD.md`. The two cameras and the camera pose fix (v2.16–v2.17, `DESIGN-REVIEW.md` section 15) are built, not yet run on the robot

This document describes each class: its job, its public methods, its config values and how it fits with the others. Code sketches show the **shape** of each class; the code itself is the final word, and this document is updated in the same commit as any change.

**Who this is for.** The code is owned during the season by rookie 7th graders with no Java background. Student-zone files (configurations, subsystems, mechanisms, state machines, TeleOp, Auto, `FieldPaths`, `DriveToSpot`, Robot's marked spot, tests) MUST read like the Intake sketch in section 5.1: short methods, plain words, one idea per line. Mentor-zone files (`Subsystem`, `Mechanism`, `StateMachine`, `Drive`, helpers, Field Checks) may be a little more technical, but still follow R3.

`TODO(BioBuzz)` marks what waits for the robot's hardware or a team decision (see `DESIGN-REVIEW.md`, section 5).

## Contents

1. Conventions
2. Packages and files
3. Robot and the subsystems
4. The `Mechanism` base class
5. Mechanisms: Intake, Feeder, Launcher, HiveCamera, ObjectCamera
6. Drive
7. State machines: Launch
8. Paths and game state: FieldPaths, the HIVE in MatchInfo
9. OpModes: TeleOp, Auto, tests
10. Helpers and configurations
11. How to extend: checklists
12. Telemetry, match log and ALERTs (game additions)
13. Known implementation challenges
14. Future improvements

---

## 1. Conventions

- **Units:** inches, degrees, milliseconds, RPM. The unit is in every constant's name (`_IN`, `_DEG`, `_MS`, `_RPM`).
- **Field frame** (agreed, Q8): the field image as drawn, origin at the bottom-left corner (red GARDEN corner), x to the right, y up, 0 to 144 in. The audience is along the bottom wall. Red ALLIANCE AREA is on the left wall, blue on the right. Heading 0° points along +x, counter-clockwise is positive (Pedro).
- **Alliances:** RED is the default alliance. Every pose is written once, for RED, in `FieldConfig`. BLUE = RED turned 180° about (72, 72) (`x → 144 − x`, `y → 144 − y`, `heading → heading + 180°`), done in one method, `FieldPaths.forAlliance(redPose, isRed)`, by chaining both reflections: `mirrorX(72.0).mirrorY(72.0)` (agreed, Q7).
- **No launch zones:** the robot may launch from anywhere, but the launcher has ONE speed (`LauncherConfig.LAUNCH_RPM`), tuned from `FieldConfig.LAUNCH_SPOT`, the spot the S2 assist and Auto drive to. So launches land best from there.
- **Lists, not index numbers:** arrays are written by name and walked with a "for each" loop; no `[i]` in student-zone code.
- **Telemetry words:** state names in CAPITALS; every value has its unit.

---

## 2. Packages and files

```
teamcode/biobuzz/
  Robot.java                     composition root: Drive, DriveToSpot, the subsystems
  configurations/
    HardwareNames.java           every device name, hub and port; ALL_DEVICES array; motor/servo count
    DriveConfig.java             stick deadzone, driver headings, assist timeout
    ControlsConfig.java          trigger threshold, rumble lengths, button list (comments)
    FieldConfig.java             every field pose (RED), LAUNCH_SPOT, HIVE keep-out, start positions
    AutoConfig.java              enum Routine; ROUTINE, START_DELAY_S; step timeouts, PARK_BY_S
    IntakeConfig.java  FeederConfig.java  LauncherConfig.java  CameraConfig.java
    TelemetryConfig.java  LogConfig.java  HealthConfig.java  FieldCheckConfig.java
    TemplateConfig.java          numbers for template/ (copied with it)
  drive/
    Drive.java                   MENTORS: driving over Pedro (replaces parts/DriveBase + subsystems/Drive)
    FieldPaths.java              STUDENTS: every Pedro path; alliance turn; own-side and HIVE checks
    DriveToSpot.java                 STUDENTS: the S2 buttons (pose and HIVE checks, then a path)
  subsystems/
    Subsystem.java               MENTORS: the base class (Composition + Template Method)
    IntakeSubsystem.java  ShooterSubsystem.java  VisionSubsystem.java              STUDENTS
  mechanisms/
    Mechanism.java               MENTORS: the one base class (Template Method)
    Intake.java  Feeder.java  Launcher.java                                          STUDENTS
    HiveCamera.java  ObjectCamera.java    MENTORS (SDK camera details; their numbers are in CameraConfig)
  statemachines/                 STUDENTS
    StateMachine.java            MENTORS: the base class every state machine extends
    LaunchStateMachine.java      Feeder + Launcher + Drive (where we are); the HIVE from MatchInfo
  teleop/BioBuzzTeleOp.java
  auto/BioBuzzAuto.java        the frame: pick a routine, delay, run it, PARK
  auto/routines/               AutoRoutine (MENTORS: base class), one class per routine, TemplateRoutine
  testing/   DriveTest, IntakeTest, FeederTest, LauncherTest, FlywheelPidfTuning, HiveCameraTest, ObjectCameraTest,
             LaunchTest, PartsTest, RobotCheck, LogViewer
  fieldchecks/  FieldCheck01_Hardware ... FieldCheck13_Summary
  helpers/   StateTimer, StateLog, GamepadInput, AllianceColor, MatchInfo, PoseMemory, MatchClock,
             DashboardTelemetry, FieldDrawing, MatchLogger, BatteryMonitor, HealthMonitor,
             Alerts, FieldCheckHelper, LogSummary
  template/  TemplateSubsystem.java, TemplateMechanism.java, TemplateStateMachine.java,
             TemplateMechanismTest.java (@Disabled)
  docs/
```

**Removed from today's code:** `parts/` and the old `subsystems/` (one state-machine "brain" per mechanism; merged into `drive/` and `mechanisms/` in v2.0; today's `subsystems/` are menus without states, v2.8), `Robot.buildDrive`, `Drive`'s states, `Drive.setDriverInput` (now `driveWithSticks`), the stick deadzone in Drive (now in `GamepadInput`). There is no `game/` folder: paths live with Drive, and the HIVE with the other match facts in `MatchInfo`. There is no Storage mechanism and no `CollectStateMachine` yet: the robot has no sensors to count balls (see Future improvements).

---

## 3. Robot and the subsystems

**Job of Robot:** build Drive, DriveToSpot and the subsystems; run `update()` in a fixed order; health checks, match log, telemetry header. **Patterns:** Composition root.
**Job of a subsystem:** one job of the robot (collect, shoot, see). It OWNS its mechanisms and the state machines that use them, updates, stops, shows and logs them, and its public methods are the menu OpModes call. **Patterns:** Composition, Facade, Template Method (`Subsystem`), Mediator (inside one subsystem).

**Who calls what**

- OpModes call `robot.drive.*` for driving and `robot.driveToSpot.*` for the S2 buttons (Drive is never shared with a state machine).
- OpModes call **only subsystem menu methods** for mechanisms (`robot.shooter.launch()`), never a mechanism. A mechanism belongs to exactly ONE subsystem, and every state machine that uses it lives in that same subsystem, so the subsystem can cancel its state machine before a manual command (Mediator).
- The game facts are static helpers: OpModes call `MatchInfo.markHiveTipped()` directly (as they call `MatchInfo.switchAlliance()`).

```java
public class Robot {
    public final Drive drive;                    // OpModes drive through this directly
    public final DriveToSpot driveToSpot;                // the S2 buttons
    public final IntakeSubsystem intake;         // the menus
    public final ShooterSubsystem shooter;
    public final VisionSubsystem vision;
    public final BatteryMonitor battery;
    public final MatchClock clock = new MatchClock();
    private final HealthMonitor health;
    private final Subsystem[] subsystems;        // every subsystem, in update order

    public Robot(HardwareMap hardwareMap) {
        drive = new Drive(hardwareMap);
        driveToSpot = new DriveToSpot(drive);
        battery = new BatteryMonitor(hardwareMap);
        health = new HealthMonitor(drive, battery);
        intake = new IntakeSubsystem(hardwareMap);
        shooter = new ShooterSubsystem(hardwareMap, drive);          // given what it uses
        vision = new VisionSubsystem(hardwareMap);
        subsystems = new Subsystem[] { intake, shooter, vision };    // ADD A SUBSYSTEM HERE
    }
```

**Robot's public methods**

| Method | Does |
| --- | --- |
| `startMatch(opModeName, lengthS)`, `startMatch(opModeName, lengthS, logHeader)` | PLAY: clears ALERTs, starts `clock`, the health checks and the match log (Auto adds its plan as a header line) |
| `endMatch()` | STOP: `stopMechanisms()`, one last `update()`, `close()` on every subsystem (hands the webcam back), then the log's END line |
| `stopMechanisms()` | `stop()` on every subsystem (each cancels its state machines, then stops its mechanisms). Not the drive |
| `hasNewUrgentAlert()` | True once per new urgent ALERT (`Alerts.takeUrgent()`); the OpMode rumbles |
| `getFaultedMechanisms()` | Names of every FAULTED mechanism, or "" (Field Check 11) |
| `clock` (field) | The `MatchClock`: `getTimeLeftText()`, `justReachedSecondsLeft(s)`, `secondsSinceStart()` |
| `update()` | See below; also writes the match-log DATA row |
| `addHeader(t)`, `addTelemetry(t)` | Header (two lines and the newest ALERT; the second line joins each subsystem's `getStatusText()`), then Drive and each subsystem, honoring `TelemetryConfig`; draws the robot, path and upward CELL; sends the Dashboard graph values (`launcher_rpm`, `launcher_target_rpm`, `loop_ms`, `battery_v`) |

**`update()` order** (once per loop, and only once)

```java
public void update() {
    clock.update();
    // 1. SUBSYSTEMS: each runs its state machines (they decide, give commands), then its mechanisms
    for (Subsystem subsystem : subsystems) {
        subsystem.update();
    }
    // 2. DRIVE: Pedro reads the Pinpoint and sets the drive motors
    drive.update();
    // 2b. CAMERA FIX: x/y from the HIVE camera, only inside the GR14 limits (section 3.5)
    cameraPoseFix.update();
    // 3. HEALTH: loop time, battery, Pinpoint, heading jump -> ALERTs, robot-centric
    health.update();
    // 4. MATCH LOG: one DATA row, LogConfig.RATE_HZ times a second
    if (MatchLogger.isRowDue()) {
        writeLogRow();   // match_s_left, health, drive, the camera fix, each subsystem, up_cell_a, tip_count
    }
}
```

Why this order: inside each subsystem, state machines command first, so mechanisms act on this loop's commands; Drive comes after the mechanisms, so the pose is the newest when the health rules run. The camera fix comes after the drive: it compares the camera with this loop's pose, and a correction is used by Pedro from the next loop.

### 3.1 `Subsystem` (mentor zone, `subsystems/Subsystem.java`)

```java
public class Subsystem {
    protected Subsystem(String name)
    protected final void addMechanism(Mechanism mechanism)            // constructor only
    protected final void addStateMachine(StateMachine stateMachine)   // constructor only, after its mechanisms
    public String getStatusText()              // hook: a few words for the header, "" = nothing
    public final void update()                 // every state machine's update(), then every mechanism's runUpdate()
    public final void stop()                   // every state machine's cancel(), then every mechanism's runStop()
    public final void close()                  // OpMode ending (Robot.endMatch()): every mechanism's runClose()
    public final void addTelemetry(Telemetry t)    // state machines, then mechanisms (each checks its own switch)
    public final void addLogData()             // mechanisms, then state machines
    public final String getFaultedNames()
}
```

Log columns are read by name (`LogSummary`, `plot_match.py`), so their order may change when a part moves between subsystems.

### 3.2 `StateMachine` (mentor zone, `statemachines/StateMachine.java`)

A plain base class, like `Mechanism`, with the five methods every state machine already had: `update()`, `cancel()`, `isBusy()`, `addTelemetry(t)`, `addLogData()`. They do nothing (`isBusy()` is false); each state machine `extends StateMachine` and overrides all five with `@Override`, so `Subsystem` can run any of them. The build does NOT catch a missing override, so the template has all five and the checklist says so (an interface would catch it, but R3 keeps interfaces out: they are a second idea for students to learn). The commands that start a job (`start(count)`) are each state machine's own. A state machine's `addTelemetry()` checks its own `TelemetryConfig` switch (`LaunchStateMachine`: `TelemetryConfig.LAUNCH`).

### 3.3 The subsystems (student zone)

| Subsystem (`robot.`…) | Owns | Menu | Mediator rule | `getStatusText()` |
| --- | --- | --- | --- | --- |
| `intake` (`IntakeSubsystem`) | Intake | `toggle()`, `collect()`, `reverse()`, `stop()`, `isOn()` | – (no state machine) | `intake ON` / `intake off` |
| `shooter` (`ShooterSubsystem`) | Feeder, Launcher, LaunchStateMachine (+ Drive, only to ask where we are, for the aim) | `launch(count)`, `cancelLaunch()`, `spinUp()`, `holdPreloads()`, `stop()`; questions `isLaunching()`, `isUpToSpeed()`, `getRpm()`, `getTargetRpm()`, `getAimHeadingDeg()` | `spinUp()` does nothing while launching (the state machine controls the speed) | `launcher READY` / `launcher spinning` / `launcher -` |
| `vision` (`VisionSubsystem`) | HiveCamera, ObjectCamera (each optional) | questions only: `isHiveCameraWorking()`, `seesUpCell()`, `getTagsSeen()`, `getCellRangeIn()`, `getPictureAgeMs()`, `getRobotXInCellIn()`, `getRobotYInCellIn()`, `getRobotForwardInCellDeg()`, `seesOurOtherCell()` (for the camera fix), `seesOurNectar()`, `seesOpponentNectar()`, `seesPollen()`; more are added when an OpMode or Robot needs one | – | – |

Menu details: `launch(count)` = `launchStateMachine.start(count)` (feeding an empty slot does no harm); `cancelLaunch()` = `launchStateMachine.cancel()` (Auto's launch timeout, Test: Launch Sequence): balls held, flywheel at idle; `stop()` (from `Subsystem`) also stops the flywheel. `holdPreloads()`: Auto INIT only, grip the 4 POLLEN (G304). `getAimHeadingDeg()`: the heading that faces the upward CELL, plus `LauncherConfig.AIM_OFFSET_DEG`.

**A state machine that needs two subsystems' mechanisms** means those jobs belong together: merge the subsystems (mentor decision), never let a state machine reach into another subsystem.

### 3.4 `DriveToSpot` (student zone, `drive/DriveToSpot.java`)

| Method | Does |
| --- | --- |
| `launchSpot()` / `loadingZone()` | S2 assists: refused (false, with a Drive warning) if `!drive.isPoseKnown()` or if the path fails `FieldPaths.avoidsHive`; else `drive.followPath(...)` and EVENT `ASSIST:<name>`. `launchSpot()` within `DriveConfig.MIN_PATH_IN` of the spot makes no path: `drive.driveTo(spot)` only turns |

"Set pose here" (Q4) is not a drive-to-spot, so it lives in `Drive`: `robot.drive.setPoseAtResetCorner()` = `setPose(FieldPaths.resetCorner(isRed), "set pose here")`.

### 3.5 `CameraPoseFix` (mentor zone, `drive/CameraPoseFix.java`)

GR14. Built by Robot with `drive` and `vision`; Robot calls `update()` after `drive.update()`, `addTelemetry(t)` when `TelemetryConfig.HIVE_CAMERA` is on, and `addLogData()` in each DATA row. OpModes never call it.

| Step in `update()` | If it fails |
| --- | --- |
| HIVE camera on and not FAULTED (`vision.isHiveCameraWorking()`) | return, silently |
| Note our other CELL in view (`vision.seesOurOtherCell()`) | EVENT `CELL_MISMATCH` once each time it comes into view; never used |
| `CameraConfig.POSE_FIX_ON`, then `WEBCAM_CALIBRATED` | refused |
| Our upward CELL in view, and `FIX_EVERY_MS` since the last fix | return, silently |
| `drive.getSpeedInPerS()` ≤ `FIX_MAX_SPEED_IN_PER_S` | return, silently (moving is normal) |
| Pinpoint `READY` (a fix must not make the pose "known" while odometry is broken) | refused |
| Tags ≥ `FIX_MIN_TAGS`, picture age ≤ `FIX_MAX_AGE_MS`, range ≤ `FIX_MAX_RANGE_IN` | refused |
| `FieldPaths.fieldPoseFromUpCell(...)`: its heading within `FIX_MAX_HEADING_DIFF_DEG` of the Pinpoint's | refused |
| Pose known: jump ≤ `FIX_MAX_JUMP_IN` | refused, and a Drive WARNING (once per new reason) |
| Pose known: jump ≥ `FIX_MIN_JUMP_IN` | skipped: already right (timer restarts) |
| All pass | `drive.correctPosition(x, y, "camera")` (keeps the heading; the pose is now known); EVENT `POSE_FIX` |

"Refused" = EVENT `POSE_FIX_REFUSED:<reason>`, written only when the reason changes, so the log is not flooded. Telemetry: `Camera fix: <n> fixes, last <in> in, <s> s ago; refused: <reason>`. Log columns: `pose_fix_count`, `pose_fix_last_jump_in`.

**Why lists and not a key-value map.** A `Map<String, Subsystem>` would let code look one up by a word, but it adds string keys that can be mistyped (and only fail while the robot runs) and a harder loop. Nothing needs to look a part up: each has its own field name (`shooter`), and the lists are only for "do this to every part". They are written by name and walked with "for each", so there are no index numbers to remember.

---

## 4. The `Mechanism` base class

**Zone:** mentors. Students never edit this file; they only fill in the four hooks in their own mechanism. **Job:** the fixed frame every mechanism shares: name, FAULTED flag, safe update and stop, telemetry and log wrappers. **Pattern:** Template Method. It is one of the four team base classes (R3), it is not abstract, and nothing extends a mechanism further.

```java
public class Mechanism {
    private final String name;
    private boolean faulted = false;
    private String faultReason = "";

    public Mechanism(String name) {
        this.name = name;
    }

    // ===== HOOKS: your mechanism overrides these (all optional) =====
    /** Every loop: control loops and sensor reads. Never wait or sleep here. */
    protected void update() {
        // empty here: filled in with @Override
    }
    /** Put the devices in their safe state: motors off, servos where they hold nothing. */
    protected void stop() {
        // empty here: filled in with @Override
    }
    /** Your own telemetry lines (powers, speeds, sensor values). */
    protected void addDetails(Telemetry t) {
        // empty here: filled in with @Override
    }
    /** Match-log columns, the same every row: MatchLogger.value("intake_power", power);
     *  Log values kept in fields; do NOT read hardware here (this also runs while FAULTED). */
    protected void addLogValues() {
        // empty here: filled in with @Override
    }
    /** Your TelemetryConfig switch (return TelemetryConfig.INTAKE;). A FAULTED line always shows. */
    protected boolean isTelemetryOn() {
        return true;
    }
    /** OpMode ending: hand back what must be handed back (a webcam's stream). Not stop(): that also runs mid-match. */
    protected void close() {
        // empty here: only a camera fills it in
    }

    // ===== FIXED: Robot and test OpModes call these. Do not override. =====
    public final void runUpdate() {
        if (faulted) {
            return;
        }
        try {
            update();
        } catch (RuntimeException e) {
            markFaulted("error: " + e.getMessage());
        }
    }

    public final void runStop() {
        try {
            stop();
        } catch (RuntimeException e) {
            markFaulted("stop error: " + e.getMessage());
        }
    }

    public final void runClose() {   // once, from Subsystem.close(); runs even when FAULTED
        close();
    }

    public final void addTelemetry(Telemetry t) {
        if (faulted) {
            t.addData(name, "FAULTED: " + faultReason);
        } else if (isTelemetryOn()) {
            addDetails(t);
        }
    }

    public final void addLogData() {
        MatchLogger.value(name + "_faulted", faulted);
        addLogValues();
    }

    public final boolean isFaulted() {
        return faulted;
    }
    public final String getName() {
        return name;
    }

    /** A mechanism may call this itself, for example when it sees a problem. */
    protected final void markFaulted(String reason) {
        if (faulted) {
            return;
        }
        faulted = true;
        faultReason = reason;
        runStop();
        Alerts.raise(name + " FAULTED: " + reason, true);   // urgent; also an EVENT row
    }
}
```

**Rules for every mechanism**

- The constructor gets its devices with `hardwareMap.get(...)` and `HardwareNames`, sets directions and modes, and **never moves an actuator** (G304.H, G403).
- Public methods are verbs (`collect()`, `feed()`) and questions (`isUpToSpeed()`, `isOn()`). No states, no timers, no knowledge of other mechanisms.
- Every number comes from its `*Config`, looked up in `update()` every loop: a verb only records what was asked (`collecting = true`), so a Dashboard edit is used at once, in every OpMode. Hardware is written only when the value changed.
- A faulted mechanism ignores its verbs (each verb starts with `if (isFaulted()) return;`).

---

## 5. Mechanisms

Device names are goBILDA's (`DESIGN-REVIEW.md`, section 14). TODO(BioBuzz): ports, directions and numbers are first guesses until checked on the built robot. Every mechanism logs `<name>_faulted` plus the values below, and overrides `isTelemetryOn()` with its switch (`INTAKE`, `FEEDER`, `LAUNCHER`, `HIVE_CAMERA`, `OBJECT_CAMERA`).

### 5.1 Intake

This is what every student-zone mechanism looks like:

```java
/*
 * STUDENTS: you will change this file.
 * Intake.java - the roller that picks up POLLEN and NECTAR.            ROLE: mechanism
 * It only does what it is told: collect, reverse or stop. It never decides anything.
 */
public class Intake extends Mechanism {

    private DcMotorEx roller;

    public Intake(HardwareMap hardwareMap) {
        super("intake");
        roller = hardwareMap.get(DcMotorEx.class, HardwareNames.MOTOR_INTAKE);
        roller.setDirection(HardwareNames.MOTOR_INTAKE_DIRECTION);
        // Nothing moves here: robots must stay still during INIT (rule G304.H).
    }

    // ---- What the intake can do ----
    public void collect() {
        roller.setPower(IntakeConfig.COLLECT_POWER);
    }
    public void reverse() {
        roller.setPower(IntakeConfig.REVERSE_POWER);
    }
    public boolean isOn() {
        return roller.getPower() != 0;
    }

    // ---- Filled in for Mechanism ----
    @Override
    protected void stop() {
        roller.setPower(0);
    }

    @Override
    protected void addDetails(Telemetry t) {
        t.addData("Intake power", roller.getPower());
    }
}
```

| | |
| --- | --- |
| Devices | `MOTOR_INTAKE` (roller), `SERVO_INTAKE_LEFT` and `SERVO_INTAKE_RIGHT` (continuous servos turning the side wheels at the front corners; DESIGN-REVIEW section 14, H5). The sketch above shows the roller only |
| Verbs | `collect()` (roller `IntakeConfig.COLLECT_POWER`, side wheels `SIDE_COLLECT_POWER`), `reverse()` (`REVERSE_POWER`, `SIDE_REVERSE_POWER`); off = `runStop()`. All three devices always run together |
| Questions | `isCollecting()`, `isReversing()`, `getPower()` |
| `update()` | Nothing yet (stall detection is a future improvement, section 14) |
| Log | `intake_power`, `intake_side_power`; EVENT `INTAKE:power <p>, side wheels <s>` / `INTAKE:off` on each change. (Motor current is not logged: reading it is a hub command every loop; it comes with stall detection) |

### 5.2 Feeder

| | |
| --- | --- |
| Devices | `SERVO_FEEDER` (`windmillServo`): a continuous servo turning the StarterBot's 4-paddle windmill (DESIGN-REVIEW section 14, H1) |
| Verbs | `feed()` (turn: balls go into the flywheel one after another), `hold()` (power 0: the paddles keep the balls back), `holdBack()` (slowly backwards, so no ball reaches the flywheel; the same as `hold()` when `HOLD_BACK_ON` is false), `unjam()` (backwards); `stop()` = power 0 |
| Questions | `isFeeding()`, `isHoldingBack()`, `isUnjamming()`, `getPower()` |
| `update()` | Nothing (when and how long to feed is the state machine's job). A power is sent only when it changes |
| Config | `FeederConfig.FEED_POWER` (1.0), `UNJAM_POWER` (−0.5), `HOLD_BACK_ON` (true), `HOLD_BACK_POWER` (−0.15) |
| Log | `feeder_power`; EVENT `FEEDER:power <p>` / `FEEDER:off` on each change |

There is no Storage mechanism: the hopper has no sensors, so the robot does not know how many balls it holds or their colours. Storage sensing is a future improvement (section 14).

### 5.3 Launcher

| | |
| --- | --- |
| Devices | `MOTOR_LAUNCHER` (flywheel with encoder: a 1:1 bare motor, 28 ticks per turn, 96 mm wheel) |
| Verbs | `spinUp()` (`LAUNCH_RPM`), `idle()` (`IDLE_RPM`), `stop()` |
| Questions | `isUpToSpeed()` (within `SPEED_TOLERANCE_RPM`), `isFastEnoughToFeed()` (at least `MIN_FEED_RPM`), `getRpm()`, `getTargetRpm()` |
| `update()` | Reads the speed once per loop (`getVelocity()`, ticks/s → RPM with `TICKS_PER_REV`). Velocity control is in the motor (`RUN_USING_ENCODER`, `setVelocity`, PIDF from `LauncherConfig.SPEED_P/I/D/F`); `update()` re-sends the PIDF only when a Dashboard edit changed it. Zero power = FLOAT (coast) |
| Launch speed | `LauncherConfig.LAUNCH_RPM` (6000 on the robot, 2026-12-19; PIDF 1.145 / 0 / 0 / 11.45, `PIDF_TUNING.md`): ONE speed, tuned from `FieldConfig.LAUNCH_SPOT`, for both POLLEN and NECTAR (the robot does not know which ball is next). The launch spot is about the same distance from both CELLS (31 in to A, 33 in to B, from the guessed poses), so one speed serves before and after a TIP. A speed that follows the distance is a future improvement (section 14) |
| Log | `launcher_rpm`, `launcher_target_rpm` (also on the Dashboard graph) |

### 5.4 HiveCamera (USB webcam, looks up)

Optional (GR13): built only while `HardwareNames.USE_HIVE_WEBCAM` is true. Any UVC webcam; ours is an Arducam OV9281 (global shutter, monochrome). Nothing in the code is camera-specific: the lens calibration is in `TeamCode/src/main/res/xml/teamwebcamcalibrations.xml` (the SDK matches it by USB IDs and resolution).

| | |
| --- | --- |
| Devices | `WEBCAM_HIVE` (`WebcamName`, `tryGet`: missing = FAULTED "not found"). A `VisionPortal` (live view off, `WEBCAM_WIDTH_PX` × `WEBCAM_HEIGHT_PX`) with one `AprilTagProcessor`: `AprilTagGameDatabase.getBioBuzzTagLibrary()`, inches and degrees, `setCameraPose(...)` from the `WEBCAM_*` mount numbers, `setDecimation(WEBCAM_DECIMATION)`. Built in the constructor; streaming in INIT is allowed (not an actuator) |
| Verbs | none |
| Questions | about **our upward CELL** (`upCellSdkName()`, from `MatchInfo`): `seesUpCell()`, `getTagsSeen()` (0–4, from `percentClusterFound`), `getRangeIn()`, `getBearingDeg()` (`ftcPose`), `getRobotXInCellIn()`, `getRobotYInCellIn()`, `getRobotForwardInCellDeg()` (from `robotPose`: the robot in the CELL's frame; forward = yaw + 90 because the SDK's robot faces +y; y and forward negated when `CameraConfig.CELL_FRAME_MIRRORED`), `getOtherCellSeen()` (SDK name or ""), `getAgeMs()` (from `frameAcquisitionNanoTime`), `getCameraState()`, `getFps()`, `isOn()` |
| `update()` | Camera state `ERROR` → FAULTED (USB, or a size it does not offer). Not yet `STREAMING` → nothing. Streaming but no new picture for `WEBCAM_NO_PICTURE_MS` (2000) → FAULTED "no pictures" (a loose USB cable; the fix then stops). Once streaming, set the exposure once: `WEBCAM_EXPOSURE_MS` > 0 and the camera supports manual exposure → manual exposure and `WEBCAM_GAIN` (kept inside its limits); otherwise automatic, with a WARNING if manual was asked for and not supported. Then `getFreshDetections()` (null = no new picture: keep the last answers): the `AprilTagClusterDetection` whose `metadata.name` is our upward CELL gives the answers; any other cluster's name is kept as `otherCellSeen` |
| `close()` | `portal.close()`, from `Robot.endMatch()` (through `Subsystem.close()`) and from Test: Camera and Field Check 12's `stop()` |
| Config | `WEBCAM_WIDTH_PX` (640), `WEBCAM_HEIGHT_PX` (400), `WEBCAM_EXPOSURE_MS` (0 = automatic), `WEBCAM_GAIN`, `WEBCAM_DECIMATION` (2), `WEBCAM_RIGHT_IN`, `WEBCAM_FORWARD_IN`, `WEBCAM_UP_IN`, `WEBCAM_YAW_DEG`, `WEBCAM_PITCH_DEG`, `WEBCAM_ROLL_DEG` (all 0 = straight up), `WEBCAM_CALIBRATED` (false), `CELL_FRAME_MIRRORED` (false); the manual's AprilTag numbers and the SDK cluster names as `final` values (RED CELL A = 34–37 "RED AUDIENCE", RED CELL B = 30–33 "RED SCORING", BLUE CELL A = 42–45 "BLUE SCORING", BLUE CELL B = 38–41 "BLUE AUDIENCE"). The size, mount numbers and decimation are read when it is built (INIT again after a change) |
| Log | `hive_cam_up_cell_seen`, `hive_cam_tags`, `hive_cam_range_in`, `hive_cam_x_in_cell`, `hive_cam_y_in_cell`, `hive_cam_forward_in_cell_deg`, `hive_cam_age_ms`, `hive_cam_other_cell_seen` |
| Used by | Test: Camera and Field Check 12, with `FieldPaths.fieldPoseFromUpCell(x, y, forward, isRed)` (turns the CELL-frame answers into a field `Pose` using `upCellPose`, whose heading is now `FieldConfig.CELL_A_FACING_DEG` / `CELL_B_FACING_DEG`). `drive/CameraPoseFix` (section 3.5), through `VisionSubsystem`'s questions. `HiveCamera.ourOtherCellSdkName()` for `CELL_MISMATCH` |

### 5.5 ObjectCamera (HuskyLens, colour recognition)

Optional (GR13): built only while `HardwareNames.USE_OBJECT_HUSKYLENS` is true.

| | |
| --- | --- |
| Devices | `HUSKYLENS_OBJECT` (I2C, `tryGet`: missing = FAULTED "not found"; `knock()` false = FAULTED "not answering"), `selectAlgorithm(COLOR_RECOGNITION)` in the constructor (not an actuator) |
| Verbs | none |
| Questions | `seesRedNectar()`, `seesBlueNectar()`, `seesPollen()`, `seesOurNectar()`, `seesOpponentNectar()` (from `MatchInfo`'s alliance), `getOffsetPx(learnedId)` (+ = right of the middle), `getWidthPx(learnedId)`, `getAgeMs()`, `isOn()` |
| `update()` | Every `CameraConfig.OBJECT_SAMPLE_MS` (100), read `blocks()` and keep them |
| Config | `OBJECT_SAMPLE_MS`, `OBJECT_IMAGE_WIDTH_PX` (320), the learned ids `RED_NECTAR_ID` (1), `BLUE_NECTAR_ID` (2), `POLLEN_ID` (3) |
| Log | `obj_cam_red_nectar`, `obj_cam_blue_nectar`, `obj_cam_pollen`, `obj_cam_age_ms` |
| Used by | Test: Camera and Field Check 12. Nothing acts on its answers yet (`DESIGN-REVIEW.md`, section 15, C4) |


---

## 6. Drive

**Job:** driving operations over Pedro's follower. **Patterns:** Facade (Pedro's follower), Adapter (stick values → `DrivePowers`). Replaces `parts/DriveBase` and `subsystems/Drive`. It is the only team class that calls `Constants.create(hardwareMap)`. It is not a Mechanism: stop-all never stops the drivetrain.

| Group | Methods |
| --- | --- |
| Setup | `Drive(hardwareMap)`, `setAlliance(isRed)`, `setStartingPose(pose)` (pose known), `setStartingPoseFacingAway()` (heading only, pose **not** known) |
| Driver driving (S1) | `driveWithSticks(forward, right, clockwise)`: field-centric unless robot-centric is on; `driveWithSticksAimedAt(forward, right, targetHeadingDeg)`: field-centric powers, then Pedro's `ManualDrive.headingLock(follower, PIDController, powers, target)` replaces the turn (gains `DriveConfig.AIM_P`, `AIM_D`; in robot-centric mode it drives without turning); `resetHeading()`; `switchDriveMode()`; `useRobotCentric(reason)`, `useFieldCentric(reason)`; `isFieldCentric()` |
| Path driving (S2, S3) | `followPath(path)`; `driveTo(pose)`: a straight line, or, closer than `DriveConfig.MIN_PATH_IN`, no path (Pedro 3.0.2 throws `Line cannot have zero length`) but `follower.hold(pose)`, which also turns; `isAtTarget()`: path done, or that turn within `TURN_DONE_DEG` (`isPathDone()` is already true during a hold); `isDrivingItself()` (Pedro FOLLOW or HOLD); `isPathDone()`; `holdHere()`; `stopDrivingItself()` (back to manual, zero power) |
| Pose | `getPose()`, `getX()`, `getY()`, `getHeadingDegrees()` (−180 to 180), `setPose(pose, reason)` (logged), `correctPosition(xIn, yIn, reason)` (x and y only, the heading kept: the camera fix), `setPoseAtResetCorner()` ("set pose here", D-pad left), `isPoseKnown()` |
| Health | `getPinpointStatus()` (the same Pinpoint object Pedro reads; status only), `getHeadingSetCount()` (+1 whenever our code sets the heading, so it is not taken for a jump), `forgetPose(reason)` |
| Loop | `update()` (Pedro's `follower.update()`, every loop), `addTelemetry(t)`, `addLogData()` (pose, heading speed, Pinpoint status, Pedro mode, drive mode, pose known, sticks), `addDrawing()` |
| Field Checks only | `updatePoseOnly()` (the localizer only: an idle follower brakes the motors in every `update()`, which fights a hand push), `zeroPose()`, `driveDirectly(forward, left)` and `coast()` (Field Check 07: `follower.drivetrain.drive(...)` / `stop(false)`), `getForwardSpeedInPerS()`, `getLeftSpeedInPerS()`, `getSpeedInPerS()` |

**Rules**

- Field-centric: `ManualDrive.fieldCentric(powers, heading, −driverHeading)`; robot-centric skips the rotation. Every switch is a `CHANGE:Drive` EVENT (from `StateLog`). Moving a stick while a path runs logs `ASSIST_CANCELLED:stick`.
- `isPoseKnown()` is true after `setStartingPose` (auto, or the pose from `PoseMemory`) or `setPose` (set-pose-here, camera); false after `setStartingPoseFacingAway()` and after a Pinpoint fault. Assist buttons check it.
- Speed and acceleration limits for paths come from Pedro's `ForesightConfig` in `pedro/Constants.java`. Sticks drive at full power.
- Pinpoint status: see Known implementation challenges.

---

## 7. State machines

Every state machine has the same four sections (R3): **1. States** (the `enum`, one comment per value), **2. Commands** (`start(...)`, `cancel()`: they only call `goTo`), **3. `update()`** (one `case` per state, marked DO / CHECK / GO), **4. Bookkeeping** (`goTo(state, reason)`, `isBusy()`, `getState()`, `addTelemetry(t)`, `addLogData()`). Every waiting state has a timeout that goes to `IDLE` with a logged reason. They `implement StateMachine` (section 3.2), get their mechanisms in the constructor (dependency injection), live in the subsystem that owns those mechanisms, and never call each other, a subsystem or Robot.

### 7.1 LaunchStateMachine (Feeder + Launcher; in ShooterSubsystem)

```
          start()               up to speed
   IDLE ------------> SPINNING_UP ----------------> FEEDING
    ^                  |      ^                      |    |
    |  timeout/cancel  |      +-- flywheel too slow -+    |
    +------------------+          (or a HIVE TIP)         |
    +--------------- fed FEED_TOTAL_MS in total ----------+
```

| State | DO | CHECK → GO | Timeout |
| --- | --- | --- | --- |
| `IDLE` | `feeder.hold()`, `launcher.idle()` (once, on entry) | – | – |
| `SPINNING_UP` | `feeder.holdBack()` before the first ball, `feeder.hold()` after it; `launcher.spinUp()` (every loop, so a Dashboard edit of `LAUNCH_RPM` counts at once) | up to speed and no TIP pause → `FEEDING` | `LauncherConfig.SPIN_UP_TIMEOUT_MS` → `IDLE` "spin-up timeout" (warn, and an urgent ALERT `LAUNCHER TIMEOUT`: the gamepads rumble) |
| `FEEDING` | `feeder.feed()`, keep the speed | fed in total (earlier FEEDINGs + this one) ≥ `FEED_TOTAL_MS` → `IDLE` "hopper empty"; else `!launcher.isFastEnoughToFeed()` → `SPINNING_UP` "flywheel too slow"; else a TIP pause → `SPINNING_UP` "HIVE tipped". Leaving FEEDING adds its time to the total (EVENT `LAUNCH:fed <ms> of <total> ms`) | `FEED_TOTAL_MS` itself |

`start()` is refused with a warning when the feeder or launcher is FAULTED, or while already launching.

The feeder is a windmill on a continuous servo (goBILDA StarterBot), run the way goBILDA's example runs it: nonstop while the flywheel is fast enough. Each ball slows the flywheel; below `MIN_FEED_RPM` the windmill stops until the flywheel is back up to speed (the old RECOVERING state is the same as SPINNING_UP, so it was merged). The robot cannot count balls, so it does not try: it feeds for `FEED_TOTAL_MS` in total, enough to empty a full hopper. It never runs the intake (DESIGN-REVIEW section 14, H2). Telemetry shows "Fed x of y s".

**Hold back.** A continuous servo cannot stop at a chosen angle, so a stopped windmill may leave a gap and a ball can touch the flywheel early. Outside a launch, `Robot.update()` calls `shooter.setIntakeOn(intake.isOn())` every loop: with the intake on, or the flywheel spun up early (`spinUp()`), the windmill turns slowly backwards. During a launch only the state machine commands the feeder. `FeederConfig.HOLD_BACK_ON` switches it off.

The flywheel always spins at `LAUNCH_RPM`, so the state machine does not need to know where the robot is (it does not use Drive). After the operator presses "TIPPED", `MatchInfo.secondsSinceTip()` stops the windmill for `LauncherConfig.TIP_PAUSE_MS` (manual 10.5.1).

---

## 8. Paths and game state

### 8.1 The HIVE, in `MatchInfo`

Which of our two CELLS faces up, and how many TIPS we have, are match facts like the alliance, so they live in `helpers/MatchInfo.java`. Its fields are `static`, so they survive from Auto to TeleOp.

| Method | Does |
| --- | --- |
| `resetForNewMatch()` | Auto `init()` only: up CELL = the setup position (`FieldConfig.START_CELL_A_UP`), TIPS = 0 |
| `markHiveTipped()` | Flip the up CELL, TIPS + 1, note the time, log `HIVE_TIP:<n>` |
| `isCellAUp()` | Which CELL faces up |
| `getTipCount()`, `getNectarAllowed()` | For the header: the human player may enter one NECTAR per TIP (G426) until 60 s left |
| `secondsSinceTip()` | For the launch pause after a TIP |

### 8.2 FieldPaths (`drive/FieldPaths.java`)

**Zone:** students. **Job:** build every Pedro path, in one file. **Pattern:** Factory method. Pedro's path API (`Paths.line`, `Paths.curve`, `PoseFactory`) appears only here and in `Drive`.

| Method | Path |
| --- | --- |
| `place(xIn, yIn, headingDeg, isRed)` | RED: the pose as written. BLUE: turned 180° about (72, 72), `PoseFactory.degrees().mirrorX(72).mirrorY(72)`. (The Requirements call this `forAlliance`.) `launchSpot`, `loadingPark`, `loadingApproach`, `resetCorner` use it |
| `nearWallStart(isRed)`, `allianceWallStart(isRed)` | `FieldConfig.NEAR_WALL_START_*`, `ALLIANCE_WALL_START_*`: where Auto starts. Near = our GARDEN's wall, far = across from it, alliance = our drivers' wall (true for RED and BLUE) |
| `farWallStart(isRed)`, `farWallAimed(isRed)`, `loadingParkFarEnd(isRed)` | Routine 5's start (also its launch place, facing the upward CELL) and its park place |
| `gardenLineup(alongNearWall, isRed)`, `gardenStop(...)` | `FieldConfig.GARDEN_*`, for routine 3 (true) or 4 (false) |
| `upCellPose(isRed)` | `FieldConfig.CELL_A_*` or `CELL_B_*`, from `MatchInfo.isCellAUp()` |
| `aimHeadingDeg(robot, isRed)` | For the aim button |
| `launchSpotAimed(isRed)` | A place: `FieldConfig.LAUNCH_SPOT_*`, but facing the upward CELL (Auto's GO_TO_LAUNCH_SPOT) |
| `isAlreadyAt(here, target)` | true closer than `DriveConfig.MIN_PATH_IN`: make no line |
| `lineTo(from, to)` | Straight line, turning on the way (launch spot: A button and Auto) |
| `curveToLoadingZone(from, isRed)` | Curve pulled toward `LOADING_APPROACH`, to `LOADING_PARK` |
| `collectGarden(from, alongNearWall, isRed)` | Curve into the GARDEN, ending straight along the wall; constant heading |
| `gardenToLaunchSpot(from, alongNearWall, isRed)` | Curve back, bent at the lineup place so the robot has room to turn |
| `gardenToLoadingZone(from, isRed)` | Park from the GARDEN (park-by guard), around the FLOWER; constant heading |
| `farWallToLoadingZone(from, isRed)` | Routine 5's park: away from the far wall first (a FLOWER); constant heading |
| `lineToLoadingZone(from, isRed)` | Straight line to `LOADING_PARK`, constant heading (a turn so close to the wall would push a corner into it) |
| `straightAhead(from, in)`, `square(from, sideIn)` | Field Checks 08 and 09, from wherever the robot is, constant heading |
| `isOnOwnSide(path, isRed)` | Samples 20 points: the centre stays `OWN_SIDE_MARGIN_IN` inside our half (G402) |
| `avoidsHive(path)` | Samples 20 points: none inside `FieldConfig.HIVE_KEEP_OUT_*` (G409, G417) |

Every path names its heading plan (`.linear(...)` or `.constant(...)`), or Pedro 3 stops with an error.

---

## 9. OpModes

### 9.1 BioBuzzTeleOp

```java
public void init()       { build Robot, GamepadInputs }
                           // NO actuator commands here (G403)
public void init_loop()  { D-pad left/right switches the alliance; show battery and pose-from-auto or "S1: no auto pose" }
public void start()      { robot.startMatch("BioBuzzTeleOp", MatchClock.TELEOP_S); drive.setAlliance(MatchInfo.isRed());
                           pose from PoseMemory -> drive.setStartingPose (pose known)
                           else drive.setStartingPoseFacingAway() (S1) }
public void loop() {
    handleDriver();
    handleOperator();
    robot.update();
    rumbleForEvents();
    showTelemetry();
}
public void stop() {
    robot.endMatch();
}

private void handleDriver() {
    boolean faceAway = driver.isYPressed();
    boolean switchMode = driver.isXPressed();
    boolean goToLaunchSpot = driver.isAPressed();
    boolean goToLoadingZone = driver.isBPressed();
    boolean aim = driver.isRightBumperHeld();
    boolean sticksMoved = driver.areSticksMoved();      // deadzone is inside GamepadInput

    // S2 assists: DriveToSpot refuses them (false, with a warning) while the pose is not known
    if (goToLaunchSpot && !robot.driveToSpot.launchSpot()) {
        driver.rumble(RUMBLE_REFUSED_MS);
    }
    if (goToLoadingZone && !robot.driveToSpot.loadingZone()) {
        driver.rumble(RUMBLE_REFUSED_MS);
    }

    // Manual driving. Moving a stick ALWAYS takes the robot back, even in the middle of a path.
    if (sticksMoved || !robot.drive.isDrivingItself()) {
        if (aim) {
            robot.drive.driveWithSticksAimedAt(driver.getLeftStickY(), driver.getLeftStickX(), robot.shooter.getAimHeadingDeg());
        } else {
            robot.drive.driveWithSticks(driver.getLeftStickY(), driver.getLeftStickX(), driver.getRightStickX());
        }
    }
    if (faceAway) {
        robot.drive.resetHeading();
    }
    if (switchMode) {
        robot.drive.switchDriveMode();
    }
    // D-pad left held 1 s: robot.drive.setPoseAtResetCorner();  Back: MatchLogger.event("MARK", "driver")
}

private void handleOperator() {
    boolean intakeOnOff = operator.isAPressed();
    boolean spitOut = operator.isBHeld();
    boolean spitOutReleased = operator.wasBReleased();
    boolean unjam = operator.isXHeld();
    boolean unjamReleased = operator.wasXReleased();
    boolean launchAll = operator.isRightTriggerPressed();
    boolean tipped = operator.isLeftBumperPressed();
    boolean spinUp = operator.isYPressed();
    boolean stopAll = operator.isDpadDownPressed();

    if (intakeOnOff) {
        robot.intake.toggle();
    }
    if (spitOut) {
        robot.intake.reverse();   // also how opponent NECTAR goes back out (G408)
    }
    if (spitOutReleased) {
        robot.intake.stop();
    }
    if (unjam) {
        robot.shooter.unjam();   // frees a stuck ball; cancels a launch
    }
    if (unjamReleased) {
        robot.shooter.stopUnjam();
    }
    if (launchAll) {
        robot.shooter.launch();   // lands best from our launch spot (driver's A)
    }
    if (tipped) {
        MatchInfo.markHiveTipped();
    }
    if (spinUp) {
        robot.shooter.spinUp();
    }
    if (stopAll) {
        robot.stopMechanisms();
    }
}

/** Rumbles: only OpModes touch gamepads. */
private void rumbleForEvents() {
    if (robot.hasNewUrgentAlert()) {
        driver.rumble(RUMBLE_ALERT_MS);
        operator.rumble(RUMBLE_ALERT_MS);
    }
    if (robot.clock.justReachedSecondsLeft(ONE_MINUTE_WARNING_S)) {   // NECTAR + FLOWERS unlocked
        driver.rumble(...);
        operator.rumble(...);
    }
    if (robot.clock.justReachedSecondsLeft(PARK_WARNING_S)) {   // time to PARK
        driver.rumble(...);
    }
}
```

### 9.2 BioBuzzAuto and the routines (`auto/routines/`)

**BioBuzzAuto** is the frame every routine shares. `init()`: build Robot, `MatchInfo.resetForNewMatch()`, `PoseMemory.clear()`, `robot.shooter.holdPreloads()` (the only actuator move in any INIT). `init_loop()`: D-pad left/right = alliance, D-pad up/down = `AutoConfig.ROUTINE` (the Dashboard edits the same field); a changed value makes a new routine object (`makeRoutine(name)`, one `case` per name). Then `routine.checkPaths(isRed)` builds its paths from the planned places, draws them and shows `!!! PATH WARNING` if one fails `isOnOwnSide` or `avoidsHive`. The routine the INIT screen showed last is the one that runs. `start()`: `robot.startMatch("BioBuzzAuto", MatchClock.AUTO_S, "routine=... delay_s=...")`, `drive.setStartingPose(routine.startPose(isRed))`, EVENT `AUTO_PATH_OFFSIDE` if INIT warned. `loop()`: park-by guard, `runStep()`, `robot.update()`, `PoseMemory.save(...)`, telemetry. `stop()`: `robot.endMatch()`, save the pose.

| Step | First loop | Done when | Timeout (`AutoConfig`) |
| --- | --- | --- | --- |
| `WAIT_DELAY` | – | `START_DELAY_S` passed | – |
| `RUN_ROUTINE` | `routine.begin()` | `routine.isFinished()` | each routine step has its own |
| `PARK` | `robot.stopMechanisms()`, `followPath(routine.parkPath(here, isRed))`; already there: `holdHere()`; EVENT `PATH_WARNING` if the path from here hits the HIVE (it still drives) | path done | `PARK_TIMEOUT_MS` |
| `DONE` | – | – | – |

**AutoRoutine** (mentors, plain base class, Template Method). A routine fills in `getPlaceText(isRed)`, `getPlanText()`, `isMeasured()`, `startPose(isRed)`, `parkPlace(isRed)`, `parkPath(from, isRed)`, `checkMyPaths(isRed)`, `update()`, `getStepName()`, and keeps its own `enum Step` and `goToStep(...)`. The base gives it `isFirstLoop()`, `stepChanged(...)` (log + timer), `secondsInStep()`, `isTimedOut(ms)`, `stopDriveOnTimeout()`, `stopLaunchOnTimeout()`, `finish(reason)`, `checkDriveTo(...)`, `checkPath(...)`.

| Routine | Step | First loop | Done when | Timeout |
| --- | --- | --- | --- | --- |
| `LaunchLoadingZoneParkRoutine` | `GO_TO_LAUNCH_SPOT` | `drive.driveTo(FieldPaths.launchSpotAimed(isRed))` (already there: only turns) | `drive.isAtTarget()` | `DRIVE_TIMEOUT_MS` → `holdHere()`, go on |
| | `LAUNCH` | `robot.shooter.launch()` | `!robot.shooter.isLaunching()` | `LAUNCH_TIMEOUT_MS` → cancel, finish |
| `LoadingZoneParkRoutine` | (none) | – | at once | – |
| `LaunchGardenCollectLaunchLoadingZoneParkRoutine(robot, alongNearWall)` | `GO_TO_LAUNCH_SPOT`, `LAUNCH` | as above | as above | as above, go on |
| | `CHECK_HIVE_TIP` | – | camera off or FAULTED: at once, `canLaunchAgain` = true (regular flow); else after `HIVE_CHECK_MS`: `vision.seesUpCell()` only = no TIP (`canLaunchAgain`), `vision.seesOurOtherCell()` only = `MatchInfo.markHiveTipped()`, none or both = can't tell. EVENT `HIVE_CHECK:<answer>` | – |
| | `GO_TO_GARDEN` | `drive.driveTo(gardenLineup)` | `isAtTarget()` | `DRIVE_TIMEOUT_MS` → finish |
| | `COLLECT` | `intake.collect()`, `followPath(collectGarden)` | path done: `canLaunchAgain` → `BACK_TO_LAUNCH_SPOT`; a TIP and `LAUNCH_FROM_PARK_AFTER_TIP` → `GO_TO_PARK_SPOT`; else finish (keep the POLLEN) | `COLLECT_TIMEOUT_MS` → the same |
| | `BACK_TO_LAUNCH_SPOT` | `followPath(gardenToLaunchSpot)` (intake still on) | path done | `DRIVE_TIMEOUT_MS` → finish |
| | `LAUNCH_AGAIN` | `intake.stop()`, `shooter.launch()` | not launching | `LAUNCH_TIMEOUT_MS` → finish |
| | `GO_TO_PARK_SPOT` | `followPath(gardenToLoadingZone)` | path done | `DRIVE_TIMEOUT_MS` → finish |
| | `AIM_FROM_PARK` | `drive.driveTo(loadingParkAimed)` | `isAtTarget()` | `DRIVE_TIMEOUT_MS` → finish (keep the POLLEN) |
| | `LAUNCH_FROM_PARK` | the same as `LAUNCH_AGAIN` | not launching | `LAUNCH_TIMEOUT_MS` → finish |
| `WaitHiveTipLaunchLoadingZoneParkRoutine` | `WAIT_HIVE_TIP` | – | `HIVE_TIP_WAIT_S` after PLAY → `MatchInfo.markHiveTipped()` | – |
| | `AIM` | `drive.driveTo(farWallAimed)` | `isAtTarget()` | `DRIVE_TIMEOUT_MS` → go on |
| | `LAUNCH` | `shooter.launch()` | not launching | `LAUNCH_TIMEOUT_MS` → finish |

**Locked routines:** `isMeasured()` returns a `FieldConfig ..._MEASURED` switch; `BioBuzzAuto.pickRoutine()` skips a routine that returns false (the first one is never locked). **Seeing a TIP:** only the HIVE camera can, and only routines 3 and 4 ask it.

Park-by guard: `if (robot.clock.secondsSinceStart() > AutoConfig.PARK_BY_S && step is before PARK) goToStep(PARK, "park-by time")`, with EVENT `PARK_BY:<step> <routine step>`. Every timeout writes EVENT `TIMEOUT:<step>`; every step change, of the OpMode and of the routine, is a `CHANGE:Auto` EVENT (`StateLog`).

### 9.3 Test OpModes (group "Tests")

| OpMode | Builds | Buttons |
| --- | --- | --- |
| `Test: Drive` | `new Drive(hardwareMap)` | sticks, Y, X, A/B assists (pose set to the field centre at start) |
| `Test: Intake`, `Test: Feeder`, `Test: Flywheel Speed` | that mechanism only | one button per verb; telemetry shows every question's answer |
| `Tuning: Flywheel PIDF` | nothing: the launcher motor straight from `hardwareMap` (`HardwareNames` name and direction), one-time use | X = full power, `RUN_WITHOUT_ENCODER`, records the top ticks/s, the full-power time to `LAUNCH_RPM` (a CHECK line if it is longer than `SPIN_UP_TIMEOUT_MS`) and the battery (before, lowest, highest); shows F = 32767 ÷ top ticks/s, REV's starting P = 0.1 F, I = 0, D = 0 to type into `LauncherConfig`; B = stop. Each measurement adds a row to `/sdcard/FIRST/data/biobuzz-tuning/pidf_tuning.csv` (own folder: `LogSummary` reads every file in `biobuzz-logs`) |
| `Test: HIVE Camera` | `HiveCamera` | gamepad 1 D-pad left/right = alliance, B = flip the upward CELL. State and fps, tags seen, range and bearing, the robot under the CELL and on the field (`FieldPaths.fieldPoseFromUpCell`), other CELL, picture age, "not calibrated". `stop()` closes the webcam |
| `Test: Object Camera` | `ObjectCamera` | no buttons. Each colour seen (red NECTAR, blue NECTAR, POLLEN), with its offset |
| `Test: Launch Sequence` | `Robot` | start / cancel, shows state and history; measures each dip below the start line (`LAUNCH_RPM − SPEED_TOLERANCE_RPM`) after the first up-to-speed of a launch: lowest RPM, drop, recovery time to the start line (dips under 25 RPM below it are noise); shows the dips and the biggest drop against the gap to `MIN_FEED_RPM`; one `DROP` event per dip |
| `Test: Parts` | nothing but `hardwareMap` (`tryGet`) | D-pad up/down picks a device from `HardwareNames.ALL_DEVICES` (missing ones listed); left stick Y = motor or continuous-servo power (≤ `ControlsConfig.PARTS_TEST_MAX_POWER`), right stick Y = servo nudge, X = servo middle. Each device is tried as `DcMotorEx`, `Servo` and `CRServo`; it shows the direction as wired (the `HardwareNames` REVERSED values are not applied) |
| `Robot Check` | Pinpoint and drive motors from `hardwareMap.tryGet` (no follower) | Steps BATTERY, PINPOINT, GYRO_STILL, DRIVE_MOTORS, LOGGER, DONE; A = next, B = repeat; in DRIVE_MOTORS A = forward, X = wrong way; limits `HealthConfig.CHECK_*`; ends READY FOR MATCH |
| `Log Viewer` | nothing (`helpers/LogSummary`) | D-pad picks one of the 10 newest logs; A reloads. Works in INIT |

Every test OpMode writes a match log (its name is in the file name), except the two camera tests and Log Viewer.

### 9.4 Field Checks (group "Field Checks")

All are mentor zone and share `helpers/FieldCheckHelper` (grades, results, `FIELDCHECK_<nn>` events) and `configurations/FieldCheckConfig`. Each shows its instructions on screen.

| OpMode | Builds | How it measures |
| --- | --- | --- |
| 01 Hardware | `hardwareMap` only | `tryGet` every `ALL_DEVICES` name; hubs answering (`LynxModule`, not "not responding", voltage > 0); Pinpoint READY after 2 s of `update()`; object camera `knock()`; HIVE webcam found (`WebcamName`). A camera switched off is skipped and shows "off" (`HardwareNames.isSwitchedOff(name)`) |
| 02 Battery | `BatteryMonitor` | 2 s average; sets the resting voltage and "battery differs" for 07–09 |
| 03 Still | `Drive` (`updatePoseOnly`) | Worst heading creep in 10 s; Pinpoint always READY |
| 04 Push | `Drive` (`updatePoseOnly`) | `zeroPose()`, crew pushes 48 in forward then 48 in sideways; distance and drift |
| 05 Spin | `Drive` (`updatePoseOnly`) | Adds up every heading change (short way) over 4 hand turns |
| 06 FieldCentric | `Drive` | Driver drives; A = moved away, B = didn't |
| 07 Brake | `Drive` (`updatePoseOnly`, `driveDirectly`, `coast`) | Copy of Pedro's deceleration tuner: power 1 to `BRAKE_TEST_SPEED_IN_PER_S`, coast, average slow-down until < 1 in/s; forward then left; vs the baseline (15 %) |
| 08 Line | `Drive` + `FieldPaths.straightAhead` | End error after `SETTLE_MS`, overshoot, settle time; vs baseline + 0.75 in |
| 09 Square | `Drive` + `FieldPaths.square` | Back to (0, 0): position and heading error |
| 10 Wall | `Drive` (`updatePoseOnly`) | Zero on one wall, square on another: distance from the nearest 90° |
| 11 Mechanisms | `Robot` | Intake runs 1 s; launcher up to speed within `SPIN_UP_TIMEOUT_MS`; no mechanism FAULTED |
| 12 Camera | `HiveCamera`, `ObjectCamera` | Part 1, robot on our launch spot facing the upward CELL: the share of pictures that see that CELL over 1 s after first seeing it (PASS ≥ `CAMERA_SEEN_FRACTION`, WARN below, FAIL if not seen in 10 s); once `WEBCAM_CALIBRATED`, the camera's field position vs the launch spot (`FieldCheckHelper.grade` with `CAMERA_POSE_TOLERANCE_IN`), else a WARN "position not checked". Part 2: red NECTAR, blue NECTAR, POLLEN, one at a time: A, then the colour must be seen within `OBJECT_COLOUR_WAIT_S`. One result, the worse of the two parts; a camera that is off = WARN, FAULTED at INIT = FAIL |
| 13 Summary | nothing | Every result of this app session, battery sag, FAIL/WARN count; logs `SUMMARY_<nn>` |

---

## 10. Helpers and configurations

**Helpers** (public methods; `try`/`catch` and `List` allowed here only)

| Helper | Public methods |
| --- | --- |
| `StateTimer` | `reset()`, `seconds()`, `milliseconds()`, `isTimeUp(ms)` |
| `StateLog` | `new StateLog(name)`; `record(from, to, reason)` and `warn(msg)` (each also a match-log EVENT), `getLastChange()`, `getWarning()`, `addTo(t, state, timer, busy)` |
| `GamepadInput` | sticks with deadzone (`getLeftStickY()` …), `areSticksMoved()`, `isXPressed()` / `isXHeld()` per button, `wasAReleased()`, `wasBReleased()`, `wasXReleased()`, `wasYReleased()`, `wasLeft/RightBumperReleased()` (their own memory, so a press read and a release read of one button don't clash), `isDpadLeftHeldFor(ms)`, `rumble(ms)`, `setLedColor(r, g, b)`, `getLastUpdateMs()` |
| `AllianceColor` | `enum AllianceColor { RED, BLUE }` |
| `MatchInfo` | static `alliance` (an `AllianceColor`, RED until chosen), `fieldName`; `isRed()`, `switchAlliance()`; the HIVE: `resetForNewMatch()`, `markHiveTipped()` (EVENT `HIVE_TIP`), `isCellAUp()`, `getUpCellName()`, `getTipCount()`, `getNectarAllowed()` (one per TIP; the header says "NECTAR open" with 1:00 left in TeleOp), `secondsSinceTip()` |
| `PoseMemory` | `save(pose)`, `hasPose()`, `getPose()`, `secondsSinceSaved()`, `clear()` |
| `MatchClock` | One per Robot (`robot.clock`). `AUTO_S`, `TELEOP_S`; `start(lengthS)` (0 = tests: no clock), `update()`, `hasStarted()`, `isTeleOp()`, `secondsSinceStart()`, `secondsLeft()`, `justReachedSecondsLeft(s)`, `getTimeLeftText()` |
| `DashboardTelemetry` | `create(telemetry)` |
| `FieldDrawing` | `drawRobot(x, y, headingDeg)`, `drawPath(path)`, `drawCell(pose)`, `drawPoint(x, y)`, `graph(name, value)` (`TelemetryPacket.put`, the Dashboard graph), `send()` (every `DS_TRANSMIT_INTERVAL_MS`) |
| `MatchLogger` | static. `start(opModeName, batteryVolts)`, `start(opModeName, batteryVolts, extraHeader)`, `isRowDue()`, `value(column, number or boolean)`, `endRow()`, `event(type, text)`, `stop(endText)`, `getFolder()`, `getFreeStorageMb()`. No thread: a `BufferedWriter` saved every `LogConfig.FLUSH_S`; deletes old files at PLAY; a file error turns logging off with one ALERT |
| `BatteryMonitor` | `getVoltage()`: the lowest hub voltage, read at most every `HealthConfig.BATTERY_SAMPLE_MS` |
| `HealthMonitor` | One per Robot. `start()`, `update()` (loop time, low battery, Pinpoint not READY, heading jump), `getLoopMs()`, `addLogData()` (`loop_ms`, `worst_loop_ms`, `battery_v`), `getSummary()` (for the END line) |
| `Alerts` | static. `raise(text, urgent)` (also an EVENT row), `getMessage()` (shown `TelemetryConfig.ALERT_SHOW_S`), `takeUrgent()`, `clear()` |
| `FieldCheckHelper` | static. `start(opModeName, volts)` (sets `MatchInfo.fieldName`), `stop()`, `grade(error, tolerance)`, `gradeAgainstBaseline(measured, baseline, fraction)` (no baseline = WARN), `worse(a, b)`, `record(n, grade, text)` (static arrays + `FIELDCHECK_<nn>` EVENT; a 07–09 FAIL becomes WARN when the battery differs), `getGrade(n)`, `getText(n)`, `show(t, n)`, `setRestingBattery(v)`, `noteDrivingBattery(v)` |
| `LogSummary` | `LogSummary.newest(count)` (newest first); per file: `getStartText()`, `getOpModeName()`, `getAlliance()`, `getDurationS()`, `getAlertCount()`, `getLastAlert()`, `getWorstLoopMs()`, `getLowestBatteryV()`, `getBatteryAtPlayV()`, `getTimeoutCount()`, `getRowCount()`, `hasEndLine()`, `getShortText()` |

**Configurations** (`@Config`, `public static`, not `final`, except `HardwareNames`)

| Class | Main values (starting values, TODO(BioBuzz) to tune) |
| --- | --- |
| `HardwareNames` | device names with hub and port; `ALL_DEVICES` array; motor and servo count (≤ 8 each); the camera switches `USE_HIVE_WEBCAM`, `USE_OBJECT_HUSKYLENS` (both false until fitted) and `isSwitchedOff(name)` |
| `DriveConfig` | `STICK_DEADZONE` (0.05), `RED_DRIVER_HEADING_DEG` (0), `BLUE_DRIVER_HEADING_DEG` (180), `AIM_P` (1.0), `AIM_D` (0.05), `MIN_PATH_IN` (2), `TURN_DONE_DEG` (2) |
| `FieldConfig` | `FIELD_CENTRE_IN`; `NEAR_WALL_START_*`, `ALLIANCE_WALL_START_*`, `FAR_WALL_START_*`; `GARDEN_*`; the locks `FAR_WALL_MEASURED`, `GARDEN_NEAR_WALL_MEASURED`, `GARDEN_ALLIANCE_WALL_MEASURED` (false); `OWN_SIDE_MARGIN_IN`; `LAUNCH_SPOT_*`; `LOADING_APPROACH_*`, `LOADING_PARK_*`; `RESET_CORNER_*`; `CELL_A_*`, `CELL_B_*` (from the field picture; `*_FACING_DEG` = which way the tag strip runs, for the HIVE camera), `START_CELL_A_UP`; `HIVE_KEEP_OUT_*` (all RED, inches/degrees; guesses) |
| `AutoConfig` | `enum Routine`; `ROUTINE` (`NEAR_WALL_START_LAUNCH_LOADING_ZONE_PARK`), `START_DELAY_S` (0), `HIVE_TIP_WAIT_S` (12, routine 5); `LAUNCH_FROM_PARK_AFTER_TIP` (false) and `HIVE_CHECK_MS` 2000 (routines 3, 4), `COLLECT_TIMEOUT_MS` 4000, `DRIVE_TIMEOUT_MS` 4000, `LAUNCH_TIMEOUT_MS` 6000, `PARK_TIMEOUT_MS` 4000, `PARK_BY_S` 26 |
| `IntakeConfig` | `COLLECT_POWER` (1.0), `REVERSE_POWER` (−0.6), `SIDE_COLLECT_POWER` (1.0), `SIDE_REVERSE_POWER` (−0.6) |
| `FeederConfig` | `FEED_POWER` (1.0), `UNJAM_POWER` (−0.5), `HOLD_BACK_ON` (true), `HOLD_BACK_POWER` (−0.15) |
| `LauncherConfig` | `TICKS_PER_REV` (28), `SPEED_P/I/D/F` (1.145 / 0 / 0 / 11.45), `IDLE_RPM` (5500), `SPEED_TOLERANCE_RPM` (100), `LAUNCH_RPM` (6000), `MIN_FEED_RPM` (5750), `SPIN_UP_TIMEOUT_MS` (2500), `FEED_TOTAL_MS` (2000), `TIP_PAUSE_MS` (1500), `AIM_OFFSET_DEG` (0) |
| `CameraConfig` | HIVE camera: `WEBCAM_*` size, exposure, gain, decimation, mount position, `WEBCAM_CALIBRATED`, `WEBCAM_NO_PICTURE_MS` (2000), `CELL_FRAME_MIRRORED`; the fix: `POSE_FIX_ON` (true), `FIX_MIN_TAGS` (2), `FIX_MAX_AGE_MS` (150), `FIX_MAX_RANGE_IN` (72), `FIX_MAX_SPEED_IN_PER_S` (2), `FIX_MAX_HEADING_DIFF_DEG` (10), `FIX_MAX_JUMP_IN` (12), `FIX_EVERY_MS` (500), `FIX_MIN_JUMP_IN` (0.5); the CELL AprilTag numbers and SDK names. Object camera: `OBJECT_SAMPLE_MS`, `OBJECT_IMAGE_WIDTH_PX`, `RED_NECTAR_ID`, `BLUE_NECTAR_ID`, `POLLEN_ID` |
| `ControlsConfig` | `TRIGGER_THRESHOLD`, `SET_POSE_HOLD_MS`, rumble lengths, match-time warnings, `PARTS_TEST_*`, `ROBOT_CHECK_MOTOR_*`, the button list as comments |
| `HealthConfig` | battery, loop-time and heading-jump limits; Robot Check limits `CHECK_*` |
| `TelemetryConfig` | switches `DRIVE`, `INTAKE`, `FEEDER`, `LAUNCHER`, `HIVE_CAMERA`, `OBJECT_CAMERA`, `LAUNCH`, `HISTORY`, `DETAILS`, `GAMEPAD_HELP`; the cheat sheet; `FIELD_DRAWING`, `FIELD_IMAGE` (on), `FIELD_IMAGE_PATH` |
| `FieldCheckConfig` | `FIELD_NAME`, `BASELINE_DATE`, every `BASELINE_*` (0 = not recorded), tolerances and test lengths per check; for 12: `CAMERA_SEEN_FRACTION` (0.8), `CAMERA_POSE_TOLERANCE_IN` (4), `OBJECT_COLOUR_WAIT_S` (3) |
| `TemplateConfig` | `RUN_POWER`, `RUN_TIME_MS`, `TIMEOUT_MS` (for `template/`) |

---

## 11. How to extend: checklists

**Add a mechanism** (example: a FLOWER arm)

1. Copy `template/TemplateMechanism.java` to `mechanisms/FlowerArm.java`; rename; `extends Mechanism`; fill in the hooks you need.
2. Add its devices to `HardwareNames` (with hub and port, and in `ALL_DEVICES`); check the motor and servo count.
3. Add `configurations/FlowerArmConfig.java`.
4. Decide which subsystem owns it (the job it helps). There: one field, `flowerArm = new FlowerArm(hardwareMap);` and `addMechanism(flowerArm);`. (Update, stop-all, telemetry and log now include it; `Robot` does not change.)
5. Add menu methods in that subsystem for its actions (cancel any state machine there that uses it).
6. Copy `template/TemplateMechanismTest.java` to `testing/FlowerArmTest.java`.
7. Add gamepad 2 buttons in `handleOperator()`, and update the three cheat sheets.
8. Add a `TelemetryConfig` switch if its lines are long.
9. Update `HLD.md` (robot table), `LLD.md` (section 5) and `README.md`.

**Add a state machine**

1. Copy `template/TemplateStateMachine.java` to `statemachines/<Task>StateMachine.java`; list its states; give every waiting state a timeout in a `*Config`.
2. Keep `extends StateMachine` and all five overrides. In the subsystem that owns its mechanisms: one field, build it with its mechanisms, and `addStateMachine(...)` after `addMechanism(...)`. (Update before the mechanisms, stop-all, telemetry and log now include it.) It never calls a mechanism's `update()`: the subsystem already does. If its mechanisms are in two subsystems, ask a mentor (section 3.3).
3. Add a menu method that starts it; it cancels every state machine in that subsystem that shares a mechanism with this one.
4. Add a test OpMode (start / cancel) and the buttons or auto steps that start it.
5. Update `HLD.md`, `LLD.md` (section 7, with the state table) and `README.md`.

**Add a subsystem** (a new job of the robot): copy `template/TemplateSubsystem.java` to `subsystems/`; `addMechanism` / `addStateMachine` in its constructor; its menu; in `Robot` a public field, build it, add it to `subsystems` (`ADD A SUBSYSTEM HERE`); update `HLD.md`, `LLD.md` (section 3.3) and `README.md`.

**Add an assist (S2):** a pose in `FieldConfig` → a path method in `FieldPaths` → a method in `DriveToSpot` that checks the pose and the HIVE → one line in `handleDriver()` → cheat sheets.

**Add an auto step:** a `Step` value → a `case` (first loop, done, timeout) → a timeout in `AutoConfig` → the step table in this document.

---

## 12. Telemetry, match log and ALERTs (game additions)

**Header line:** `RED | 1:42 left | 18 ms | 12.6 V | FIELD 3° | intake ON | launcher READY | up CELL A | tips 2 | ALERT ...`

**New DATA columns:** `intake_power`, `feeder_power`, `launcher_rpm`, `launcher_target_rpm`, `up_cell`, `tip_count`, `launch_state`, `<mechanism>_faulted`, `pose_known`, `match_s_left`.

**Header line 2:** `Game: intake ON | launcher READY | up CELL A | tips 2 | NECTAR +2` ("NECTAR open" with 1:00 left in TeleOp).

**New DATA columns (as built):** `intake_power`, `intake_side_power`, `feeder_power`, `launcher_rpm`, `launcher_target_rpm`, the `hive_cam_*` and `obj_cam_*` columns (section 5.4, 5.5), `pose_fix_count`, `pose_fix_last_jump_in`, `<mechanism>_faulted`, `launch_state` (0 IDLE, 1 SPINNING_UP, 2 FEEDING), `up_cell_a`, `tip_count`.

**EVENTS:** `PLAY`, `STOP`, `CHANGE:<part>: <from> -> <to> (<reason>)` (parts: Drive, Launch, Auto, ...), `WARN:<part>: <message>` (refused assists and launches among them), `ALERT:<text>`, `PINPOINT:<status>`, `ASSIST:<name>`, `ASSIST_CANCELLED:stick` / `:aim`, `MARK:driver`, `MARK:operator`, `HIVE_TIP:<n> (up CELL A)`, `INTAKE:power <p>` / `INTAKE:off`, `LAUNCH:<n> of <count>`, `TIMEOUT:<step>`, `PARK_BY:<step>`, `AUTO_PATH_OFFSIDE:<text>`, `FIELDCHECK_<nn>:<grade> <text>`, `SUMMARY_<nn>`, `ROBOTCHECK:<text>`, `PARTS:selected <name>`. Camera fix (section 3.5): `POSE_FIX:<text>`, `POSE_FIX_REFUSED:<reason>`, `CELL_MISMATCH:<text>`.

**New ALERTs:** `<mechanism> FAULTED: <reason>` (urgent; for the HIVE camera also "camera ERROR" and "no pictures"), `hiveCamera: this webcam has no manual exposure` (not urgent), `LAUNCHER TIMEOUT: <rpm> of <target> RPM` (urgent). An auto path off our side is a red INIT warning and an EVENT, not an ALERT.

---

## 13. Known implementation challenges

| Challenge | Options | Plan |
| --- | --- | --- |
| **Pinpoint access.** Pedro's `PinpointLocalizer` keeps its `GoBildaPinpointDriver` private (checked in revhub 3.0.1 and 3.0.2); the safeguard needs `getDeviceStatus()` | `hardwareMap.get(GoBildaPinpointDriver.class, HardwareNames.PINPOINT)` in `Drive`; reflection (forbidden); a team localizer class | **Done:** `hardwareMap.get` returns the same object Pedro made (one object per configured device), so there is no second device object. `getDeviceStatus()` only reads the value Pedro's `update()` already fetched: no extra I2C read. Drive never writes to it. Needs the localizer in `Constants` to be the Pinpoint (it is). `recalibrateIMU()` (a write) waits with the recalibrate button (section 14) |
| **Dashboard field background** | `TelemetryPacket(false)` + `drawImage("/images/field-biobuzz.png", 0, 0, 144, 144)`; flicker between packets | Already in `FieldDrawing`; the image is at `TeamCode/src/main/assets/images/field-biobuzz.png`; check flicker on the robot |
| **Constants depends on team code** | `pedro/Constants.java` imports `HardwareNames` | Keep; record in `UPSTREAM.md` |
| **HIVE camera: CELL frame to field frame** | The SDK 12 BIOBUZZ clusters have field position `(0, 0, 0)` and no rotation (the HIVE tips), so `robotPose` is the robot in the CELL's frame; (a) set each cluster's field pose in our own copy of the library, (b) keep the SDK's library and turn the CELL-frame pose into a field pose ourselves | **Done, (b):** `FieldPaths.fieldPoseFromUpCell(...)` uses the upward CELL's `FieldConfig` x/y and facing (`CELL_A_FACING_DEG`; RED, turned for BLUE like every pose). The CELL's height is not needed: the SDK's solve already gives x/y in the CELL's own plane. Check on a field which way the cluster's x axis points (along the tag strip, tags L1 → R2) before trusting it. The SDK frame is in inches with the field centre at 0; Pedro's has the corner at 0: one conversion, in one method |
| **HIVE camera: where it sits** | `AprilTagProcessor.Builder.setCameraPose(position, yawPitchRoll)` makes `robotPose` the robot's centre, not the camera's | Measured on the robot and kept in `CameraConfig` (x, y, z in inches, yaw, pitch, roll in degrees: a camera looking straight up has pitch 90°). Wrong numbers move every fix: Field Check 12 compares the fix with the launch spot |
| **HIVE camera: calibration** | Lens numbers in `CameraConfig` and `setLensIntrinsics`; or an entry in `TeamCode/src/main/res/xml/teamwebcamcalibrations.xml`, which the SDK matches to the camera by USB vendor/product ID and resolution | The XML entry: nothing camera-specific in code, and a Logitech C920 needs none (built in). The Arducam OV9281 is not in the SDK's built-in list. `CameraConfig.WEBCAM_CALIBRATED` stays false until the entry is added, and the pose fix is off while it is |
| **HIVE camera: exposure, resolution, CPU** | Auto exposure blurs moving tags; full resolution costs Control Hub CPU and loop time | Manual exposure and gain set once the stream is running (`ExposureControl`, `GainControl`; checked with `isExposureSupported` / mode support, else a warning and auto), resolution from `CameraConfig` (FAULTED, with a message, if the camera does not offer it), MJPEG, live view off, decimation from `CameraConfig`. Watch `loop_ms` before and after |
| **Latency** | A detection is tens of ms old (`frameAcquisitionNanoTime`); applying it while moving puts the robot where it was | **Done:** fix only below `FIX_MAX_SPEED_IN_PER_S` and with a picture younger than `FIX_MAX_AGE_MS` (GR14). Fusing while moving is a future improvement |
| **The VisionPortal must be closed** | A portal left open keeps the camera busy for the next OpMode | **Done:** a `close()` hook in `Mechanism` (separate from `stop()`, which the STOP ALL button also runs mid-match), `Subsystem.close()`, called from `Robot.endMatch()`; Test: Camera and Field Check 12 call `runClose()` in `stop()` |
| **HuskyLens in colour mode** | It reports learned colour IDs as boxes (2D: id, position, size), one algorithm at a time, a few ms per I2C read; colours are trained on each unit and are sensitive to lighting | `ObjectCamera` selects `COLOR_RECOGNITION` at INIT; learned IDs 1 red NECTAR, 2 blue NECTAR, 3 POLLEN in `CameraConfig`; read every `OBJECT_SAMPLE_MS`; Field Check 12 part 2 under the event lights. "Our" NECTAR comes from `MatchInfo`'s alliance |
| **Which CELL is up** | Operator button; camera; counting launched elements | Operator button first (Q2). The HIVE camera does not change it: seeing our other CELL logs `CELL_MISMATCH` and that detection is not used for a fix |
| **Detecting a disconnected device** | The SDK seldom throws; a motor on an unplugged hub keeps "working" | Watch `LynxModule` health and motor current; mark FAULTED; acceptance test: pull a cable |
| **Arrays in `@Config`** (a launcher speed table, later) | FTC Dashboard may not edit arrays live | **Done:** Dashboard 0.6.0 has an `ArrayProvider` for config arrays, so `double[]` fields are used. Check on the robot that edits apply |
| **Pedro 3 path headings** | Paths need a heading plan (tangent, constant, linear) | **Done:** every path ends with `.linear(from, to)` or `.constant(heading)`; `Paths.path(...)` to chain the square |
| **An idle follower brakes** | Pedro's `Follower.update()` in IDLE mode calls `drivetrain.stop()` every loop, so the motors brake | Field Checks that the crew pushes by hand (03, 04, 05, 10) and the brake test (07) call `Drive.updatePoseOnly()` (the localizer only) instead of `update()` |
| **Aim with Pedro** | `ManualDrive.headingLock(follower, controller, powers, targetRad)` replaces only the turn power and keeps forward/strafe | `Drive.driveWithSticksAimedAt` turns the stick powers field-centric first, then calls it with a `PIDController` whose gains are copied from `DriveConfig` each call |
| **Files over 250 lines** | `Robot` (~300), `Drive` (~300), `RobotCheck`, `BioBuzzTeleOp` (mostly comments) | Kept whole for now: splitting would add files rookies must follow. Move Field-Check-only Drive methods out first if Drive grows again |
| **Mechanisms need every device** | `Robot` builds every mechanism with `hardwareMap.get`, so BioBuzz TeleOp/Auto stop at INIT until all mechanism devices are in the robot configuration | Intended (problems found before the match). Until the mechanisms are built, drive with Test: Drive. **Cameras are the exception** (GR13): each has a switch, and uses `tryGet`, so a missing camera is FAULTED, not a stop |
| **Static state between OpModes** (`MatchInfo` with the HIVE, `PoseMemory`) | Static fields survive OpMode changes but not an app restart | Auto `init()` resets them; TeleOp only reads them; telemetry shows where each value came from |

---

## 14. Future improvements

| Improvement | Gains | Costs | When |
| --- | --- | --- | --- |
| **Bulk reads** (`LynxModule` caching, AUTO or MANUAL) | 1–2 ms per sensor read saved | MANUAL: a missed clear freezes sensor values; needs a stored hub list in a helper | When `loop_ms` or a SLOW LOOP ALERT shows loops near the slow-loop limit; record loop time before and after |
| Snap heading to 90° (gamepad 1 right stick button, robot flat on a wall) | Fast heading fix without facing away | About 15 lines in Drive and TeleOp (`follower.setHeading`), refuse if more than 20° off | If Y is not enough in matches |
| Gyro recalibrate (hold left stick button) and INIT drift checks | Fixes a slow heading creep | `pinpoint.recalibrateIMU()` while still; the status reads `CALIBRATING` for about 0.25 s (must not trip the Pinpoint safeguard); INIT "hands off" and drift screens | If logs show the heading creeping while still |
| Gamepad-disconnect, pose-jump and motor-stall detection | More ALERTs | Gamepad `timestamp` watch and a drive stop; pose-step check; per-mechanism current and velocity checks with config values | When a match log shows one of these happened |
| Gamepad LED colours (PS4/PS5) | Field / robot-centric and low battery at a glance | `GamepadInput.setLedColor` exists; only on Sony gamepads | If the drive team asks |
| Background log writer thread | Storage saves never touch the loop | A thread and a queue (R3 bans threads in team code; would need an exception for `helpers/`) | If `worst_loop_ms` shows spikes every `FLUSH_S` |
| **Hide the test OpModes with one switch** (for competition) | Only BioBuzz TeleOp and BioBuzz Auto on the Driver Station: nobody picks a test by mistake in a match | One mentor-zone file `TestOpModes.java` with `public static final boolean SHOW_TESTS` and `SHOW_FIELD_CHECKS`, and an `@OpModeRegistrar` method that calls `manager.register(...)` for each test only when its switch is on (checked: in SDK 12.0). The 12 tests and 13 Field Checks lose their `@TeleOp` line (or they show twice), so each name moves into that file, and every NEW test needs one more line there (add it to `HOW_TO_ADD_A_MECHANISM.md` and the template). Not a Dashboard switch: the list is built when the app starts, and Dashboard values reset on restart, so changing it means build and install. Two switches, because Field Checks are run at the event (practice field) | If the drive team picks the wrong OpMode, or before the first competition build |
| **Build check on pull requests** (GitHub Actions) | A pull request that does not compile shows a red X before anyone reviews it; with branch protection, `master` only accepts pull requests that pass | One workflow file in `.github/workflows/` running `./gradlew :TeamCode:assembleDebug` (about 5–10 min per run, free for the team's usage). Branch protection is a repository setting (an admin). The three workflows there today are Pedro's own and only run in Pedro's repository | When students start opening pull requests |
| **Version line at INIT** | Anyone can see which code is on the robot ("BioBuzz v0.2 · adcdc3c"): one robot, many laptops | The release tag and commit written into `BuildConfig` by Gradle (a few lines in `TeamCode/build.gradle`, a Quickstart file: record it in `UPSTREAM.md`), shown in the telemetry header | Before students deploy from their own laptops |
| Config snapshot in the log header | Know every tuned value of a run | One hand-written line per value (no reflection) | When tuning values change often between matches |
| **Storage sensing** (a Storage mechanism) | Knowing how many balls are held and their colours: stop the intake at 4 (G407), push opponent NECTAR out automatically (G408), launch exactly what is held, pick a speed table per ball type | Sensors in the hopper (a colour sensor at the mouth, or one per slot); a `Storage` mechanism and a `CollectStateMachine` (intake until 4, reject opponent NECTAR) | When the robot's hopper gets sensors |
| **Launch speed by distance** (a speed table) | Launch from anywhere, not only the launch spot | `LauncherConfig.DISTANCE_IN[]` / `RPM[]` measured from 4–5 distances; `Launcher.spinUpFor(distanceIn)` with straight-line in-between values; `FieldPaths.distanceToUpCellIn()`; a default distance when the pose is unknown (S1); `LaunchStateMachine` asks Drive where we are again. Built and then taken out in v2.11 (commit `054aa10` has it) | When the students tune `LAUNCH_RPM` easily and want more launch spots |
| Launch while moving | Faster cycles | Needs velocity-aware aiming and the speed table | After consistent stationary launching |
| FLOWER placer | Bottom NECTAR Bonus, FLOWER ownership | A new mechanism (checklist in section 11) | If the team builds one |
| **Aim from the camera's bearing** | Aims at the CELL even when the pose is unknown or slightly off | `getCellBearingDeg()` into `driveWithSticksAimedAt` when the upward cluster is in view, the pose-based aim otherwise; one more mode to explain to the drive team | If the pose fix (GR14) does not make launches accurate enough |
| **Pose fix while moving** | Corrections during the whole match, not only when still | Latency compensation from `frameAcquisitionNanoTime` and Pedro's velocity, or a filter blending camera and odometry; more numbers to tune | If logs show the robot rarely still where it sees the CELL |
| **Fix from more CELLS** (our tipped CELL, the opponent's) | More chances to see a tag | Their field positions after a TIP must be known and measured | If the upward CELL is often out of view |
| **Use the object camera** | An intake hint, a rumble when opponent NECTAR is ahead (G408), counting POLLEN in Auto | Each use is a new decision (GR5 changes for G408) | When its answers are proven under event lights |
| Limelight 3A | Real 3D AprilTag pose with its own processor (no Control Hub CPU) | Cost, mounting | If the webcam's pose or loop time is not good enough |
