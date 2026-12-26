# BioBuzz Robot Software – Requirements

> **For mentors.** Students: you do not need this file to get started. Begin with the
> student guide, `biobuzz/README.md` ("Start here").

Dec 7, 2026 · @Girish

**Version 2.19**

## Contents

1. Purpose and how to use this document
2. Confirmed requirements
3. Coding style rules (R3)
4. Base project and repository (R11, R12)
5. Code layout (R10)
6. Architecture
7. Game requirements (BIOBUZZ)
8. Driving (R1, R2)
9. Operator controls (R2)
10. Autonomous
11. Telemetry and dashboard (R6)
12. Troubleshooting (R7, R8, R9)
    1. A. Confirming tuning on a new field (R7)
    2. B. Before every match: Robot Check
    3. C. Match-time issues: detect and recover (R8)
    4. D. Battery voltage as a signal
    5. E. Match logs for post-match analysis (R9)
    6. F. After the match: analysis and debrief
    7. G. TODO: Match Simulator
13. Testing and tuning
14. Documentation deliverables (R4, R5)
15. Open items and acceptance
16. Revision history

## Purpose and how to use this document

An AI assistant uses this document to produce the BioBuzz robot's software: the code, the design documents and the student guides. It turns the patterns proven in the DecodeBot `pedro` package into rules, so the new code reads like the old code.

**Audience.** The AI writes the code. Mentors check the result against the acceptance checklist at the end. **The code is owned and maintained during the season by a rookie team of 7th graders with no Java background.** Every rule in this document serves them: when two designs work, choose the one with fewer files, fewer Java keywords and plainer words. Less is better.

**How the AI should use this document.**

1. Read every section before writing code. **MUST**, **SHOULD** and **MAY** have their usual requirement meanings.
2. This document, `docs/HLD.md` and `docs/LLD.md` define the design. The DecodeBot `TeamCode/.../teamcode/pedro` package is the style reference only where they are silent.
3. The game is BIOBUZZ (Competition Manual TU05, from the FIRST website; not committed to the repository). What the manual does not settle (mechanism hardware, exact poses, team decisions) is left out rather than guessed: put a `// TODO(BioBuzz):` marker and a matching entry in Open items. `docs/DESIGN-REVIEW.md` lists the open questions.
4. Work in this order: the skeleton (helpers, configurations, Robot, Drive, teleop S1), then one mechanism end to end, then autonomous (S3), then the assists (S2), then the documents. Driving grows in three stages: S1 manual, S3 autonomous, S2 assisted (see Driving).

**What to deliver.**

| Deliverable | Form | Section |
| --- | --- | --- |
| Robot code | Java under `teamcode/biobuzz/` | Code layout, Architecture |
| Test and tuning OpModes | Java under `biobuzz/testing/` and `biobuzz/fieldchecks/`. Pedro tuners stay in the Quickstart's `pedro/procedures/`. | Testing and tuning |
| Match logging and troubleshooting tools | Java plus `docs/TROUBLESHOOTING.md` | Troubleshooting |
| High-level design (HLD) | `docs/HLD.md` | Documentation deliverables |
| Low-level design (LLD) | `docs/LLD.md` | Documentation deliverables |
| Design review (conflicts, gaps, questions) | `docs/DESIGN-REVIEW.md` | Documentation deliverables |
| Student how-to guides | `README.md` and `docs/*.md` | Documentation deliverables |

## Confirmed requirements

The team has confirmed these twelve requirements. Each one has its own detailed section below. They override anything else in this document that conflicts with them.

| ID | Requirement | Details in |
| --- | --- | --- |
| R1 | Driving MUST be field-centric. Robot-centric is used only as a fallback when the heading can't be trusted, or when the driver switches deliberately. | Driving |
| R2 | Gamepad 1 MUST drive the robot. Gamepad 2 MUST run the mechanisms. Neither gamepad does the other's job. | Driving, Operator controls |
| R3 | Code MUST use clean, simple abstractions that students can follow. No complex Java syntax or constructs. | Coding style rules |
| R4 | A high-level design (HLD) and a low-level design (LLD) MUST be delivered. | Documentation deliverables |
| R5 | How-to guides MUST let a student start working with the code and make changes. | Documentation deliverables |
| R6 | Telemetry MUST show on both the Driver Station and FTC Dashboard. | Telemetry and dashboard |
| R7 | There MUST be a quick way to confirm that tuning still works on a new field. | Troubleshooting |
| R8 | The software MUST detect and report match-time problems: loop lag, low battery, disconnects, stuck mechanisms. | Troubleshooting |
| R9 | Every match MUST write a log file for analysis after the match. | Troubleshooting |
| R10 | The team code layout MUST follow the Code layout section of this document, in `teamcode/biobuzz/`. It started from the DecodeBot `pedro` package, which stays the style reference where this document is silent. | Code layout |
| R11 | The project MUST be based on the Pedro Pathing Quickstart for Pedro 3.x. | Base project and repository |
| R12 | All code MUST live in a new `biobuzz` repository that stays up to date with the public Quickstart repository. Quickstart files and folders MUST NOT be moved. The team's `biobuzz` package sits next to the Quickstart's `pedro` package. | Base project and repository |

## Coding style rules (R3)

A 7th grader who has never used Java MUST be able to read any file in the student zone (see Code layout) and say what the robot does. When readability and cleverness conflict, readability wins. Some repetition is acceptable. Names are plain English words a 7th grader would use; no abbreviations except the units (`_MS`, `_IN`, `_DEG`, `_RPM`).

**Allowed Java**

| Use | Example |
| --- | --- |
| Classes with fields, a constructor and plain methods | `public class Gate { ... }` |
| `enum` for fixed lists: states, auto steps, routines, alliances (`enum AllianceColor { RED, BLUE }`) | `enum State { IDLE, INTAKING, FEEDING }` |
| `extends Mechanism`: every mechanism extends this team base class, and overrides its hook methods with `@Override` | `public class Intake extends Mechanism { ... }` |
| `extends Subsystem`: every subsystem extends this team base class; its constructor calls `addMechanism(...)` and `addStateMachine(...)` | `public class IntakeSubsystem extends Subsystem { ... }` |
| `extends StateMachine`: every state machine extends this team base class, and overrides all five of its methods with `@Override` | `public class LaunchStateMachine extends StateMachine { ... }` |
| `extends AutoRoutine`: every Autonomous routine extends this team base class | `public class LoadingZoneParkRoutine extends AutoRoutine { ... }` |
| `switch` on the state enum, with one `case` per state | `switch (state) { case IDLE: ... break; }` |
| `if` / `else`, ALWAYS with `{` and `}` and the body on its own lines, even when the body is one line | `if (isFaulted()) {` / `    return;` / `}` |
| Fixed-size arrays | `Mechanism[] mechanisms = { intake, feeder, launcher };` |
| A "for each" loop over an array, so no index numbers appear | `for (Mechanism mechanism : mechanisms) { mechanism.runUpdate(); }` |
| `for` over a counted range, only where a count is the point (inside `helpers/`, or sampling 20 points of a path) | `for (int i = 0; i <= 20; i++)` |
| `public static` fields in config classes, so FTC Dashboard can edit them live | `public static double ROW1_POWER = 0.8;` |
| `final` fields for devices, mechanisms and helpers | `private final StateTimer timer = new StateTimer();` |
| Short methods, but never on one line: `{` ends the first line, the body goes on its own lines, `}` on the last (an empty hook has a comment inside) | `public boolean isBusy() {` / `    return state != State.IDLE;` / `}` |

**Forbidden Java** (the AI MUST NOT use these in student-facing code)

- Lambdas, method references and the streams API: `x -> ...`, `::`, `.stream()`.
- Generics written by the team, such as `class Machine<T>`. Using an SDK `List<String>` is acceptable only inside `helpers/` and inside `subsystems/Subsystem.java` (mentor zone).
- Any team base class other than `mechanisms/Mechanism.java`, `subsystems/Subsystem.java`, `statemachines/StateMachine.java` and `auto/routines/AutoRoutine.java`, inheritance deeper than one level, and abstract classes. All four are plain classes; nothing extends a mechanism, a subsystem, a state machine or a routine. The other superclasses used are the SDK's `OpMode` and `LinearOpMode`.
- Interfaces, anonymous classes, inner classes and static nested classes. State machines extend `StateMachine` and follow the shared section layout.
- `Optional`, `var`, ternary chains, bit operations, reflection and annotations other than the FTC ones (`@TeleOp`, `@Autonomous`, `@Config`, `@Override`, `@Disabled`).
- Threads, `sleep()` and busy-wait loops anywhere in team code. Waiting is done with `StateTimer`.
- Exceptions used for control flow. `try`/`catch` is allowed only inside `helpers/` (for example around file writes) and in `Mechanism.runUpdate()` / `runStop()`, which turn an error in a mechanism into a FAULTED mechanism instead of a crash.
- Command-based frameworks such as FTCLib commands or NextFTC. Pedro's own calls are allowed only in the Quickstart's `pedro/` folder, in `drive/Drive.java` (the follower) and in `drive/FieldPaths.java` (paths and poses), which MUST explain them in comments.

**Naming and comments**

- Use plain English names: `gate.open()`, `timer.isTimeUp(600)`, `shooter.isAtSpeed()`.
- Constants are `UPPER_SNAKE_CASE`, always with the unit in the name (`_MS`, `_IN`, `_DEG`, `_RPM`) or in a comment.
- Every file starts with a block comment. It says what the file is, its role (mechanism, state machine, Drive, Robot, game, config, OpMode or helper), the design pattern it uses by name (see Architecture), a small ASCII diagram for state machines, and how to trace a bug through the file.
- Comments explain WHY in student language. Mark each state's code with `// DO`, `// CHECK` and `// GO`.
- A file SHOULD stay under 250 lines. When it grows past that, split the work into another mechanism or state machine; do not add cleverness.

## Base project and repository (R11, R12)

The BioBuzz code MUST start from the [Pedro Pathing Quickstart](https://github.com/Pedro-Pathing/Quickstart) for Pedro 3.x, in a new git repository named `biobuzz`. The Quickstart's files stay exactly where it puts them, so its updates merge cleanly. All team code goes in one new package, `teamcode/biobuzz/`, next to the Quickstart's `teamcode/pedro/`.

**Repository setup**

1. Create `biobuzz` by cloning the Quickstart's `master` branch with its full git history, then pushing it to the team's new repository. Do not use GitHub's "Use this template": it drops the history that later merges need.
2. Set up the remotes:
   - `origin` points to the team's `biobuzz` repository.
   - `quickstart` points to `https://github.com/Pedro-Pathing/Quickstart.git`, and brings in Pedro updates.
   - `ftc` (`https://github.com/FIRST-Tech-Challenge/FtcRobotController.git`) is optional. Normally the FTC SDK arrives through the Quickstart. Add `ftc` only when an SDK release is needed before the Quickstart picks it up.
3. The first commit after the clone adds `teamcode/biobuzz/`, `tools/` and `UPSTREAM.md`, and touches no Quickstart file except the Gradle dependency block (described below). `pedro/Constants.java` and `pedro/Tuning.java` stay as the Quickstart's stubs until drive tuning (see the rules below).

**Where everything lives**

```
biobuzz/                                  repo root = Quickstart root
  FtcRobotController/                     FTC SDK (Quickstart-owned, never edited)
  TeamCode/src/main/java/org/firstinspires/ftc/teamcode/
    pedro/                                Quickstart-owned: DO NOT move, rename or add files
      Constants.java                      Quickstart stub; filled in ONCE at tuning, then VALUES only
      Tuning.java                         Quickstart stub; registers our tuners ONCE at tuning
      procedures/                         unchanged Pedro tuners and Tests
    biobuzz/                              ALL team code (see Code layout)
  TeamCode/src/main/assets/images/        team: BioBuzz field image (the Dashboard serves /images/)
  build.dependencies.gradle               Quickstart-owned; team additions in ONE marked block
  tools/plot_match.py                     team, laptop only
  tools/calibrate_camera.py               team, laptop only
  UPSTREAM.md                             team: every change to a Quickstart file + merge log
```

**Rules for Quickstart-owned files**

- No file or folder that comes from the Quickstart may be moved, renamed or deleted. This includes `teamcode/pedro/`, `pedro/procedures/`, the Gradle files and `FtcRobotController/`.
- Team code MUST NOT go inside `teamcode/pedro/`. DecodeBot put its code there; BioBuzz does not.
- `pedro/Constants.java` and `pedro/Tuning.java` ship from the Quickstart as empty stubs (`Constants.create()` returns `null`; `Tuning` registers no tuners). They stay that way until drive tuning.
- **At tuning, once:** `Constants.java` gets its full structure, following DecodeBot: the follower factory `create(hardwareMap)` plus the drivetrain, localizer and Foresight configs. `Tuning.java` is replaced by the staged `Tuning.java` from the team's Pedro tuning kit (https://github.com/smrc-pune/pedropathing/tree/main/pedro-tuning-kit). This one-time structural change is recorded in `UPSTREAM.md`. After it, only values change in `Constants.java` (motor directions, pod offsets, tuned constants), so a merge conflicts only on values.
- `Constants.java` reads device names from `biobuzz/configurations/HardwareNames.java` (an import), so each name is written in one place. This is the only place a Quickstart file depends on team code, and it is recorded in `UPSTREAM.md`.
- Lambdas (`c -> ...`) in `Constants.java` and `Tuning.java` are Pedro's configuration style and are allowed there. The Coding style rules apply to `biobuzz/` only.
- Team code reaches Pedro only through the follower factory in `pedro/Constants.java` (`Constants.create(hardwareMap)`). `biobuzz/drive/Drive.java` is the only team class that calls it. Pedro's `PinpointLocalizer` keeps its Pinpoint driver private, so the Pinpoint status, update rate and recalibration that Troubleshooting needs are not reachable through the follower. How `Drive` gets them is decided during implementation and written up in the LLD (Known implementation challenges).
- Team Gradle additions go in one block at the end of `build.dependencies.gradle`, marked `// ---- BioBuzz additions ----`. Today that block holds FTC Dashboard in its Sloth build (`com.acmerobotics.slothboard:dashboard`, from `https://repo.dairy.foundation/releases/`), because Pedro `tuning` brings in Sloth. Pedro library versions (`com.pedropathing:revhub`, `com.pedropathing:tuning`) come from the Quickstart: on a merge, take its versions instead of editing them.
- Local toolchain workarounds, such as DecodeBot's Android Gradle Plugin downgrade in `build.gradle`, MUST NOT be committed unless the whole team needs them. Committed workarounds are recorded in `UPSTREAM.md`.
- `UPSTREAM.md` lists every change to a Quickstart-owned file: the file, what changed, and why.

**Keeping Pedro up to date**

1. Check for Quickstart updates once a month in the off-season and before each competition. Never merge an update in the 7 days before an event.
2. On a branch named `update-quickstart-<yyyy-mm-dd>`, run `git fetch quickstart`, then `git merge quickstart/master`.
3. If `pedro/Constants.java` or `pedro/Tuning.java` conflicts, keep our values and tuner list, and take the Quickstart's new structure.
4. Build. Run the Quickstart's `Tests` OpModes, then Field Checks 01 to 09 at home, and compare them with the baseline.
5. Merge to `master` (through `biobuzz-dev`, see Branches and releases) only if everything passes. Record the Quickstart commit and the test results in `UPSTREAM.md`.
6. `docs/UPDATING_PEDRO.md` MUST walk a student through these steps, including how to resolve a `Constants.java` conflict.

**Branches and releases** (agreed 2026-10-24)

- `master` is the **students' version**. It MUST always build, and it is what runs on the robot at practice. Nobody commits to it directly.
- Students work on **one branch per task** and open a **pull request** to `master`; a mentor reviews it.
- `biobuzz-dev` is where mentors (and the AI) build bigger changes. It reaches `master` in tested batches, only with a mentor's OK, as a **fast-forward or merge followed by a tag**: `v0.1`, `v0.1.1`, ... (the next feature batch is `v0.2`). Each tag has a short release note as its message.
- `master` is merged back into `biobuzz-dev` often, so tuned values students change on `master` are not lost.
- **Students own the values, mentors own the structure:** `biobuzz-dev` does not change tuned numbers in `configurations/`, `FieldConfig` or `pedro/Constants.java` unless a value is added or removed. Code-wide changes (renames, reformatting) are announced and merged just before a release, after students have merged their open branches.
- Practice uses `master`. Anyone who deploys another branch deploys `master` again before handing the robot back.
- **At each release:** update the **Status** line in `.github/README.md` (the repository's front page on GitHub, which GitHub shows in place of the SDK's `README.md`) and the Releases table in the student guide, section 9.

**What goes into the APK**

- Only code from `src/main/java` (`.java`, `.kt`) and the files under `src/main/assets` and `src/main/res` are packaged. The `.md` guides next to the code are NOT in the APK, so they cost nothing on the robot.
- `src/main/assets` holds only `images/field-biobuzz.png` (the Dashboard field). Guides, PDFs and pictures for people MUST NOT go under `assets`, `res` or `resources`.
- The release build does not shrink code (`minifyEnabled` stays off): the SDK finds OpModes, and the Dashboard finds `@Config` classes, by reflection, and shrinking would remove them. Most of the APK size (about 51–56 MB) is the SDK itself (OpenCV for two CPU types, OnBot Java); it is not worth reducing.

## Code layout (R10)

The team package MUST be `org.firstinspires.ftc.teamcode.biobuzz`, in `teamcode/biobuzz/` next to the Quickstart's `teamcode/pedro/`. The Pedro files (`Constants.java`, `Tuning.java`, `procedures/`) stay in the Quickstart's `pedro/` (see Base project and repository). Each folder holds one kind of file, so a student always knows where to look.

```
teamcode/pedro/           Quickstart-owned: Constants.java, Tuning.java, procedures/ (not moved)
teamcode/biobuzz/
  README.md               start here: reading order, vocabulary, first changes
  Robot.java              builds Drive, DriveToSpot and the subsystems; update() once per loop
  configurations/         tunable numbers ONLY (@Config, public static), plus HardwareNames
    HardwareNames.java    every device name + hub and port + motor direction; ALL_DEVICES; motor/servo count
    DriveConfig.java      stick deadzone, driver headings, assist values
    ControlsConfig.java   trigger threshold, rumble lengths, which button does what (as comments)
    FieldConfig.java      every field pose (inches, degrees, RED side), HIVE keep-out, start positions
    AutoConfig.java       step timeouts, park-by time, routine and delay
    TelemetryConfig.java  on/off switches
    LogConfig.java        match-log switches and rate
    HealthConfig.java     alert, heading-safeguard and battery thresholds
    FieldCheckConfig.java Field Check home baseline + tolerances
    TemplateConfig.java   the numbers for template/ (copied with it)
    <Mechanism>Config.java  one per mechanism: IntakeConfig, FeederConfig, LauncherConfig, CameraConfig
  drive/                  Drive.java: driving over Pedro (sticks, paths, pose); FieldPaths.java: every path;
                          DriveToSpot.java: the S2 buttons
  subsystems/             Subsystem.java (base class) + one class per job of the robot (intake, shooter,
                          vision): owns its mechanisms and state machines; its methods are the menu
  mechanisms/             Mechanism.java (base class) + one class per mechanism: operations, no states
  statemachines/          StateMachine.java (base class) + <Task>StateMachine.java: tasks that take time
                          and may use several mechanisms of one subsystem
  teleop/                 BioBuzzTeleOp.java: both match gamepad maps (driver + operator), stages S1 and S2
  auto/                   BioBuzzAuto.java: delay, routine, PARK (stage S3); routines/: AutoRoutine.java (base class) + one class per routine
  testing/                Test: Drive, one test per mechanism and per state machine, Parts, RobotCheck,
                          LogViewer (+ MatchSimulator, TODO)
  fieldchecks/            FieldCheck01_Hardware ... FieldCheck13_Summary: one OpMode per new-field test
  helpers/                StateTimer, StateLog, DashboardTelemetry, GamepadInput, MatchClock,
                          MatchLogger, MatchInfo, BatteryMonitor, HealthMonitor, Alerts,
                          FieldCheckHelper, PoseMemory, FieldDrawing, LogSummary
  template/               TemplateSubsystem, TemplateMechanism, TemplateStateMachine, TemplateMechanismTest to copy
  docs/                   HLD.md, LLD.md, DESIGN-REVIEW.md, guides (see Documentation deliverables)
TeamCode/src/main/assets/images/field-biobuzz.png    BioBuzz field image for the Dashboard field view
tools/plot_match.py       laptop only, mentor-side (repo root, not built into the app)
tools/calibrate_camera.py laptop only: the webcam's lens numbers from pictures
```

**Who owns which files.** Students change the student zone during the season. The mentor zone is written once, works quietly, and is changed by mentors only. Every file's header comment MUST start with its zone: `STUDENTS: you will change this file` or `MENTORS: you do not need to change this file`.

| Student zone (change these) | Mentor zone (read, don't change) |
| --- | --- |
| `configurations/` (every tunable number and name), except `HealthConfig` and `LogConfig` | `mechanisms/Mechanism.java`, `subsystems/Subsystem.java`, `statemachines/StateMachine.java`, `auto/routines/AutoRoutine.java` (the base classes); `configurations/HealthConfig.java` and `LogConfig.java` (set from our match logs) |
| `subsystems/`, `mechanisms/` (one file per subsystem / mechanism) | `drive/Drive.java` (talks to Pedro) |
| `statemachines/` | `helpers/` |
| `teleop/`, `auto/` | `fieldchecks/`, `testing/RobotCheck.java`, `testing/LogViewer.java` |
| `drive/FieldPaths.java` (paths), `drive/DriveToSpot.java` | `pedro/` (Quickstart; tuned values only, at drive tuning) |
| `Robot.java` (the marked "ADD A SUBSYSTEM HERE" spot) | |
| `testing/` mechanism and state machine tests, `template/` | |

**Layout rules**

- Device names MUST appear only in `HardwareNames.java`. Each mechanism gets its own devices in its constructor with `hardwareMap.get(...)` and those names; `pedro/Constants.java` imports them for the drivetrain and the Pinpoint.
- Tunable numbers MUST appear only in `configurations/`. There are no magic numbers in mechanisms, state machines, Drive, `FieldPaths` or OpModes.
- The DecodeBot `GamepadConfig` wrapper moves to `helpers/GamepadInput.java`, because it is a tool, not a set of numbers. It keeps the edge-detected `isAPressed()` style, adds `isAHeld()` and `wasAReleased()` reads, applies the stick deadzone and answers `areSticksMoved()`. Back/Share is read from `gamepad.back` (in the SDK, `options` is the same button as Start).
- `helpers/FieldDrawing.java` draws on the Dashboard field view (see Telemetry and dashboard). `helpers/LogSummary.java` reads log files for `LogViewer`, so file reading and its `try`/`catch` stay in `helpers/`. `helpers/MatchClock.java` keeps match time (see Game requirements); Robot owns one (`robot.clock`).
- A test OpMode builds just the mechanism it tests, with `new Intake(hardwareMap)`; there are no `Robot.buildX` methods.
- `template/` MUST compile. It MUST be annotated `@Disabled` where it is an OpMode.

## Architecture

The design is explained in `docs/HLD.md` (why) and `docs/LLD.md` (each class). This section gives the rules the code MUST follow.

```
  BioBuzzTeleOp (S1, S2)                  BioBuzzAuto (S3)
  pad 1 = driving, pad 2 = mechanisms     enum Step + switch
          |  robot.intake / shooter / vision     |
          |  robot.drive, robot.assists          |
          v                                      v
  +--------------------------------------------------------------+
  | Robot   builds everything                                     |
  |         update(): 1. every subsystem 2. Drive                 |
  |                   3. always-on rules (health) 4. match log    |
  +------+----------------------------------------+---------------+
         | updates each subsystem                 |
         v                                        v
  subsystems/ (each extends Subsystem)     drive/  Drive + DriveToSpot + FieldPaths
   intake, shooter, vision: the menus             |
         | each loop: its state machines,         v
         | then its mechanisms            ..........................................
         v                                : Pedro Pathing library  (off the shelf:  :
  statemachines/ --commands--> mechanisms/: follower, paths; set up in the         :
   LaunchStateMachine     Intake, Feeder, : Quickstart's pedro/Constants.java)     :
                          Launcher, cams  :........................................:
         v                                        |
  ..................................................................
  : FTC SDK (off the shelf): hardwareMap, motors, servos, sensors,  :
  : HuskyLens driver, VisionPortal  ->  Control Hub + Expansion Hub :
  :.................................................................:

  ...... dotted boxes = libraries we use as they come; we never edit them
```

**Why a subsystem updates its mechanisms itself.** A layer may call any layer below it, never one above. Each mechanism belongs to exactly one subsystem, which updates it once per loop, not the state machines, because (1) a mechanism needs its `update()` even when no state machine is using it (the cameras read every loop, the launcher holds its speed), and (2) a mechanism used by two state machines must still be updated exactly once. State machines only give mechanisms commands (`feeder.feedOne()`); they never call a mechanism's `update()`.

| Layer | Does | MUST NOT |
| --- | --- | --- |
| OpMode (`teleop/`, `auto/`, `testing/`, `fieldchecks/`) | Reads gamepads (only OpModes do). Calls subsystem menu methods for mechanisms (`robot.shooter.launch()`), and `robot.drive` / `robot.driveToSpot` for driving. Calls `robot.update()` and telemetry once per loop. Auto keeps its own step list. Does all gamepad rumbles and LEDs | Touch a motor or servo. Hold mechanism logic |
| `Robot` | Builds Drive, DriveToSpot and the subsystems. Runs `update()` in the fixed order above. Holds the always-on rules. Keeps the newest urgent ALERT for the OpMode to rumble | Read gamepads. Set a motor power itself. Reach inside a subsystem |
| Subsystem (`subsystems/`) | One job of the robot. Owns its mechanisms and the state machines that use them; updates, stops, shows and logs them. Its public methods are the menu. Cancels its state machine before a manual command that shares a mechanism (Mediator) | Keep states of its own. Use another subsystem's mechanism |
| State machine (`statemachines/`) | One task that takes time and may use several mechanisms of its subsystem, for example "launch": spin up, then run the feeder while the flywheel is at speed. It commands mechanisms | Call another state machine, a subsystem, Robot or a mechanism's `update()`. Read gamepads |
| `Drive` (`drive/`) | Driving operations over Pedro: sticks (field-centric), paths, pose. It is not a Mechanism: stop-all never stops it | Decide when to follow a path (the OpMode decides) |
| Mechanism (`mechanisms/`) | Wraps one group of devices with verbs (`intake.collect()`, `feeder.feed()`) and questions (`launcher.isUpToSpeed()`) | Keep states or timers. Know about other mechanisms. Move an actuator in its constructor |
| Off-the-shelf libraries: Pedro Pathing, FTC SDK, FTC Dashboard | Pedro follows paths and holds poses; the SDK talks to the hubs, cameras and gamepads; the Dashboard shows telemetry and the field | Be edited by the team. Pedro is set up only through tuned values in `pedro/Constants.java`, and only `Drive` and `FieldPaths` call it |

**Where code goes:** a button → TeleOp; one device group → its mechanism; something an OpMode asks for → a menu method in the subsystem that owns the mechanism; several steps over time or several mechanisms → a state machine started by a subsystem menu method; something that must always happen → `Robot.update()`; a place or path → `FieldConfig` and `FieldPaths`; a tunable number → a `*Config`.

**Mechanism rules**

- Every mechanism extends `mechanisms/Mechanism.java` and overrides only its hooks: `update()` (every loop; never waits), `stop()` (safe state), `addDetails(t)` (telemetry), `addLogValues()` (up to 8 log values) and `isTelemetryOn()` (its `TelemetryConfig` switch). Its subsystem and tests call the fixed methods `runUpdate()`, `runStop()`, `addTelemetry(t)` and `addLogData()`.
- An error inside a mechanism marks it FAULTED with a reason (shown on telemetry, logged, ALERT). A faulted mechanism ignores its verbs; the rest of the robot keeps running.
- A mechanism belongs to exactly ONE subsystem. The subsystem builds it, keeps it in a field and calls `addMechanism(...)`; `Subsystem` keeps the list and goes through it with a "for each" loop, so no index numbers appear anywhere. Inside the subsystem each mechanism is used by its own field name (`intake.collect()`). Adding a mechanism is two lines in its subsystem: build it, `addMechanism(...)`. Robot does not change.

**Subsystem rules**

- Every subsystem extends `subsystems/Subsystem.java`. Its constructor builds its mechanisms, then its state machines (each given the mechanisms it uses), and calls `addMechanism(...)` / `addStateMachine(...)` for each. `Subsystem` updates (state machines, then mechanisms), stops (cancel, then `runStop()`), shows and logs them.
- A subsystem has no states and no timers of its own. Its public methods are the menu OpModes call. When a menu command and a state machine share a mechanism, the command cancels (or waits for) the state machine first.
- A state machine uses only the mechanisms of its own subsystem. A task that needs two subsystems' mechanisms means those jobs belong in one subsystem (a mentor decision).
- Robot keeps the subsystems in one list written by name, `Subsystem[] subsystems = { intake, shooter, vision };`, walked with "for each". Adding a subsystem is three edits in Robot: a field, building it, and its name in the list.

**State machine rules**

- Every state machine MUST use this section order: 1. **States** (the `enum`, one comment per value); 2. **Commands** (`start(...)`, `cancel()`: they only call `goTo(state, "reason")`; a command that cannot run calls `log.warn("...")` and returns); 3. **`update()`** (a `switch` with one `case` per state, marked DO, CHECK and GO); 4. **Bookkeeping** (`goTo()`, `isBusy()`, `getState()`, `addTelemetry()`, `addLogData()`).
- Every state that waits MUST have a timeout that goes to a safe state, with the reason logged (for example `"spin-up timeout"`). `goTo()` with the current state does nothing, so repeated commands are safe.
- A state machine gets the mechanisms it uses in its constructor. It never finds them itself, never calls another state machine and never calls Robot.
- Every state machine extends `statemachines/StateMachine.java` and overrides all five of its methods (`update()`, `cancel()`, `isBusy()`, `addTelemetry(t)`, `addLogData()`), so its subsystem can run it; its `addTelemetry(t)` checks its own `TelemetryConfig` switch.

**Robot rules**

- OpModes reach mechanisms only through subsystem menu methods (`robot.intake.collect()`), so the subsystem can cancel the state machine that owns a mechanism first. OpModes call `robot.drive` and `robot.driveToSpot` directly, because no state machine drives the robot. Game facts are static helpers (`MatchInfo.markHiveTipped()`).
- `Robot.stopMechanisms()` calls `stop()` on every subsystem: each cancels its state machines, then puts its mechanisms in their safe state. OpModes call it in `stop()`, and D-pad down on gamepad 2 calls it.
- No button, subsystem method or assist may command both driving and mechanisms (R2).

**Design patterns.** The code uses these standard patterns, in their simplest form, and each file's header names the one it uses (details in `docs/HLD.md`): Layered architecture; Game Loop and Update Method; Composition (Robot has subsystems; a subsystem has mechanisms and state machines); Facade (each subsystem, `Drive`); Adapter (mechanisms, the two cameras, `GamepadInput`); Template Method (`Mechanism`, `Subsystem`, `StateMachine`); State pattern in its enum-and-switch form (state machines, Auto); Mediator (a subsystem's menu methods, inside that subsystem); Dependency injection through constructors, with Robot as the composition root; Factory method (`FieldPaths`). Command-pattern frameworks are not used (see Coding style rules).

## Game requirements (BIOBUZZ)

These come from the BIOBUZZ Competition Manual TU05. Rule numbers (G…, R…) are the manual's. TODO(BioBuzz) items need the built robot or a team decision (see `docs/DESIGN-REVIEW.md`).

**Match and scoring.** AUTO 30 s, then an 8 s transition, then TELEOP 2:00. Points: LEAVE 3 (auto), PARK in the LOADING ZONE 5 (auto and end of match), HIVE TIP 20, element left in an upward CELL 2, GARDEN 1, FLOWER points in the last 60 s. RP: SWARM (LEAVE + PARK ≥ 16 per alliance), POLLINATOR (4 and 7 TIPS). FLOWER scoring is not planned: the robot has no FLOWER placer (agreed in review, Q3).

| # | Requirement | From |
| --- | --- | --- |
| GR1 | `helpers/MatchClock.java` MUST keep match time: auto seconds since PLAY, TeleOp seconds left. The telemetry header shows the time left | 10.4 |
| GR2 | Auto MUST always end with PARK: a park-by guard jumps to the PARK step at `AutoConfig.PARK_BY_S` (starting value 26 s), whatever step is running | 10.5, SWARM RP |
| GR3 | Mechanism constructors MUST NOT move an actuator. TeleOp `init()` and `init_loop()` MUST NOT command an actuator: the first command is in `start()`. Auto `init()` MAY grip the preloads (`robot.shooter.holdPreloads()`), and nothing else | G304.H, G403 |
| GR4 | The robot MUST NOT control more than 4 balls. This is done by the hardware: the hopper physically holds at most 4 (goBILDA's StarterBot ramp). Counting held balls in software needs sensors the robot does not have; it is a future improvement (`docs/LLD.md`) | G407 |
| GR5 | Opponent NECTAR is the drive team's responsibility: the operator does not collect it, and reverses the intake (gamepad 2 B) if it is picked up. There is no software check | G408 |
| GR6 | `helpers/MatchInfo` MUST know which of our two CELLS faces up (`MatchInfo.isCellAUp()`): the setup position at Auto `init()`, flipped by each TIP (`MatchInfo.markHiveTipped()`), kept from Auto to TeleOp like the rest of `MatchInfo`. A TIP is entered by the operator (gamepad 2 left bumper); the HIVE camera MAY confirm it later. After a TIP, launching pauses for `LauncherConfig.TIP_PAUSE_MS` | 9.6, 10.5.1 |
| GR7 | BIOBUZZ has no launch zones: the robot may launch from anywhere. The aim heading MUST follow the upward CELL. The launcher MUST use ONE speed, `LauncherConfig.LAUNCH_RPM`, tuned from our launch spot (`FieldConfig.LAUNCH_SPOT`), where Auto and the S2 assist launch: one number is easy for rookies to tune. The robot does not know which ball is next (POLLEN 2.8 in or NECTAR 3.6 in), so one speed serves both. The feeder is a windmill turned by a continuous servo: `robot.shooter.launch()` spins up, runs the windmill while the flywheel is at least `LauncherConfig.MIN_FEED_RPM` (pausing it while the speed recovers), and stops after `LauncherConfig.FEED_TOTAL_MS` of feeding, enough to empty the hopper. The shooter never runs the intake (`docs/DESIGN-REVIEW.md`, section 14, H1–H2). A speed that follows the distance to the upward CELL (a table), and tables per ball type, are future improvements | 9.6, 9.8 |
| GR8 | Every auto path MUST be checked at INIT: it stays on our side of the field (columns A–C red, D–F blue) and out of the HIVE footprint plus `FieldConfig` margin. A failing path shows a red warning on the INIT screen | G402, G409, G417 |
| GR9 | Start positions MUST be a fixed list in `FieldConfig` (touching the wall, our side, not in the LOADING ZONE); each Autonomous routine uses one of them | G304 |
| GR10 | Poses are written for RED, the default alliance. BLUE poses MUST be the RED pose turned 180° about the field centre (72, 72), because the field is rotationally symmetric (agreed, Q7). `FieldPaths.place(...)` (named `forAlliance` in earlier versions) does it by chaining both reflections: `PoseFactory` `mirrorX(72.0).mirrorY(72.0)` | 9.3 |
| GR11 | TeleOp MUST rumble both gamepads at 1:00 left (NECTAR may be entered, FLOWERS open) and gamepad 1 at 0:20 left (time to PARK). The header shows how many NECTAR the human player may enter (one per TIP before 1:00 left) | G410, G426 |
| GR12 | The robot MUST stay within 8 motors and 8 servos, one Control Hub and at most one Expansion Hub. `HardwareNames` keeps the count in its header. The StarterBot uses 6 motors (so the Expansion Hub is needed) and 3 servos | R503, R701 |
| GR13 | **Up to two cameras, each optional, one job each.** Each camera has its own on/off switch in `HardwareNames`, so a team connects and configures none, one or both. A camera that is switched off is never looked for. A camera that is switched on but missing or not answering at INIT is marked FAULTED, and the OpMode still runs. (1) The **HIVE camera** is a USB webcam (UVC), configured as "Webcam": the team's is an Arducam OV9281 global-shutter camera, but nothing in the code is specific to it, so another webcam (a Logitech C920, say) can replace it. It looks up at the CELL tags and reads them with the SDK's `VisionPortal` and `AprilTagProcessor`, using the SDK's BIOBUZZ tag library: each CELL's four tags are one **cluster** (TU06, 9.9: red opposite the audience 30–33, red audience side 34–37, blue audience side 38–41, blue opposite the audience 42–45), which gives one pose for the whole CELL. Its lens numbers live in `CameraConfig`; all four at 0 means the SDK's own list. It answers which CELL it sees, its bearing and distance, and where that puts the robot on the field; it is the only source of the camera pose fix (GR14). (2) The **object camera** is a HuskyLens (I2C) in colour recognition, trained on three colours: red NECTAR, blue NECTAR and yellow POLLEN. It answers what it sees and where in its picture. Nothing uses its answers at first (telemetry and the match log only). The HuskyLens does not read CELL tags: it runs one algorithm at a time | 9.9, G408, R707, R708 |
| GR14 | **Camera pose fix.** `Robot.update()` MAY correct the Pedro pose from the HIVE camera (through `drive/CameraPoseFix.java`, after `drive.update()`), at most every `CameraConfig.FIX_EVERY_MS`, and only when ALL of these hold: the HIVE camera is on, not FAULTED and calibrated (`CameraConfig.WEBCAM_CALIBRATED`, set by the team once its lens numbers are measured); the Pinpoint is `READY`; the cluster seen is our **upward** CELL (`MatchInfo`); at least `CameraConfig.FIX_MIN_TAGS` (2) of its 4 tags are seen; the detection is younger than `FIX_MAX_AGE_MS`; the CELL is nearer than `FIX_MAX_RANGE_IN`; the robot is nearly still (`Drive.getSpeedInPerS()` under `FIX_MAX_SPEED_IN_PER_S`); the camera's heading agrees with the Pinpoint heading within `FIX_MAX_HEADING_DIFF_DEG`. The fix changes **x and y only**; the heading stays the Pinpoint's. A fix that would move the pose more than `FIX_MAX_JUMP_IN` is not applied: it raises a WARNING and an EVENT. One under `FIX_MIN_JUMP_IN` is skipped (already right). A webcam that sends no picture for `WEBCAM_NO_PICTURE_MS` is FAULTED, which stops the fix. When the pose is not known (S1), a fix that passes makes it known, so the S2 assists work again. Every fix applied is an EVENT `POSE_FIX` with its size. Seeing the other CELL of ours while `MatchInfo` says this one is up is logged (`CELL_MISMATCH`) and not used: a missed TIP press shows up in the log. `CameraConfig.POSE_FIX_ON` turns the whole fix off | 9.9 |

## Driving (R1, R2)

The robot MUST always drive field-centric: pushing the stick away from the drivers moves the robot away from them, whichever way it faces. Gamepad 1 controls driving and nothing else.

**Field-centric rules**

- Field-centric MUST be the normal mode. DecodeBot's `DriveConfig.ROBOT_CENTRIC` switch is removed. Robot-centric is used only as a safeguard fallback (Pinpoint not `READY`, or a heading jump) or when the driver presses X, and every switch is written to the match log (see Troubleshooting C).
- In field-centric mode, `Drive.driveWithSticks(forward, right, clockwise)` MUST call Pedro's `ManualDrive.fieldCentric(powers, heading, offset)` every loop. The heading comes from the Pinpoint through the Pedro follower. In robot-centric mode (the fallback, or X) the stick powers go to the follower without the rotation.
- `offset` is the alliance's driver-facing angle. It comes from `DriveConfig.BLUE_DRIVER_HEADING_DEG` and `DriveConfig.RED_DRIVER_HEADING_DEG`, picked by the alliance chosen during INIT (kept in `MatchInfo`; RED until chosen). This means "away from the drivers" is correct on both alliances without a heading reset. In our field frame (the field image as drawn, origin bottom-left, red ALLIANCE AREA on the left wall; agreed, Q8) red drivers face 0° and blue drivers face 180°, so today's `DriveConfig` values are swapped when the code is restructured.
- **Pose hand-off:** auto saves its Pedro pose in `helpers/PoseMemory.java` every loop and in `stop()`. TeleOp `start()` MUST start from that pose, and the pose is then **known**. If no auto ran in this app session, TeleOp starts as **S1**: it assumes the robot faces away from the drivers (heading only, pose **not** known) and shows `"No auto pose: S1 only. Press Y facing away from drivers"`.
- **Heading reset:** gamepad 1 **Y** sets "the way the robot faces now = away from the drivers". This fixes drift during a match and turns field-centric back on after a fallback. Each reset MUST be written to the match log.
- Stick input passes through a deadband (`DriveConfig.STICK_DEADZONE`, applied in `GamepadInput`), then goes to Pedro at full scale (no speed multiplier).
- Speed and acceleration limits come from Pedro's tuning parameters in `pedro/Constants.java` (`ForesightConfig`: `maxPathSpeed`, `maxVelocityConstraint`, `maxAccelerationConstraint`, `maxDecelerationConstraint`, `maxBrakingPower`), not from team code. In Pedro 3.0.1 these apply only while following a path or holding a pose. In manual driving (`Follower.manual`) the stick powers go straight to the motors, so teleop driving is at full power. Drive brakes when the sticks are released (`MecanumConfig.manualBrakeMode`, default on).

**Three stages of driving.** The layers below the OpMode are the same in every stage.

| Stage | Who drives | Where | Needs |
| --- | --- | --- | --- |
| S1 Manual | The driver, field-centric | TeleOp | The heading only |
| S2 Assisted | The driver, plus buttons that drive one short fixed path (to our favourite launch spot, to our LOADING ZONE), then hold | Same TeleOp | The full pose |
| S3 Autonomous | The robot | `auto/BioBuzzAuto.java` | The start pose |

- An assist is one button, one fixed destination in `FieldConfig`, and one straight line or curve from where the robot is now, built by `drive/FieldPaths`. **Moving any stick takes the robot back in the same loop**, even in the middle of a path. No mode or toggle is needed.
- An assist is refused with a warning (and the event `ASSIST_REFUSED`) while the pose is not known: no auto pose, or after a Pinpoint fault. "Set pose here" (D-pad left, held 1 s, robot sitting in our reset corner, `FieldConfig.RESET_CORNER`: a field corner on our side, back on the left wall and side on the far wall) makes the pose known again (agreed, Q4; the LOADING ZONE has only one wall, so a field corner is used). An assist whose path would cross the HIVE keep-out box is also refused.
- `Drive` has no states. It has driver operations (`driveWithSticks`, `driveWithSticksAimedAt`, `resetHeading`, `switchDriveMode`) and path operations (`followPath`, `isDrivingItself`, `isPathDone`, `holdHere`, `stopDrivingItself`). The OpMode decides which to use.

**Gamepad 1 map** (only the driver's controls; changes go in `teleop/` and the cheat sheet)

| Control | Action |
| --- | --- |
| Left stick | Move (field-centric) |
| Right stick X | Turn |
| Y | Reset field heading ("facing away from the drivers"); field-centric back on |
| X | Switch field-centric / robot-centric by hand |
| A | S2: drive to our favourite launch spot (`FieldConfig.LAUNCH_SPOT`; launching works from anywhere, this is just a known good spot) |
| B | S2: drive to our LOADING ZONE (park, or pick up NECTAR) |
| Right bumper (hold) | Aim: keep facing the upward CELL while driving (Pedro `ManualDrive.headingLock`) |
| D-pad left (hold 1 s, robot in our reset corner: back on the left wall, side on the far wall, `FieldConfig.RESET_CORNER`) | Set pose here (pose known again) |
| D-pad left / right (INIT only) | Switch alliance RED / BLUE (see Autonomous, Pre-match selection) |
| Back / Share | Mark a moment in the match log (`MARK:driver`), for post-match analysis |

## Operator controls (R2)

Gamepad 2 runs every mechanism, and only gamepad 2 does. The button map stays in one method, `handleOperator()` in `teleop/BioBuzzTeleOp.java`. A student can change a button there without opening a mechanism.

**Rules**

- Only OpModes (teleop, auto, test and Field Check OpModes) read `gamepad1` or `gamepad2`, always through `helpers/GamepadInput`. Only OpModes rumble a gamepad or set its LED. `Robot`, state machines, mechanisms and the other helpers never touch a gamepad. Autonomous reuses `Robot` unchanged because of this.
- For matches, `teleop/BioBuzzTeleOp.java` holds both gamepad maps: gamepad 1 in `handleDriver()`, gamepad 2 in `handleOperator()`.
- Each loop, a button is read once into a local `boolean` and then used. This is the DecodeBot `handleOperator()` pattern, and it exists because button reads are edge-detected.
- Every gamepad 2 button calls one `Robot` method. Logic like "only launch when up to speed" lives in the state machine, which calls `log.warn(...)` when it refuses a command.
- No button may command both driving and mechanisms (R2). The driver drives and aims; the operator launches.
- One button MUST always be the **stop-all** button. It is D-pad down, as in DecodeBot, and it calls `robot.stopMechanisms()`.
- Analog controls (triggers, sticks) MAY be used for proportional mechanisms, through a deadband in `ControlsConfig`.
- Rumble feedback SHOULD tell the drive team about events they can't see well: an urgent ALERT (Robot keeps it; the OpMode rumbles), "launcher timed out", 1:00 and 0:20 left. Each rumble event MUST be named in `ControlsConfig`.
- The controls cheat sheet MUST be in three places, kept the same by hand: the teleop file's header comment, the `TelemetryConfig.GAMEPAD_HELP` lines, and `docs/CONTROLS.md`, which has a printable diagram for the drive team.

**Gamepad 2 map.** TODO(BioBuzz): confirm once the robot is built.

| Control | Action |
| --- | --- |
| A | Intake on / off (`robot.intake.toggle()`) |
| B (hold) | Reverse the intake, to spit out (`robot.intake.reverse()`); also how opponent NECTAR is pushed out (G408) |
| X (hold) | Unjam: windmill backwards to free a stuck ball (`robot.shooter.unjam()`, let go: `stopUnjam()`); cancels a launch |
| Right trigger | Launch: empty the hopper (`robot.shooter.launch()`) |
| Y | Spin the launcher up early (`robot.shooter.spinUp()`) |
| Left bumper | "Our HIVE just TIPPED" (`MatchInfo.markHiveTipped()`) |
| D-pad down | Stop all mechanisms (fixed) |
| Back / Share | Mark a moment in the match log (`"OPERATOR MARK"`) |

## Autonomous

Autonomous (stage S3) is a step list that drives the same `Robot` as teleop. It uses the same section layout as a state machine, so students learn the pattern once.

**Structure**

- `auto/BioBuzzAuto.java` holds `enum Step` and a `switch` in `runStep()`. Each step does three things: on its first loop it starts something (`robot.drive.followPath(...)`, `robot.shooter.launch()`); then it checks whether that thing is done (`robot.drive.isPathDone()`, `!robot.shooter.isLaunching()`); then it checks its own timeout from `AutoConfig`.
- Each loop does the park-by guard (GR2), `runStep()`, `robot.update()`, `PoseMemory.save(...)`, then telemetry and the match log.
- A step that times out writes `"TIMEOUT <step>"` to the match log and moves on, so a jam does not waste the whole autonomous. A drive step that times out calls `drive.holdHere()` first.
- Auto `init()` resets `MatchInfo`'s per-match values (including the HIVE: which CELL is up, TIPS) and may grip the preloads (GR3). Nothing else moves before PLAY.

**Paths and positions**

- `drive/FieldPaths.java` builds every path, for Auto and for the TeleOp assists. Pedro's path API (`Paths.line`, `Paths.curve`, `PoseFactory`) appears only in this file and in `drive/Drive.java`.
- Positions live in `configurations/FieldConfig.java` in inches and degrees, written for the RED alliance. `FieldPaths.forAlliance(pose, isRed)` turns them for BLUE (GR10).
- Auto's paths are built in `init_loop()` whenever the alliance changes, drawn on the Dashboard field, and checked against GR8.
- `robot.drive.setStartingPose(...)` is called in `start()`, from the chosen alliance and start position. The start pose MUST match where the robot is physically placed, which is the main cause of autonomous errors.

**Pre-match selection**

- **Only the alliance is picked at the field.** It changes every match (the schedule assigns it), so it is picked during INIT on the Driver Station, in both Auto and TeleOp: gamepad 1 D-pad left or right switches RED / BLUE, and the INIT screen shows it. It is kept in `MatchInfo`, so TeleOp starts with what Auto had.
- **The routine** (one plan for the 30 seconds) is picked in INIT too, with gamepad 1 D-pad up/down. It changes `AutoConfig.ROUTINE`, so the choice stays until it is changed or the app restarts. Each routine has its own start position. `START_DELAY_S` (0 to 10 s) is agreed with the alliance partner and set in `AutoConfig` before the match.
- Auto has FOUR routines. The first two: `NEAR_WALL_START_LAUNCH_LOADING_ZONE_PARK` (launch the 4 preloads from our launch spot, park) and `ALLIANCE_WALL_START_LOADING_ZONE_PARK` (no launch: the backup). Every routine is one class in `auto/routines/`; the OpMode does the delay, the path checks and the PARK for all of them. The other two: `NEAR_WALL_START_LAUNCH_GARDEN_COLLECT_LAUNCH_LOADING_ZONE_PARK` and `FAR_WALL_START_WAIT_HIVE_TIP_LAUNCH_LOADING_ZONE_PARK` (`AUTO_GUIDE.md`, "Checking routines 3 and 4"); a `FieldConfig ..._MEASURED` switch takes one out of the picker. Walls are named from our side: `NEAR_WALL` (our GARDEN's wall), `FAR_WALL` (across from it), `ALLIANCE_WALL` (our drivers' wall).
- The INIT screen shows the alliance and, in Auto, the routine, where to place the robot, the plan and the delay, so the drive team can check them before PLAY. They are written to the match log header.

**Vision** (up to two cameras, GR13, GR14). `vision` owns both: `mechanisms/HiveCamera.java` (the webcam, looking up at the CELL tags) and `mechanisms/ObjectCamera.java` (the HuskyLens, colours of NECTAR and POLLEN). Each answers questions only. Robot decides whether to use an answer: today it uses one, the HIVE camera's pose fix (GR14). The aim button and the S2 assists then work from the corrected pose, unchanged. `docs/CAMERA_GUIDE.md` explains mounting and switching on each camera, calibrating the webcam and measuring where it sits on the robot, and training the HuskyLens.

## Telemetry and dashboard (R6)

Every OpMode MUST send the same telemetry to the Driver Station and FTC Dashboard through `DashboardTelemetry.create(telemetry)`. `t.update()` is called once per loop. The Driver Station screen stays short enough to read during a match; detail goes to the Dashboard.

**Required content**

| Group | Lines | Switch in `TelemetryConfig` |
| --- | --- | --- |
| Match header (always first) | Alliance, match time left, loop time (ms), battery (V), FIELD/ROBOT and heading, intake on or off, launcher ready, the upward CELL, TIPS, any active **ALERT** | Always on |
| Each state machine | State and seconds in it, running, the last warning (shown 4 s) | One switch per state machine |
| Each mechanism | Its key values, or `FAULTED: <reason>` | One switch per mechanism |
| State history | Last change, its reason and age, plus the 4 changes before it (`StateLog`) | `HISTORY` (off by default) |
| Mechanism details | Motor powers, velocities, currents, servo positions, sensor readings | `DETAILS` (off by default) |
| Drive pose | x, y, heading (deg), whether the pose is known (S2 allowed), and where it came from | `DRIVE` |
| Controls cheat sheet | One line per gamepad | `GAMEPAD_HELP` |

**Dashboard**

- Every `*Config` class MUST be `@Config` with `public static` (not `final`) fields, so values can be changed live at `http://192.168.43.1:8080/dash`. Each config file's header MUST say that live edits are lost on restart and good values must be typed back into the file.
- The Dashboard field view MUST draw the robot pose, the current path (auto and assists) and the upward CELL, through `helpers/FieldDrawing.java` (the Dashboard canvas). Pedro 3's tuning package has no drawing helper to reuse.
- The field view SHOULD use the BioBuzz field as its background, from `TeamCode/src/main/assets/images/field-biobuzz.png` (the Dashboard serves that folder at `/images/`; it does not serve other asset folders), so poses and paths can be checked against field elements. How Dashboard 0.6 loads a custom background is checked during implementation and written up in the LLD.
- The Dashboard graph SHOULD plot the key numbers: flywheel (or similar) target vs. actual velocity, loop time, and battery voltage. Add them with `TelemetryPacket.put(...)` in `helpers/` and in no other folder.

**Performance:** telemetry MUST NOT push the loop time over its budget (see Troubleshooting). Driver Station telemetry SHOULD be sent no more than every 100 ms (`telemetry.setMsTransmissionInterval`).

## Troubleshooting (R7, R8, R9)

Troubleshooting is one loop with four stages: check the robot, detect and recover during the match, record every run, and analyse it afterwards so the next check is better. Each tool reports in plain words on telemetry and writes to the match log. A student SHOULD NOT need a laptop to find out what went wrong during a match; the laptop is for the analysis afterwards.

| Stage | When | Who | Tool |
| --- | --- | --- | --- |
| 1a. New field | First practice-field slot at each event, and after a big repair | Pit crew + a driver | `fieldchecks/` OpModes (A) |
| 1b. Before every match | In the pits, before queuing | Pit crew | `testing/RobotCheck.java` + `docs/MATCH_DAY.md` checklist (B) |
| 2. Detect and recover | During the match | Driver + operator | `helpers/HealthMonitor` (loop time, battery, Pinpoint, heading jump), `helpers/Alerts`, gamepad 1 recovery buttons (C) |
| 3. Record | Always, when logging is on | Nobody: automatic | `helpers/MatchLogger` + `helpers/BatteryMonitor` (D, E) |
| 4. Analyse | Back in the pits, about 5 minutes per match | Data lead + drive team | `tools/plot_match.py`, `Log Viewer`, match sheet (F) |

Each analysis can add a new check, a new alert or a fix, which feeds back into stage 1.

### A. Confirming tuning on a new field (R7)

A new field is a new robot: tile grip, tile wear and walls differ from our practice field, so braking distance and path accuracy can change. The Field Checks MUST re-measure what the field can change, confirm that the robot-only calibration survived the trip, and compare every result with our **home baseline**. The full set MUST fit in two short practice-field slots (about 5 minutes each).

**One folder, one OpMode per test.** The Field Checks live in `fieldchecks/`, group `"Field Checks"` on the Driver Station, numbered in running order. A failed test can be re-run on its own instead of repeating the whole set. Shared work (field name, baseline compare, PASS/WARN/FAIL, results kept between OpModes, telemetry) lives in `helpers/FieldCheckHelper.java`. Baseline values and tolerances live in `configurations/FieldCheckConfig.java`.

| # | OpMode | Robot does | PASS when (starting values) | Field-dependent? |
| --- | --- | --- | --- | --- |
| 01 | `FieldCheck01_Hardware` | Nothing | Every device in `HardwareNames.ALL_DEVICES` is found (`hardwareMap.tryGet`, so every missing one is listed), both hubs answer, Pinpoint is `READY`, each camera that is switched on answers (one that is off shows "off") | No |
| 02 | `FieldCheck02_Battery` | Nothing, 2 s | Resting voltage at least 12.5 V. Also compared with the baseline battery voltage: more than 0.5 V apart marks tests 07 to 09 "battery differs from baseline" (at most WARN) | No, but it changes 07 to 09 |
| 03 | `FieldCheck03_Still` | Nothing, 10 s, hands off | Heading creeps no more than 0.5°; Pinpoint stays `READY` | No |
| 04 | `FieldCheck04_Push` | Crew pushes it 2 tiles (48 in) along a seam, then 2 tiles sideways | Distance within ±0.75 in, sideways drift within ±0.5 in | Mostly no |
| 05 | `FieldCheck05_Spin` | Crew turns it 4 full turns by hand, back to the seam | Heading error within ±2° | No |
| 06 | `FieldCheck06_FieldCentric` | Robot turned 90°; driver pushes the stick away from the drivers | Driver confirms it moved away: A = yes, B = no | No |
| 07 | `FieldCheck07_Brake` | Full power to a set speed, then coast; forward, then sideways | Deceleration within 15% of `naturalForwardDeceleration` / `naturalStrafeDeceleration` in `Constants` and the baseline | **Yes** |
| 08 | `FieldCheck08_Line` | Pedro straight line, 48 in, stop on a seam | End error within the baseline + 0.75 in; overshoot and settle time shown | **Yes** |
| 09 | `FieldCheck09_Square` | Pedro 48 in square, back to start | End error under 1.5 in and 3° | **Yes** |
| 10 | `FieldCheck10_Wall` | Robot squared against a wall | Heading within 3° of the nearest 90° (snap-to-90° is a future improvement) | Partly |
| 11 | `FieldCheck11_Mechanisms` | One bench check per mechanism, through the subsystem menus, no balls: the intake (roller and side wheels) runs 1 s; the flywheel reaches `LAUNCH_RPM` within `SPIN_UP_TIMEOUT_MS`; `robot.shooter.launch()` turns the windmill for `FEED_TOTAL_MS` and ends. The crew watches that the servos turn the right way (they have no sensors) | None FAULTED; up to speed in time; the launch feeds for `FEED_TOTAL_MS` and ends | No |
| 12 | `FieldCheck12_Camera` | Part 1, HIVE camera: robot on our launch spot, facing the upward CELL. Part 2, object camera: the crew holds a red NECTAR, a blue NECTAR and a POLLEN in front of it, one after another (A = next) | Part 1: the webcam sees that CELL's cluster on at least 80% of its reads, and its field position is within `FieldCheckConfig.CAMERA_POSE_TOLERANCE_IN` of the launch spot. Part 2: each colour is recognised as the right one. A camera that is switched off is a WARN ("off"). Event lighting is a common cause of failure | **Yes** |
| 13 | `FieldCheck13_Summary` | Nothing | Shows every result, plus battery sag (resting from 02, lowest during 07 to 09) | – |

**Rules**

- Positions MUST be checked against **tile seams** (every 24 in) and walls, never tape: we may not mark event fields.
- Test 07 MUST use the same method as Pedro's `ForwardDeceleration` and `StrafeDeceleration` tuners (power 1 until the target speed, then coast with `drivetrain.stop(false)`, average the slow-down until speed is under 1 in/s), so its numbers compare directly with `Constants`. Those tuners are internal to the Quickstart's `procedures/ForesightTuner.java` and cannot be called from team code, so `FieldCheck07_Brake` carries its own copy of the method, with a comment naming the tuner it copies. It compares with `naturalForwardDeceleration` / `naturalStrafeDeceleration` in `Constants.foresightConfig`, which exists once Constants is filled in at tuning. On a WARN or FAIL the screen prints the measured value to use for this event.
- Paths in 08 and 09 start from wherever the robot is placed, so they work anywhere on the field.
- Results: **PASS** within tolerance, **WARN** between 1× and 2× tolerance (look at it), **FAIL** beyond 2× or an absolute limit broken (fix before matches). Each result is kept in a `static` field of `FieldCheckHelper` for the Summary, and logged as a `FIELDCHECK_<nn>` event so nothing is lost if the app restarts.
- The field name (`home`, `event-practice-1`, …) is set in `FieldCheckConfig.FIELD_NAME` before the checks. Every Field Check writes a match log; its OpMode name is in the file name.
- **Baseline:** the same tests run at home, and the values printed by the Summary are copied into `FieldCheckConfig` with the date. They MUST be re-recorded after any re-tune or hardware change.
- A FAIL tells the student which tuning procedure to run next. That procedure lives in the Quickstart's `pedro/procedures/` and is written up in `docs/PEDRO_TUNING.md`. The first time the robot runs on a field, it MUST pass every test.

| Outcome | Action before qualification matches |
| --- | --- |
| 02 FAIL | Charge or swap the battery and start again. Don't judge a field on a weak battery |
| 03, 04 or 05 FAIL | Hardware damaged in travel (pod, Pinpoint mount, cable): fix before anything else |
| 07 WARN or FAIL | Use the measured deceleration for this event, then re-run 08 |
| 08 or 09 FAIL | Adjust auto end poses for this field, or re-run Pedro's tuners for the failing direction |
| 07 to 09 "battery differs" | Re-run with a battery closer to the baseline voltage before changing any tuning |
| 12 FAIL | HIVE camera not seeing the CELL: the exposure and gain in `CameraConfig` and the lighting. Seen but in the wrong place: the camera's mount position in `CameraConfig`, its calibration, and `FieldConfig`'s CELL positions; until fixed, set `CameraConfig.POSE_FIX_ON = false`. Object camera: the HuskyLens's screen, its colour training, the learned ids in `CameraConfig`, and the lighting |

### B. Before every match: Robot Check

`testing/RobotCheck.java` (group `"Tests"`) MUST take about one minute in the pits and end with **READY FOR MATCH** only if every step passes. A = next step, B = repeat. It writes a match log like any OpMode.

| Step | Robot | Measures | PASS when (starting values) |
| --- | --- | --- | --- |
| 1. Battery | Still | Resting voltage over 2 s | At least 12.5 V |
| 2. Pinpoint | Still | Status and update rate (`getFrequency()`) | `READY`; rate steady near the value noted on the first run |
| 3. Gyro still-test | Still, 10 s | Heading change | No more than 1° |
| 4. Drive motors | Clear around the robot | Each motor at 0.3 power for 0.5 s, one at a time, taken straight from `hardwareMap` (the Pedro follower is not built); the screen names the motor | Crew confirms each wheel turns the right way |
| 5. Logger | – | `LogConfig.ENABLED`, free storage | On, and more than 50 MB free |

Things code cannot see (connectors seated, Pinpoint mounted firmly, battery strapped down) stay on the paper checklist in `docs/MATCH_DAY.md`.

### C. Match-time issues: detect and recover (R8)

`helpers/HealthMonitor.java` watches the robot every loop: loop time, battery, Pinpoint status and heading jumps (one helper; the earlier separate `LoopMonitor` was merged into it to keep the file count down). Problems raise an **ALERT** through `helpers/Alerts.java`: the newest ALERT shows under the telemetry header, every ALERT is an `EVENT` row in the match log, and an urgent ALERT rumbles both gamepads, done by the OpMode (`robot.hasNewUrgentAlert()`). The robot MUST keep running instead of crashing.

| Problem | How it is detected | What the robot does |
| --- | --- | --- |
| Slow loop | Loop time averaged over 1 s is above 25 ms, or any single loop in that second took over 100 ms | ALERT (not urgent), at most once a second. Bulk reads are off for now; turning them on is the first fix to try (LLD, Future improvements) |
| Low battery | Below 12.0 V at INIT, or below 9.0 V for over 0.5 s during play | During play: urgent ALERT, once per match. A low reading at INIT does not stop the OpMode; TeleOp's INIT screen shows "LOW - swap the battery" |
| Pinpoint not `READY` | The status changes to anything but `READY` (a fault, or it restarted after a power blip) | Drive switches to **robot-centric**, the pose is no longer known (assists refused), urgent ALERT. Driving is never stopped for this. When the status is `READY` again, Y turns field-centric back on |
| Heading jump | The heading changes more than `MAX_TURN_DEG_PER_S` × loop time + 10° in one loop (720°/s is faster than any FTC robot turns), measured the short way round. A heading our own code sets (Y, set pose here, start pose) is not a jump | Drive switches to **robot-centric**, urgent ALERT |
| Device disconnected | A mechanism device read throws an error | That mechanism is marked FAULTED (`Mechanism.runUpdate()`) and its outputs are set to zero. Urgent ALERT names it. The rest of the robot keeps working; a state machine that needs it stops with a warning |
| Mechanism stuck | A state machine's timeout fires | Go to a safe state and `log.warn(...)` |
| Robot restarted mid-match | `PoseMemory` is empty in teleop | TeleOp runs as S1 (assists refused): warning and instructions for a heading reset and for "set pose here" (see Driving) |

**Heading safeguards.** Field-centric driving is only as good as the heading. The checks above catch **sudden** problems (Pinpoint reset or fault, a heading jump). A **slow** creep from a bad gyro calibration is handled by the drive team: hands off the robot during INIT, and Y ("facing away from the drivers") when field-centric feels rotated.

**Recovery buttons (gamepad 1).** The driver owns heading recovery, so gamepad 2 stays on mechanisms (R2).

| Button | Action |
| --- | --- |
| Y | "The robot now faces away from the drivers": heading reset, and field-centric back on |
| X | Switch field-centric / robot-centric by hand, if the heading can't be trusted and nothing else works |
| D-pad left (hold 1 s, in our reset corner) | Set pose here: the pose is known again, assists work |

Snap-to-90°, an in-match gyro recalibrate, INIT drift checks, gamepad-disconnect and pose-jump detection, motor-stall detection and gamepad LED colours are future improvements (LLD section 14), left out to keep step 4 simple.

**Signals to the drive team.** The telemetry header shows the alliance, time left, loop time, battery, `FIELD` or `ROBOT` drive mode, the heading (−180° to 180°, so "away" reads near 0 instead of flickering between 0 and 360) and the stage (S1 only / S2 ready); the drive line shows the Pinpoint status. The newest ALERT shows under the header. Urgent ALERTs rumble both gamepads.

**Rules**

- Mechanisms MUST get their devices in their constructor with the plain SDK call, `hardwareMap.get(DcMotorEx.class, HardwareNames.MOTOR_INTAKE)`, so a missing device crashes at INIT with the SDK's message (`Unable to find a hardware device with name "intake" and type DcMotorEx`) and problems are found before the match. There is no team wrapper around `hardwareMap.get`. After PLAY, nothing MUST throw: errors in a mechanism are caught by `Mechanism.runUpdate()` (FAULTED), and other faults are caught in `helpers/` and turned into ALERTs.
- Every ALERT, every state change and warning (`StateLog`), and every pose or drive-mode change MUST be written to the match log as an EVENT.
- Thresholds live in `configurations/HealthConfig.java`. The values above are starting values, to be set from our own logs.
- `docs/MATCH_DAY.md` MUST give a one-page pre-match checklist (a charged battery, Pinpoint light, alliance, start and delay chosen, start pose placed, wires) and a between-match checklist, and MUST teach the drive team the recovery buttons.

### D. Battery voltage as a signal

Battery voltage is a likely hidden cause of match-only problems: a dip can reset sensors, slow motors and change how paths are followed. It MUST be logged in every DATA row and drawn on the **same time axis** as heading, loop time, drive effort and Pinpoint status, so a cause and its effect line up.

`helpers/BatteryMonitor.java`:

- Reads every hub's `VoltageSensor` (`hardwareMap.voltageSensor`) and keeps the **lowest**, because a dip on either hub matters.
- Each read is a separate hub command, so it MUST be sampled every `HealthConfig.BATTERY_SAMPLE_MS` (100 ms), not every loop.
- Is shared by `HealthMonitor` (low-battery ALERT, lowest since PLAY), `MatchLogger` (the voltage at PLAY in the file header, `battery_v` in every DATA row, `min_battery_v` in the END line), `RobotCheck` and the Field Checks. The battery is sampled every 100 ms and logged every 50 ms, so no dip between rows is missed.

| Question | What the log shows |
| --- | --- |
| Did the Pinpoint reset because of a voltage dip? | Pinpoint status change or heading jump at the same moment as a deep dip |
| Is this battery worn out? | Large sag (voltage at PLAY minus lowest) for normal driving, compared across matches |
| Why did the auto end short? | Lower voltage, so less motor power |
| Does one action draw too much? | Dips line up with a mechanism event |

The battery's **voltage** is measured by the robot (above). Which physical battery pack was used is not entered in the software (team decision, Requirements v2.4); a team that wants to track packs writes it on the paper match sheet. The thresholds (12.5 V resting to start a match, 12.0 V INIT warning, 9.0 V play warning, sag limit) are starting values and MUST be set from about 10 logged runs.

### E. Match logs for post-match analysis (R9)

`helpers/MatchLogger.java` MUST record every OpMode run to a CSV file on the Control Hub. A mentor or student can then rebuild what happened without having watched the robot, down to "what happened 2 s into the match".

**File**

- Folder: `/sdcard/FIRST/data/biobuzz-logs/`. **Not** `/sdcard/FIRST/matchlogs/`: the SDK writes its own match logs there (`AppUtil.MATCH_LOG_FOLDER`), and ours must not mix with them.
- Name: `<yyyy-MM-dd_HH-mm-ss>_<OpMode>_<ALLIANCE>.csv`, for example `2026-10-18_14-32-05_BioBuzzAuto_RED.csv`. The time comes first so files sort in the order they were run, and one match's Auto and TeleOp files sit next to each other. The OpMode name says whether it was a match, a test or a Field Check. Two files in the same second get `_2`, `_3`.
- Header block (`#` lines): OpMode, alliance, field name, battery voltage at PLAY, `started_epoch_ms` (Control Hub clock at PLAY, to the millisecond). Auto adds its start and delay. A snapshot of every `*Config` value is a future improvement.
- Then one line of column names: `type,t_s,event,<data columns>`. DATA rows leave `event` empty; EVENT rows stop after `event`.
- Footer: `# END rows=… min_battery_v=… worst_loop_ms=…`, written only by a clean stop. **A file without `# END` means the OpMode crashed or the robot lost power.**

**Which files belong to one match.** There is no match number in the software. A TeleOp file belongs to the Auto file just before it when it started within 180 s (`MATCH_JOIN_S` in the plot tool; the robot code does not need it) of that Auto file, on the same alliance. The plot tool and `LogViewer` use this rule.

**Match time.** Each OpMode's `t_s` restarts at 0 at PLAY, and Auto and TeleOp are separate files with a transition of varying length between them. The plot tool joins one match's files using `started_epoch_ms`: `match_s = t_s + (file start − Auto start) / 1000`, so `match_s` is 0 at Auto PLAY and TeleOp continues from the real moment it started. Only the difference between two clock readings on the same hub is used, so a wrong date on the hub does not matter.

**Rows:** two kinds in one file, told apart by a `type` column.

- `DATA` rows at `LogConfig.RATE_HZ` (default 20 Hz). Standard columns in every file, so one plot tool reads them all:

| Column | Unit | Notes |
| --- | --- | --- |
| `t_s` | s | Since PLAY of this OpMode |
| `match_s_left` | s | Match time left (TeleOp) |
| `loop_ms`, `worst_loop_ms` | ms | Latest loop, and the worst since the last row (so spikes are not missed at 20 Hz) |
| `battery_v` | V | Latest sample (D) |
| `x_in`, `y_in`, `heading_deg`, `heading_vel_dps` | in, °, °/s | Pedro pose; heading −180 to 180 |
| `pinpoint_status` | code | Enum order: 0 `NOT_READY`, 1 `READY`, 2 `CALIBRATING`, 3 to 7 faults |
| `follower_mode` | code | 0 `FOLLOW`, 1 `HOLD`, 2 `MANUAL`, 3 `IDLE` |
| `field_centric`, `pose_known` | 0/1 | Drive mode; whether assists are allowed |
| `stick_forward`, `stick_right`, `stick_turn` | −1 to 1 | Driver's stick values after deadband (forward +, right +, clockwise +) |
| `<mechanism>_faulted`, mechanism values | – | Each mechanism's fault flag and its key values, chosen in its `addLogValues()` (step 8) |
| `<statemachine>_state` | code | Each state machine's state (step 8) |

- `EVENT` rows whenever something happens, as `TYPE:text`: `PLAY` and `STOP`; `CHANGE:<part>: <from> -> <to> (<reason>)` for every state, drive-mode and pose change (from `StateLog.record`); `WARN:<part>: <message>` (from `log.warn`, including refused assists); `ALERT:<text>` for every ALERT (safeguards, low battery, slow loop, mechanism FAULTED, log errors); `PINPOINT:<status>` on every Pinpoint status change; `ASSIST:<name>` and `ASSIST_CANCELLED:stick`; `MARK:driver` and `MARK:operator`. Game events (`HIVE_TIP`, launches), auto steps and Field Check results are added with their features.

**Cost and safety**

- Logging MUST NOT add more than 2 ms to the loop on average. There is no background thread (team code has no threads, R3): the loop builds each row in a reused `StringBuilder` (no `String.format` per row) and writes it to a `BufferedWriter`, which keeps it in memory. The file is saved to storage at most every `LogConfig.FLUSH_S` (1 s) and at STOP. A slow save shows up as a `worst_loop_ms` spike in the log itself; a background writer is a future improvement if that is ever a problem.
- A file error turns logging off with one ALERT and never stops the robot.
- Storage: roughly 3 KB/s at 20 Hz, under 1 MB per match.

**On/off and retention**

- `LogConfig.ENABLED` is the default and is what runs at competition. It can be changed in Dashboard during practice. The choice is read once, at PLAY, so a file is never half-written. When off, every logger call returns at once: no file, no thread.
- Keep the newest `LogConfig.KEEP_FILES` (100) files; older ones are deleted at PLAY, before the new file is made.

### F. After the match: analysis and debrief

**On the Driver Station.** `testing/LogViewer.java` lists the last 10 runs. Each shows its start time, OpMode, alliance, duration, alert count, worst loop time, lowest battery, number of timeouts, and whether it ended cleanly (`# END`).

**On a laptop.** A mentor-side `tools/plot_match.py` (Python, pandas + matplotlib) MAY be used. It is not student code.

- `plot_match.py <file>` draws stacked graphs on one shared time axis, with EVENTs as vertical lines through every graph: heading (shaded by field or robot-centric), **battery** (resting voltage and the warning level as lines), drive effort, loop time, Pinpoint status, state machine states and launcher speed, and a field view of the path coloured by battery voltage.
- `--match <Auto file>` joins that Auto file with its TeleOp file (the rule above) on match time and shades Auto, transition and TeleOp.
- `--at 2.0` (or `--at 1:45`) prints the rows and events from 1 s before to 1 s after that match time.
- `--compare` overlays the battery voltage of several files, labelled by file, to show which runs sagged most.
- `--fieldcheck` builds the Field Check table (one row per field, one column per test) from the `FIELDCHECK_*` events.
- A printed summary gives duration, rows, clean end, resting and lowest voltage, worst loop time, and for every `ALERT` event the battery voltage at that moment and the lowest in the 2 s before it: the quickest test of "was it the battery?".

**Debrief, about 5 minutes per match**

1. Pull the files with `adb pull /sdcard/FIRST/data/biobuzz-logs/` or Android Studio's Device Explorer.
2. Run `plot_match.py --match <Auto file>`.
3. Ask the drive team what felt wrong, and when. Find it on the plot and in the summary.
4. Fill one row of the match sheet: match (from the event schedule), the log files, field, resting and lowest voltage, clean end, symptom (in the drive team's words), evidence (time, plot), cause, fix.
5. Anything new goes into the symptom table in `docs/DEBUGGING.md`.

`docs/MATCH_LOGS.md` explains how to copy logs (with `adb pull` or Android Studio), open them in a spreadsheet or the plot tool, and keep the match sheet. Match video from a phone or the event stream can be lined up with the log using the `PLAY` event time.

| Symptom | Likely causes | Evidence in the log | Fix |
| --- | --- | --- | --- |
| Field-centric suddenly rotated | Pinpoint reset, accidental Y, heading jump | Heading jumps; `PINPOINT:` event; `ALERT:HEADING JUMP`; `CHANGE:Drive` heading event (Y) | Secure the Pinpoint cable; check for a voltage dip at the same moment; Y facing away |
| Field-centric slowly rotated | Bad gyro calibration at INIT, Pinpoint mounting | Heading creeps while still; worse after many turns | Hands off at INIT; Y facing away; remount |
| Sluggish late in the match | Battery sag | Voltage trending down, deep dips under load | Fresh battery; retire a battery that sags every time |
| Auto fine at home, off at the event | Different tile grip, so different braking | Field Check 07 to 09 vs baseline | Use the measured deceleration; adjust end poses |
| Laggy or jerky drive | Slow loop | `worst_loop_ms` spikes; `ALERT:SLOW LOOP` | Remove slow code; fewer hardware reads; bulk reads (LLD, Future improvements) |
| Launches fall short or long | Not on our launch spot, wrong upward CELL (aim), low battery | `up_cell`, pose, `launcher_rpm` vs target, `battery_v` at each launch | Launch from the launch spot; press TIP when the HIVE tips; retune `LAUNCH_RPM`; fresh battery |
| Log ends early | Crash, power loss, disconnect | No `# END`; last voltage reading | Robot Controller log for the crash; check power connectors |

### G. TODO: Match Simulator

Not designed yet; recorded so it is not lost. A `testing/MatchSimulator.java` OpMode SHOULD keep the robot busy for a full match length (an auto-like part, the transition pause, then a teleop-like part) the way a real match would: Pedro paths to random safe positions, turns, sprints and stops, and the mechanisms' game actions through the subsystem menus, with the match logger on. It reuses `MatchLogger`, `BatteryMonitor`, `HealthMonitor` and the plot tool unchanged.

What it is for: battery behaviour under a realistic load without a real match; comparing batteries; reproducing match-only problems at home (Pinpoint resets under deep dips, heading jumps after hard turns, slow loops, hot motors); setting real voltage thresholds from data; and soak tests after repairs.

Questions for its design:

- [ ] Safe random positions: a list of allowed zones away from walls and field elements, and a seed so a run can be repeated exactly
- [ ] Load profiles: gentle, typical (taken from our own match logs) and worst case
- [ ] One game action per mechanism that the simulator can call. TODO(BioBuzz): once the mechanisms exist
- [ ] Safety: clear field, STOP always works, mechanism limits respected, a max-speed setting
- [ ] Results: a match log plus a summary of lowest voltage, sag, worst loop time and safeguard trips

## Testing and tuning

Each mechanism and each state machine MUST have its own test OpMode, so a student can check one thing without the full teleop. Drive tuning uses the Quickstart's own tuners in `teamcode/pedro/`, unchanged.

**Test OpModes** (`testing/`, group `"Tests"`)

| OpMode | Builds | Lets a student |
| --- | --- | --- |
| `Test: Drive` | `new Drive(hardwareMap)` only | Drive field-centric, see the pose, reset the heading, try the assists |
| `Test: <Mechanism>` (one each) | That mechanism only (`new Intake(hardwareMap)`) | Call each verb from a button, see every question's answer and the FAULTED flag |
| `Test: <Task>` (one per state machine) | `Robot` | Start and cancel it, see its state and history |
| `Test: Parts` | Only `hardwareMap` | Move one motor, servo or continuous servo from `HardwareNames.ALL_DEVICES` at a time with the D-pad, to check wiring and direction |
| `Robot Check` | Full robot | Run the one-minute check before every match (see Troubleshooting B) |
| `Field Check 01–13` (fieldchecks/, group "Field Checks") | Full robot | Run one new-field test at a time and see all results in the Summary (see Troubleshooting A) |
| `Match Simulator` (TODO) | Full robot | Run a full-length simulated match for battery and soak tests (see Troubleshooting G) |
| `Log Viewer` | Nothing | Read summaries of recent match logs |

**Rules**

- Test OpModes use the same mechanism, state machine and Drive classes as teleop. They contain no copied logic.
- Each test OpMode's header lists its buttons, and shows them on telemetry.
- Test OpModes also write match logs; the OpMode name in the file name shows it was a test.

**Tuning** (the Quickstart's `pedro/Tuning.java` and `pedro/procedures/`)

- Use the Quickstart's tuners where they are. Tuned values go into `pedro/Constants.java`, values only (see Base project and repository).
- Drive tuning follows the team's Pedro tuning kit (https://github.com/smrc-pune/pedropathing/tree/main/pedro-tuning-kit): its Tuning Checklist (stages 0–5 with a gate after each: drivetrain directions, Pinpoint directions and offsets, Foresight, wiring the Foresight config in, the follower tests), the Constants Explained guide and the tuning checker. `docs/PEDRO_TUNING.md` MUST point to the kit, summarise each stage with its gate, and say how it fits our code (the `Constants.java` structure the kit needs, `HardwareNames` directions, `UPSTREAM.md`). It does not copy the kit's steps, so there is one source.
- Mechanism tuning (velocity PIDF, servo positions, delays) is done live through Dashboard `*Config` values. Good values are then typed back into the config file. The guide says to commit them to git with the date and the field type.

## Documentation deliverables (R4, R5)

The documents MUST be Markdown files in `docs/` in the repository, so they change in the same commits as the code. They MUST be written for a student reader: short sentences, words defined on first use, and ASCII diagrams that show in Android Studio.

### High-level design: `docs/HLD.md`

1. The game and what the robot must do: match phases and timings, the points we plan to score, the game rules the software must respect.
2. The robot: each mechanism, its job in the game, and its hardware.
3. The software layers: the diagram, what each layer does and must never do, and "where does my code go".
4. Design patterns, by name, and where each is used; patterns not used, and why.
5. The building blocks: Robot, the `Mechanism` base class, the state machines, Drive and `FieldPaths`, and the off-the-shelf libraries.
6. The three driving stages (S1, S2, S3).
7. Both gamepad maps.
8. Autonomous plan: the step list.
9. Vision.
10. Data flow: telemetry, match log and alerts.
11. Growing the robot during the season (summary of the LLD checklists).
12. Risks and fallbacks.

### Low-level design: `docs/LLD.md`

1. Conventions: units, the field frame, alliance turning.
2. Packages and files.
3. Robot: fields, public methods, the `update()` order and why.
4. The `Mechanism` base class: hooks and fixed methods.
5. One section per mechanism: devices, `HardwareNames` entries, verbs, questions, `update()`, config values, log values.
6. Drive: driver and path operations, pose-known rules.
7. One section per state machine: an ASCII state diagram; a table of each state with its DO, CHECK and GO and its timeout; commands; config values.
8. Paths and game state: `FieldPaths`, the HIVE in `MatchInfo`.
9. OpModes: TeleOp structure, Auto step table (command, finish condition, timeout), test OpModes.
10. Helpers (public methods) and configurations (values and starting values).
11. How to extend: checklists to add a mechanism, a state machine, an assist and an auto step.
12. Telemetry, match log columns, EVENT types and ALERTs.
13. **Known implementation challenges**: each problem found while building, the options considered, what was chosen and why. It MUST cover at least:
    - **Pinpoint access.** Pedro's `PinpointLocalizer` keeps its `GoBildaPinpointDriver` private, but the safeguard needs `getDeviceStatus()`. `Drive` gets the device with `hardwareMap.get(GoBildaPinpointDriver.class, HardwareNames.PINPOINT)`, which returns the same object Pedro uses, and only reads its status (refreshed by Pedro's `update()`, no extra I2C read). Nothing else is written to it.
    - **Dashboard field background.** How the BioBuzz field image is loaded by the Dashboard canvas (from the app's assets or a URL), and its scale and origin in inches.
    - **Constants depends on team code.** `pedro/Constants.java` imports `HardwareNames`, and what that means for Quickstart merges.
    - **The HIVE camera's frames and the pose fix** (cluster frame to field frame, camera mount pose, latency, calibration), **the HuskyLens in colour mode**, **which CELL is up**, **detecting a disconnected device**, **arrays in `@Config`**, **Pedro 3 path headings** and **static state between OpModes**.
14. **Future improvements**: optimizations left out on purpose to keep the code simple, each with what it gains, what it costs and when to do it. It MUST cover at least:
    - **Bulk reads.** Off for now: every sensor and encoder read is its own hub command (about 1–2 ms each, slower on the Expansion Hub). Turning on `LynxModule` bulk caching makes each hub answer all its motor, digital and analog values in one read per loop; I2C devices (Pinpoint, color sensors, HuskyLens) are never bulk-read. Options: `AUTO` (one loop in the `Robot` constructor, values can never go stale, an extra read when one value is read twice in a loop) or `MANUAL` (fastest, but the cache MUST be cleared once per loop at the top of `Robot.update()`, and a missed clear freezes sensor values with no error; it also needs a stored hub `List`, so it belongs in a small helper under R3). Do this when `HealthMonitor` (the `loop_ms` column or a SLOW LOOP ALERT) shows loop times near the Slow loop threshold. Record the measured loop time before and after.
    - **Step 4 items left out to keep it simple:** snap heading to 90° (right stick button), in-match gyro recalibrate (hold left stick button) and the INIT drift checks, gamepad-disconnect and pose-jump detection, motor-stall detection, gamepad LED colours, a background log writer thread, and a `*Config` snapshot in the log header.
    - **Hide the test OpModes for competition** with one switch (`@OpModeRegistrar`, one registration file, separate switches for tests and Field Checks); a rebuild, not a Dashboard value.

### Design review: `docs/DESIGN-REVIEW.md`

The conflicts, misalignments and game gaps found when the design changed, how each was resolved, and the open questions for the team. It is updated whenever the requirements change direction.

### Student guides

| File | Answers |
| --- | --- |
| `README.md` | Where do I start? It gives the reading order (as in DecodeBot), state machines in 60 seconds, and a vocabulary list. |
| `docs/NEW_ROBOT_CHECKLIST.md` | The robot is built: what do we do, in what order, to make it match-ready? One checklist from the wiring list to the release build, with a "done when" for each step and the step that clears each `TODO(BioBuzz)`. |
| `docs/GETTING_STARTED.md` | How do I install Android Studio, open the project, build, deploy to the robot, and pick an OpMode? |
| `docs/FIRST_CHANGES.md` | Five small exercises in order: change a speed, change a button, add a telemetry line, add a state with a timeout, add an auto step. Each exercise lists the files to open and how to check the result. |
| `docs/HOW_TO_ADD_A_MECHANISM.md` | How do I add a mechanism (copy `template/TemplateMechanism.java`, names, config, two lines in its subsystem, a menu method, a test OpMode, buttons)? How do I add a state machine (copy `template/TemplateStateMachine.java`, build it in `Robot` with its mechanisms, a start method that cancels conflicts)? |
| `docs/AUTO_GUIDE.md` | How do I measure poses, edit `FieldConfig` and `AutoConfig`, add a step, check how RED poses are turned, and test with the robot on blocks? |
| `docs/CONTROLS.md` | What does each button do? A printable diagram of both gamepads. |
| `docs/DEBUGGING.md` | What is wrong? The 6 questions (from DecodeBot) plus ALERTs and how to read a match log. |
| `docs/TUNING.md` | What order do I tune in, and what does good look like? |
| `docs/PEDRO_TUNING.md` | How do I tune the drive (link to the team's Pedro tuning kit), and why is the position wrong? |
| `docs/PIDF_TUNING.md` | How do I tune the flywheel's PIDF (`LauncherConfig.SPEED_F`, then `SPEED_P`) so it reaches its speed quickly and recovers after each ball? |
| `docs/MATCH_DAY.md` | What do I check before and between matches, and what is the field check? |
| `docs/MATCH_LOGS.md` | How do I get logs off the robot, read them, and find the cause of a bad match? |
| `docs/CAMERA_GUIDE.md` | How do I switch each camera on, mount it, calibrate the webcam and measure where it sits, train the HuskyLens on NECTAR and POLLEN, and check them with `Test: HIVE Camera`, `Test: Object Camera` and Field Check 12? |
| `docs/GLOSSARY.md` | What do the words mean? Mechanism, state machine, state, hook, FAULTED, pose, pose known, field-centric, assist, S1/S2/S3, loop, deadband, PIDF, and each design pattern's name. The game words (POLLEN, NECTAR, CELL, TIP, …). |
| `docs/UPDATING_PEDRO.md` | How do I merge a new Quickstart release, resolve a Constants.java conflict, test the result and record it in UPSTREAM.md? |

Every guide MUST name exact file paths and method names, and MUST stay correct as the code changes. A pull request that changes behavior also updates the guides it affects.

## Open items and acceptance

The team MUST give the AI the facts below before it writes BioBuzz-specific code. Until then, the AI builds the skeleton, drive, troubleshooting tools and documents. It marks every gap with `TODO(BioBuzz)`.

**Open items (team to supply)** – see `docs/DESIGN-REVIEW.md`, section 5, for the full questions

- [x] BIOBUZZ game manual (TU05)
- [x] BioBuzz field image (`TeamCode/src/main/assets/images/field-biobuzz.png`)
- [x] Mechanism hardware: the goBILDA StarterBot with mecanum wheels (`3200-2627-0004`): intake roller + 2 continuous side-wheel servos, a windmill feeder on a continuous servo, a 1:1 flywheel launcher (`docs/DESIGN-REVIEW.md`, section 14). Storage sensing (counting balls, colour) is a future improvement (Q5)
- [x] Robot configuration names: goBILDA's (section 14, H4); `pinpoint`, `hiveCamera` (now a Webcam) and `objectCamera` (the HuskyLens) are ours (section 15)
- [ ] From the built robot: the hub and port of each device; servo and motor directions; launch direction (`LauncherConfig.AIM_OFFSET_DEG`, 0 front or 180 back); robot length and width (start poses)
- [ ] Does a NECTAR (3.6 in) pass the intake, hopper and windmill? goBILDA names only POLLEN. If not, GR5, GR7, GR11 and the B-button assist change
- [ ] Does launching work without the intake running (section 14, H2)?
- [x] Field frame, rotational symmetry and driver headings agreed (Q7, Q8)
- [ ] Field poses (RED side): start positions, our launch spot, LOADING ZONE approach and park, GARDEN line, our reset corner (a field corner on our side)
- [ ] Odometry: Pinpoint + 2 goBILDA 4-bar pods are being added (section 14, H3); mount, pod offsets and directions at drive tuning
- [ ] Cameras (section 15): which ones the team fits; the webcam working on the Control Hub (the SDK's ConceptAprilTag sample), its lens calibration, its mount position, exposure and gain; the HuskyLens's mounting and its three learned colours
- [ ] `FieldConfig` CELL A / CELL B positions measured on a real field, and which way each CELL's tag strip faces (the pose fix depends on them, GR14)
- [x] Which CELL is up: operator button first, camera may confirm later (Q2)
- [ ] Gamepad 2 map confirmed, once the mechanisms are built
- [x] Autonomous for the first competition: `LAUNCH_PARK` only (Q10, then v2.12; no launch zones)
- [x] FLOWER scoring: not planned (Q3)
- [ ] Team number and team name, for the front page (`.github/README.md`) and the Driver Station name
- [ ] Students added to the private `smrc-pune/biobuzz` repository (collaborators or an organization team), so they can clone it
- [ ] After drive tuning: the robot tests for the Pedro 3.0.2 merge (the tuning kit's Stage 5 tests and Field Checks 01–09), recorded in `UPSTREAM.md`
- [ ] Confirm on the robot that Pedro 3.0.2 still sends stick powers straight to the motors in manual driving (Driving section; checked only in 3.0.1)

**Acceptance checklist** (mentor signs off)

- [ ] The project builds with no warnings in the `biobuzz` package. DecodeBot code is unchanged.
- [ ] No forbidden Java constructs appear in `biobuzz/` outside `helpers/` (see Coding style rules).
- [ ] Driving is field-centric, robot-centric is used only by the safeguard fallback or X, and the pose is handed from auto to teleop.
- [ ] Without an auto pose, TeleOp runs as S1 and refuses assists with a warning. With a known pose, an assist drives to its spot, and any stick takes over in the same loop.
- [ ] Only OpModes read gamepads, through `GamepadInput`. In a match, gamepad 1 only drives and gamepad 2 only runs mechanisms.
- [ ] Every mechanism extends `Mechanism`, never moves an actuator in its constructor, and has a test OpMode. Every state machine follows the four-section layout, has timeouts on its waiting states, and has a test OpMode. Adding a mechanism needs two edits in `Robot`.
- [ ] TeleOp INIT moves nothing (G403). Auto always parks by `PARK_BY_S`. Auto paths that leave our side or enter the HIVE footprint are flagged at INIT.
- [ ] The intake turns on and off from gamepad 2 A and reverses while B is held.
- [ ] Telemetry shows on both the Driver Station and the Dashboard, with the match header line and the per-mechanism and per-state-machine switches. The Dashboard field view shows the robot pose on the BioBuzz field.
- [ ] Every Field Check OpMode runs and writes its log, and `Field Check 13: Summary` shows all results against the home baseline. `Robot Check` ends with READY FOR MATCH.
- [ ] Every OpMode runs with no camera, either camera or both; a camera switched on but unplugged is FAULTED, not a crash. A pose fix is applied only inside the GR14 limits and is logged as `POSE_FIX`.
- [ ] Pulling a motor cable during teleop raises an ALERT, marks that mechanism FAULTED, and does not crash the OpMode.
- [ ] A full teleop run writes a match log with DATA and EVENT rows and an END line. `Log Viewer` summarizes it.
- [ ] Unplugging the Pinpoint while driving switches to robot-centric with a rumble and an ALERT, and Y returns to field-centric.
- [ ] A practice match's Auto and TeleOp logs are joined by `plot_match.py --match <Auto file> --at 2.0`, which shows what happened 2 s into the match, with battery voltage.
- [ ] The loop time averages under 25 ms with logging and telemetry on.
- [ ] HLD, LLD, the design review and every guide in Documentation deliverables exist, and their file and method names match the code.
- [ ] A student new to the code completes `FIRST_CHANGES.md` exercise 1 to 3 without help.

## Revision history

| Version | Date | Changes |
| 2.19 | 2026-12-26 | **GR13:** the webcam's lens numbers move from `teamwebcamcalibrations.xml` to `CameraConfig` (`docs/DESIGN-REVIEW.md`, section 15, C2), so they are tunable in the Dashboard and the Quickstart's file stays unchanged. The webcam is asked for MJPEG pictures. |
| 2.18 | 2026-12-25 | **Autonomous routines** (`docs/DESIGN-REVIEW.md`, section 16). R3: a fourth plain base class, `auto/routines/AutoRoutine.java`. The routine is picked in INIT (gamepad 1 D-pad up/down) and has its own start: `AutoConfig.ROUTINE` replaces `AutoConfig.START`. Four routines: launch 4 + park; park only; launch, GARDEN collect, launch; far wall launch after a TIP. Walls are named from our side: near, far, alliance. GR9 reworded. Start places renamed `NEAR_WALL_START`, `ALLIANCE_WALL_START`. |
| 2.17 | 2026-12-07 | The camera pose fix as built (`docs/DESIGN-REVIEW.md`, section 15, "As built"). **GR14:** the fix lives in `drive/CameraPoseFix.java`, called by `Robot.update()` after the drive; also needs the Pinpoint `READY`; at most every `FIX_EVERY_MS`; corrections under `FIX_MIN_JUMP_IN` skipped; a webcam with no pictures for `WEBCAM_NO_PICTURE_MS` is FAULTED. |
| 2.16 | 2026-12-07 | **Two cameras, each optional** (`docs/DESIGN-REVIEW.md`, section 15; replaces section 12, V1 and V2). **GR13:** a USB webcam is the HIVE camera (the team's Arducam OV9281, named generically so another webcam fits) and reads the CELL tag clusters with `VisionPortal`; the HuskyLens becomes the object camera (`ObjectCamera`), in colour recognition for red NECTAR, blue NECTAR and POLLEN, answers only at first. Each has its own switch in `HardwareNames`, and a missing one is FAULTED, not a crash. **GR14 (new): camera pose fix**, x/y only, only inside its limits, logged. Field Check 12 has a part for each camera. Open items: camera hardware facts and measured CELL positions. Robot configuration: `hiveCamera` becomes a Webcam, the HuskyLens is renamed `objectCamera`. The code follows (section 15, implementation order). |
| --- | --- | --- |
| 2.15 | 2026-11-16 | The real robot: the goBILDA StarterBot with mecanum wheels, mapped to the design (`docs/DESIGN-REVIEW.md`, section 14). **Feeder:** a windmill on a continuous servo that runs while the flywheel is at speed (`LauncherConfig.MIN_FEED_RPM`) for `FEED_TOTAL_MS` in total; `robot.shooter.launch(4)` becomes `robot.shooter.launch()` (GR7, gamepad 2 right trigger, Auto). **The shooter never runs the intake.** **Intake:** the roller plus 2 continuous side-wheel servos. **Odometry:** Pinpoint + 2 pods being added; the design is unchanged. **Device names:** goBILDA's. Launcher starting numbers from goBILDA (2680 RPM, PIDF 40 / 0 / 0 / 12.5). GR12: 6 motors and 3 servos. Open items updated (ports, launch direction, NECTAR fit, intake during launch). The code follows in the next commits (section 14, implementation order). |
| 2.14 | 2026-10-26 | The CELL AprilTag numbers from Competition Manual TU06, section 9.9 (GR13): red CELL opposite the audience 30–33, red audience side 34–37, blue audience side 38–41, blue opposite the audience 42–45. Our CELL A / B names map onto them through the half-turn BLUE rule (BLUE CELL A is opposite the audience). `CameraConfig` holds them (`final`) and says which tag to train as each learned ID; Test: Camera names the CELL of the tag in view; `CAMERA_GUIDE.md` training uses the numbers. |
| 2.13 | 2026-10-26 | Easier to start, docs and comments only. A "Start here" reading order at the top of the student guide (README sections 1–4, `GETTING_STARTED`, `FIRST_CHANGES`, `CONTROLS`); "Start here: the first numbers" in `TUNING.md` (8 rows, in order); HLD, LLD, Requirements, Design Review and Updating Pedro marked **For mentors**; `HealthConfig` and `LogConfig` moved to the mentor zone. `FieldCheckConfig` stays in the student zone (the drive team sets `FIELD_NAME` at each event). `MATCH_DAY.md` and the Field Check table updated for the v2.12 Field Check 12. |
| 2.12 | 2026-10-26 | Simpler, for the rookie team. **One camera (GR13):** BIOBUZZ has AprilTags only under the CELLS, so the HuskyLens looking up is the only camera; the Logitech webcam (`FrontCamera`, its AprilTag and colour processors, its `CameraConfig` values, `WEBCAM_FRONT`) is removed. Field Check 12 now checks that the HuskyLens sees the upward CELL's tag from the launch spot; Test: Camera shows the HuskyLens only. **One Auto plan:** leave, launch 4, park; `LAUNCH_COLLECT_PARK`, `enum Routine`, the GARDEN path and places and `COLLECT_TIMEOUT_MS` are removed (a future improvement). **Fewer telemetry lines at first:** `INTAKE`, `FEEDER`, `CAMERAS` and `HISTORY` off; drive, launcher and launch on. |
| 2.11 | 2026-10-26 | One launch speed (GR7): `LauncherConfig.LAUNCH_RPM`, tuned from our launch spot, replaces the speed-by-distance table, which was too much for the rookie team to tune first. `Launcher.spinUp()` replaces `spinUpFor(distance)`; `LaunchStateMachine` no longer uses Drive; Test: Launcher and Test: Launch tune the one speed. The table is a future improvement (LLD section 14). |
| 2.10 | 2026-10-24 | Quickstart merged to `9dc8978` (Pedro 3.0.2, Foresight tuner safety fixes; `UPSTREAM.md`). Drive tuning follows the team's Pedro tuning kit. New sections in Base project and repository: **Branches and releases** (`master` = students' version, `biobuzz-dev` = mentor work, tagged releases `v0.1`, `v0.1.1`) and **What goes into the APK**. Front page `.github/README.md`. New guide `NEW_ROBOT_CHECKLIST.md`. Future improvements: hide test OpModes with one switch, a build check on pull requests, a version line at INIT. New open items: team number and name, student access, robot tests after the Pedro merge. |
| 2.9 | 2026-10-23 | `drive/Assists.java` renamed `drive/DriveToSpot.java`, so the name says what it does: `robot.driveToSpot.launchSpot()`, `robot.driveToSpot.loadingZone()`. "Set pose here" does not drive, so it moved to `robot.drive.setPoseAtResetCorner()`. The EVENT names (`ASSIST:<name>`) are unchanged. Hiding the test OpModes with one switch added to Future improvements. New guide `docs/NEW_ROBOT_CHECKLIST.md`. Drive tuning follows the team's Pedro tuning kit (separate repository). **R3:** every `if` / `else` and every method has `{ }` with the body on its own lines, even for one line (all team code reformatted; the Quickstart's `pedro/` is left as it came). |
| 2.8 | 2026-10-23 | Subsystems (step 10). `Robot` was the hardest file to read: it held every mechanism, every state machine and a method for every action. Now OpModes call three subsystems, `robot.intake`, `robot.shooter`, `robot.vision` (new `subsystems/`: `Subsystem` base class, `IntakeSubsystem`, `ShooterSubsystem`, `VisionSubsystem`), and `robot.driveToSpot` (new `drive/DriveToSpot.java`, the S2 buttons). A subsystem owns its mechanisms and the state machines that use them and has no states, so the v2.0 objection to subsystems (one state-machine brain per mechanism) does not return; the Mediator rule now lives inside each subsystem. State machines extend a new `StateMachine` base class. **R3 amended:** two more plain team base classes (`Subsystem`, `StateMachine`) and a `List` inside `Subsystem.java` are allowed; interfaces and team generics stay forbidden. `robot.markHiveTipped()` removed (OpModes call `MatchInfo.markHiveTipped()`). `TemplateSubsystem` added. Match-log columns are grouped by subsystem (read by name, so tools are unchanged). |
| 2.7 | 2026-10-22 | Steps 5–9 built. Step 5: Robot Check, Test: Parts, Log Viewer (`LogSummary`), templates (+ `TemplateConfig`). Step 8: Intake, Feeder (a servo, first guess), Launcher (speed table as Dashboard arrays), HiveCamera, FrontCamera (mentor zone: SDK 12 `AprilTagSingleDetection`), `LaunchStateMachine` (spin-up timeout is an urgent ALERT), aim button (`ManualDrive.headingLock`), gamepad 2 map, `GamepadInput.wasXReleased()`, a `Mechanism.isTelemetryOn()` hook for the per-mechanism switches, the game header line. Step 7: `BioBuzzAuto`, `AutoConfig` (`enum Routine`, `enum Start`), a `DRIVE_TO_LAUNCH` step before `LAUNCH_AGAIN`, INIT path checks. Step 6: Field Checks 01–13 (`FieldCheckHelper`, `FieldCheckConfig`); hand-push checks read the localizer only, because an idle Pedro follower brakes; Field Check 12 compares the tag range. Step 9: guides, `TROUBLESHOOTING.md`, `UPSTREAM.md`, `tools/plot_match.py`. |
| 2.6 | 2026-10-19 | Step 4 kept to the core: `MatchLogger` (CSV, no background thread: buffered writes from the loop, saved every `LogConfig.FLUSH_S`; newest 100 files kept), `MatchClock` (owned by Robot), `Alerts` (newest ALERT on screen, EVENT row, urgent rumble), and `HealthMonitor` with loop time, low battery, Pinpoint not READY and heading jump (`LoopMonitor` merged into it). Snap-to-90°, gyro recalibrate and INIT drift checks, gamepad-disconnect, pose-jump and stall detection, LED colours, the config snapshot and dropped-row counting moved to Future improvements. EVENT types simplified to `CHANGE`, `WARN`, `ALERT`, `PINPOINT`, `ASSIST`, `MARK`. |
| 2.5 | 2026-10-19 | No INIT menu: `InitMenu` removed. Only the alliance is picked at the field (gamepad 1 D-pad left/right in INIT, Auto and TeleOp). Auto's routine, start position and start delay are decided before the match and set in `AutoConfig`; the Field Check field name in `FieldCheckConfig`; logging on/off in `LogConfig`. |
| 2.4 | 2026-10-19 | Removed the Match type, Match number and Battery label rows from the INIT menu and `MatchInfo` (only Alliance is picked). Match logs are named by start time, OpMode and alliance; an Auto file and the TeleOp file that starts within 180 s after it are one match. Battery voltage is still measured and logged. |
| 2.3 | 2026-10-19 | Review round 3. No Storage sensing on the robot: the Storage mechanism (counting, colour) becomes a future improvement; a separate `Feeder` mechanism pushes balls into the launcher. `CollectStateMachine` removed: the intake is manual (A on/off, B hold reverse). G407 is met by the hopper holding 4; G408 is the drive team's job. `Element` removed; the front camera uses plain questions. Launcher speed by distance only. The diagrams show that Robot updates every mechanism directly, and why. |
| 2.2 | 2026-10-19 | Review round 2. The code's owners are rookie 7th graders with no Java: student zone and mentor zone, plainer rules. Pedro Pathing, the FTC SDK and FTC Dashboard shown as off-the-shelf libraries. Mechanisms listed by name and walked with a "for each" loop (no index numbers). State machines use `isBusy()`. `game/` removed: `FieldPaths` moves to `drive/`, `Element` to `mechanisms/`, the HIVE state into `MatchInfo`. No launch zones: launch from anywhere; routines `LAUNCH_PARK` and `LAUNCH_COLLECT_PARK`; one favourite `LAUNCH_SPOT`. Poses written for RED, the default alliance; BLUE is turned. |
| 2.1 | 2026-10-19 | Team decisions from the design review: Q1–Q4, Q6–Q8 and Q10 agreed as recommended; Q5 (Storage sensing) deferred; Q9 changed to two cameras: a HuskyLens HIVE camera (CELL tags) and a Logitech USB webcam as the front camera (field AprilTags, POLLEN, NECTAR, through `VisionPortal`). RED poses via `mirrorX(72).mirrorY(72)`. |
| 2.0 | 2026-10-19 | New architecture, and the BIOBUZZ game. Mechanisms are operation classes (no states) that extend one plain base class, `Mechanism` (Template Method; R3 amended); tasks that take time are standalone state machines in `statemachines/`; `parts/` and `subsystems/` are replaced by `drive/`, `mechanisms/`, `statemachines/` and `game/` (R10 amended). `Drive` has no states. Robot is the one menu of robot actions and cancels state machines that share a mechanism (Mediator). Driving grows in three stages (S1 manual, S2 assisted with fixed-path buttons, S3 autonomous); with no auto pose TeleOp runs as S1. New Game requirements section (GR1–GR13) from the Competition Manual TU05, including rotational symmetry for RED. Vision is a HuskyLens. Design patterns are named. HLD, LLD and DESIGN-REVIEW drafted. |
| 1.4 | 2026-10-19 | Removed `HardwareLookup`: parts call `hardwareMap.get(...)` directly with `HardwareNames` constants, and a missing device stops at INIT with the SDK's message. `HardwareNames` records each device's hub and port (Control Hub and Expansion Hub). Bulk reads are off and moved to a new LLD section, Future improvements. Removed slow mode (gamepad 1 left trigger is free) and the stick speed multipliers: sticks drive at full scale after the deadzone. Speed limits come from Pedro's `ForesightConfig` (paths and holding only). |
| 1.3 | 2026-10-18 | Renamed the file to `BioBuzz-Requirements.md`; the version lives in the document only. `Constants.java` and `Tuning.java` stay as Quickstart stubs until tuning, then get a one-time structural fill-in recorded in `UPSTREAM.md`; `Constants` imports `HardwareNames`. Only OpModes read gamepads (through `GamepadInput`). One INIT menu (`InitMenu`, D-pad rows) replaces the separate INIT buttons. Field drawing goes through `helpers/FieldDrawing.java` with a BioBuzz field image asset. Field Check 07 carries its own copy of Pedro's deceleration method. Added `LogSummary`, `GamepadInput` held reads, the field-centric wording fix, and the LLD's Known implementation challenges (Pinpoint access first). |
| 1.2 | 2026-10-18 | Added R11 and R12 and a new section, Base project and repository. The base is the Pedro Pathing Quickstart for Pedro 3.x, in a new `biobuzz` repository that stays up to date with the public Quickstart. Quickstart files are never moved, and team code goes in `teamcode/biobuzz/` next to `teamcode/pedro/`. Updated the code layout, testing and tuning, deliverables and acceptance sections to match. |
| 1.1 | 2026-10-18 | Confirmed the change to R1: field-centric is the normal mode, and robot-centric is a safeguard fallback or a manual switch on gamepad 1 X. Added the table of contents and this revision history. |
| 1.0 | 2026-10-18 | First version: the confirmed requirements, coding style, code layout, architecture, driving, operator controls, autonomous, telemetry, troubleshooting (sections A to G), testing, documentation deliverables, open items and acceptance. |
