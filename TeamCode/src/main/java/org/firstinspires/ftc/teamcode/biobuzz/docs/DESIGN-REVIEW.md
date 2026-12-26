# BioBuzz Software – Design Review

> **For mentors.** Students: you do not need this file to get started. Begin with the
> student guide, `biobuzz/README.md` ("Start here").

Oct 19, 2026 (updated Dec 7, 2026) · started as the mentor review before any code changes; later sections record decisions made while building

This review compares three things: the requirements (v1.4), the new design the team agreed on in discussion, and the BIOBUZZ Competition Manual (TU05). It lists every conflict, misalignment and gap found, with the fix applied in Requirements v2.0, `HLD.md` and `LLD.md`, and the questions that only the team can answer.

**How to read it.** Section 1 is the design in one page, as it stands now (Requirements v2.3). Section 2 lists problems inside the old requirements. Section 3 lists what the game adds. Section 4 lists the design patterns used. Section 5 lists the questions and the team's answers. Sections 6 and 7 list the changes from the second and third review rounds; where a fix in sections 2–3 names `game/`, BLUE poses or NEAR/FAR, sections 6 and 7 replace it. (Sections 1–7 were written before the code changed; section 8 lists what was found while building it; section 9 records the change to subsystems in v2.8, which replaces the Robot "menu" described in sections 1 and 4; section 11 replaces the speed-by-distance table with one launch speed; section 12 keeps one camera and one Auto plan; section 13 adds the "Start here" path; section 14 maps the real robot, the goBILDA StarterBot, and replaces the positional feeder servo and `launch(4)` described in earlier sections; section 15 brings back a second camera and adds the camera pose fix, replacing section 12's V1 and V2.)

---

## 1. The agreed design in one page

```
OpModes        TeleOp: buttons -> Robot methods     Auto: list of steps -> Robot methods
   |           (S1 manual, S2 assisted)             (S3 autonomous)
   v
Robot          the robot's "menu": one method per action. Builds everything.
   |           update(): 1. state machines  2. mechanisms  3. Drive (Pedro)  4. always-on rules
   v
statemachines/ tasks that take time and use several mechanisms (Launch). Standalone classes.
   |
   v
drive/         Drive (sticks, paths, pose) + FieldPaths (every path)      -> Pedro Pathing (off the shelf)
mechanisms/    Intake, Feeder, Launcher, HiveCamera, FrontCamera: operations only, no states.
               Robot updates every mechanism once per loop; state machines only command them.
               Every mechanism extends one plain base class, Mechanism.     -> FTC SDK (off the shelf)
```

Owners: rookie 7th graders with no Java. Student zone: configurations, mechanisms, state machines, TeleOp, Auto, `FieldPaths`, Robot's marked spots, tests. Mentor zone: `Mechanism`, `Drive`, helpers, Field Checks, `pedro/`.

**Where does my code go?**

| If it... | It goes in |
| --- | --- |
| happens when a button is pressed | `teleop/BioBuzzTeleOp.java` |
| moves or reads one device group | that mechanism's class in `mechanisms/` |
| takes several steps over time, or needs two mechanisms together | a class in `statemachines/`, started through a `Robot` method |
| must always happen, in every OpMode | `Robot.update()` |
| is a place or a path on the field | `configurations/FieldConfig.java` (poses, RED side) and `drive/FieldPaths.java` (paths) |
| is a number someone will tune | a `*Config` class in `configurations/` |

**The three stages of driving.** The layers below the OpMode are the same in every stage.

| Stage | Who drives | Where |
| --- | --- | --- |
| S1 Manual | Driver only | TeleOp, sticks only |
| S2 Assisted | Driver, plus a few buttons that drive a short fixed path (to our favourite launch spot, to the LOADING ZONE). Any stick takes the robot back at once | Same TeleOp |
| S3 Autonomous | Robot only | `auto/BioBuzzAuto.java` step list |

Build order: S1 (exists) → S3 (autonomous, proves paths and pose) → S2 (reuses S3's paths).

---

## 2. Problems in Requirements v1.4

### 2.1 Conflicts with the agreed design

| # | v1.4 says | Problem | Fixed in v2.0 by |
| --- | --- | --- | --- |
| C1 | Four layers: parts (hardware) + subsystems (state machine "brains"), one brain per mechanism | Most mechanisms have no states (an intake is on, off or reversed). States belong to **tasks** that take time and often use several mechanisms (launching uses Storage + Launcher). One-brain-per-mechanism forced fake states and scattered one task over several files and Robot "links" | Mechanisms are operation classes; tasks are state machines in `statemachines/` |
| C2 | `Drive` has three states (`DRIVER_CONTROL`, `FOLLOWING_PATH`, `HOLDING`) | These are "who is driving", which the OpMode already knows. Pedro already switches FOLLOW / HOLD / MANUAL itself | `Drive` is an operation class: `driveWithSticks`, `followPath`, `isDrivingItself`, `holdHere` |
| C3 | `Robot` "links" subsystems; `Robot.isBusy()` is true if any subsystem is busy | Links were hidden cross-talk. `isBusy()` mixes unrelated jobs, so an auto step could wait on the wrong thing | Links become state machines. Robot's start methods cancel any state machine that shares a mechanism (Mediator). Auto steps check the one thing they started |
| C4 | R3: no abstract base classes; `OpMode` is the only superclass | The team chose one plain base class, `Mechanism`, so adding a mechanism is 2 edits in Robot instead of ~6 | R3 amended: exactly one team base class, `Mechanism`, one level deep, not abstract |
| C5 | R3: `try`/`catch` only in `helpers/`. Troubleshooting: "after PLAY nothing MUST throw" | Mechanisms call the SDK directly, so an SDK exception would crash the OpMode, and nothing outside helpers may catch it | The one `try`/`catch` outside helpers is in `Mechanism.runUpdate()`: an exception marks that mechanism FAULTED and the rest keep running |
| C6 | R3: `enum` for state lists only | Auto also needs `enum Step` and `enum Routine` | `enum` allowed for fixed lists: states, steps, routines |
| C7 | R10: layout MUST follow DecodeBot | The new layout differs (`mechanisms/`, `statemachines/`, `drive/`, `game/`) | R10 amended: this document defines the layout; DecodeBot is the style reference where it is silent |
| C8 | Device disconnected → "that subsystem goes to a FAULT state" | Mechanisms no longer have states | `Mechanism` has a FAULTED flag with a reason; Robot skips a faulted mechanism and raises an ALERT |
| C9 | Vision: `subsystems/Vision.java` reads AprilTags and corrects the pose | The team uses a **HuskyLens**. It returns 2D boxes (x, y, width, height) with IDs it learned itself, not AprilTag IDs and not a 3D pose. It runs one algorithm at a time and is read over I2C (a few ms per read) | `mechanisms/Camera.java` answers questions (is a tag in view, its bearing and size). Pose fixes are optional and conservative. See section 3 |
| C10 | "Pedro's API appears only in `auto/AutoPaths.java`" | TeleOp assists need paths too, and they start from wherever the robot is | `game/FieldPaths.java` builds every path (auto and assists). Pedro's API appears only there and in `drive/Drive.java` |
| C11 | "Each subsystem MUST have `Robot.buildX(hardwareMap)`" | Mechanisms build themselves: `new Intake(hardwareMap)`. A test OpMode builds just the one it tests | `buildX` methods removed |
| C12 | "Every button calls one subsystem command" | Gamepad 2 buttons could start a state machine and a mechanism verb that fight over the same motor | Every gamepad-2 button calls one `Robot` method. Robot cancels the state machine that owns that mechanism before a manual command |
| C13 | Helpers raise ALERTs "as a gamepad rumble" | Only OpModes may touch gamepads (rule from v1.3), so a helper cannot rumble | Robot keeps the newest urgent ALERT. The OpMode asks `robot.hasNewUrgentAlert()` and rumbles |

### 2.2 Misalignments inside v1.4 (or between v1.4 and the code)

| # | Where | Problem | Fix |
| --- | --- | --- | --- |
| M1 | Driving: default alliance is `AutoConfig.ALLIANCE_RED` | `MatchInfo` defaults to BLUE, and the INIT menu is now the only alliance choice | Default is `MatchInfo.alliance`, BLUE until chosen. `AutoConfig.ALLIANCE_RED` removed |
| M2 | Driving: with no auto pose, TeleOp "uses the alliance's default start pose" | The code starts at (0, 0, driver heading), and a guessed x/y would send assist paths to the wrong place | No auto pose → TeleOp starts as **S1**: field-centric works (it needs the heading only), and assist buttons are refused until the pose is known. See question Q1 |
| M3 | Autonomous: `setStartingPose(...)` in `init()` | Alliance and start position are chosen in `init_loop()`, after `init()` | The start pose is set in `start()`, from the menu choices |
| M4 | Autonomous: RED poses are mirrored (`mirrorX` or `mirrorY`) | The BIOBUZZ field is **rotationally symmetric**: red's GARDEN, LOADING ZONE, FLOWERS and CELLS are blue's turned 180° about the field centre. A single mirror would put red paths in the wrong places | RED = BLUE rotated 180° about (72, 72): both reflections chained, `mirrorX(72.0).mirrorY(72.0)` (agreed, Q7) |
| M5 | `DriveConfig.BLUE_DRIVER_HEADING_DEG = 0`, `RED = 180` | With our field frame (image as drawn, origin bottom-left, red ALLIANCE AREA on the left wall), red drivers face +x (0°) and blue drivers face −x (180°): the values look swapped | Still TODO, now with the frame written down. Confirm on the field (Q8) |
| M6 | Field image | Committed at `TeamCode/src/assets/images/field-biobuzz.png`. The Dashboard serves only `TeamCode/src/main/assets/images/` | **Done:** moved to `TeamCode/src/main/assets/images/field-biobuzz.png` |
| M7 | Telemetry header shows "match time left" | Nothing in the design keeps match time | New `helpers/MatchClock.java` (also needed for game timing, section 3) |
| M8 | Field Check 01: "a missing device names the part" | Plain `hardwareMap.get` crashes on the first missing device | Field Check 01 and Robot Check try each name in `HardwareNames.ALL_DEVICES` (a fixed array) with `hardwareMap.tryGet` and list every missing one |
| M9 | Robot Check step 4 spins each drive motor | Pedro owns the drive motors | Robot Check gets the four motors from `hardwareMap` itself and does not build the follower |
| M10 | Log columns `<subsystem>_state` | No subsystems any more | `<statemachine>_state` plus each mechanism's `addLogData()` values and fault flag |
| M11 | Gamepad disconnected → "drive powers set to zero" | In S2 a path may be running | Also `drive.stopDrivingItself()` |
| M12 | Purpose: "game details are not known yet" | The manual is now available | Game section added, with the remaining unknowns as TODO and questions |

### 2.3 A requirement conflict to keep in mind (no change needed)

**R2 (gamepad 1 drives, gamepad 2 runs mechanisms) vs. a combined "drive to the spot and launch" button.** A single button that both drives and launches would break R2 whichever gamepad has it. Rule in v2.0: no button may command both driving and mechanisms. The driver drives to the spot (gamepad 1), and the operator launches (gamepad 2).

---

## 3. What the BIOBUZZ game adds (gaps found)

Points from Table 10-2: LEAVE 3 (auto), PARK 5 (auto and teleop), HIVE TIP 20 (auto and teleop), element left in an upward CELL 2, FLOWER points (last 60 s), GARDEN 1. RP: SWARM (LEAVE + PARK ≥ 16 per alliance), POLLINATOR 1 and 2 (4 and 7 TIPS).

| # | Game fact (manual) | What the software must do | Where |
| --- | --- | --- | --- |
| G1 | AUTO 30 s, then an 8 s transition, then TELEOP 2:00. LEAVE and PARK are scored at the end of AUTO; PARK again at the end of the MATCH (10.4, 10.5) | `MatchClock` gives time left. Auto has a **park-by** guard: whatever step it is on, it goes to PARK at `AutoConfig.PARK_BY_S`. TeleOp rumbles at 0:20 left ("park") | Auto, TeleOp, `MatchClock` |
| G2 | Robots must be motionless after INIT completes (G304.H) and during the transition (G403): "if INIT causes the ROBOT to move or twitch, wait until TELEOP begins before pressing INIT" | Mechanism constructors never move anything. Only Auto INIT may move actuators (`robot.holdPreloads()`, to grip the 4 POLLEN), and only at the start of INIT. TeleOp INIT never commands an actuator; the first command is in `start()` | `Mechanism` rule, Auto, TeleOp |
| G3 | A robot may CONTROL at most 4 elements (G407); 5 or more held repeatedly is likely STRATEGIC | Storage counts what it holds. `CollectStateMachine` stops the intake at 4. If a 5th is seen, the intake reverses briefly, with an ALERT and a rumble | Storage, `CollectStateMachine`, `StorageConfig.MAX_HELD = 4` |
| G4 | A robot may not CONTROL opponent NECTAR (G408), even with an auto-discard sorter if repeated | An element's colour is checked at the intake. Opponent NECTAR (red vs blue, from `MatchInfo`) is pushed straight back out (reverse `REJECT_MS`) and logged | Storage colour sensor, `CollectStateMachine` |
| G5 | Each TIP flips the HIVE: the other CELL faces up (9.6, 10.5.1). Launching into the downward CELL during a tip may spoil the TIP | Software must know **which CELL is up**: the launch spot and aim depend on it. `game/HiveState` starts from the setup position, flips on each TIP, and pauses launching for `LauncherConfig.TIP_PAUSE_MS` after a TIP | `HiveState`, `LaunchStateMachine`, operator button (Q2) |
| G6 | POLLEN is 2.8 in, NECTAR 3.6 in (9.8) | The launcher speed depends on the element type and the distance to the upward CELL | `LauncherConfig` speed tables (fixed arrays), `Launcher.setTargetFor(type, distance)` |
| G7 | During AUTO each alliance stays on its own side: columns A–C red, D–F blue (G402) | Every auto path is checked at INIT against the alliance's half of the field; a path that crosses shows a red warning on the INIT screen | `FieldPaths.isOnOwnSide(...)` |
| G8 | Robots may not catch elements falling from a tipped HIVE (G409), or touch the HIVE (G417) | Paths keep out of the HIVE footprint (49.5 × 39 in at the centre) plus a margin | `FieldConfig.HIVE_KEEP_OUT_IN`; paths checked when built |
| G9 | Start: touching the wall, own side, not in the LOADING ZONE, touching 4 POLLEN (G304) | Start positions are a fixed list in `FieldConfig`, picked in the INIT menu | `FieldConfig`, `InitMenu` Start row |
| G10 | AprilTags are only on the **bottom** of each CELL, facing down (9.9). Tags 38–41 are the blue audience-side CELL; the other IDs are hard to read in our copy of the manual | The HuskyLens must face upward toward the HIVE. Because it learns its own IDs, it must be trained once per tag (a procedure in `CAMERA_GUIDE.md`). The first use is "which CELL is up, and how far left or right is it"; a pose fix comes later, if at all | `Camera`, `CameraConfig`, Q2, Q9. **Update Oct 26 (manual TU06):** all four lists now read: red CELL opposite the audience 30–33, red CELL audience side 34–37, blue CELL audience side 38–41, blue CELL opposite the audience 42–45 (`CameraConfig`, `CAMERA_GUIDE.md`) |
| G11 | 8 motors and 8 servos at most (R503); Control Hub plus at most one Expansion Hub (R701) | `HardwareNames` keeps a motor and servo count in its header. The drive uses 4 motors, leaving 4 | `HardwareNames` |
| G12 | NECTAR enters the field only after a TIP of your HIVE, or with 60 s left (G426). The FLOWER opens with 60 s left (G410) | Rumble both gamepads at 1:00 left. The human player must know when NECTAR can be entered: the header shows `NECTAR: +n` (one per TIP, from `HiveState`) | `MatchClock`, `HiveState`, TeleOp |
| G13 | FLOWER scoring (Bottom NECTAR Bonus 5, owned FLOWER 2 per element) needs NECTAR placed into a 4 in opening 21.5 in high | The planned robot has no FLOWER placer, so these points are not planned. Recorded as a strategy gap, not a software one | Q3 |
| G14 | SWARM RP needs LEAVE + PARK ≥ 16 per alliance | Auto always ends with PARK (guard G1). TeleOp has a one-button assist to the LOADING ZONE (S2) | Auto, TeleOp |
| G15 | 4 FLOWERS hold POLLEN that can be pulled from a Retrieval Opening at the bottom (9.7), and each GARDEN holds 4 POLLEN in a line | Collect positions for auto (own GARDEN, own-side FLOWERS) are poses in `FieldConfig` | `FieldConfig`, Auto |

---

## 4. Design patterns used (and not used)

Each pattern below is a standard one. The HLD names it where it is used, so students learn the real names.

| Pattern | Where | Why it helps students |
| --- | --- | --- |
| **Layered architecture** | OpMode → Robot → state machines → mechanisms/Drive | A bug can only be in one layer; each layer only calls the one below |
| **Game Loop + Update Method** | Every OpMode's `loop()` calls `robot.update()` once; every mechanism and state machine has `update()` | Nothing waits or sleeps; everything moves one small step per loop |
| **Facade** | `Robot` (one menu of robot actions); `Drive` (simple verbs over Pedro's follower) | OpModes never need to know how many parts are behind an action |
| **Adapter** (wrapper) | Each mechanism wraps SDK devices with game verbs (`intake.collect()`); `HiveCamera` wraps the HuskyLens, `FrontCamera` the webcam's `VisionPortal`; `GamepadInput` wraps `Gamepad` and adds edge detection | Game words in OpModes, device details in one file |
| **Template Method** | `Mechanism.runUpdate()` (fixed: skip if faulted, catch errors) calls the hook `update()` that each mechanism overrides; the same for `stop()`, `addTelemetry()`, `addLogData()` | Students write only the hooks; safety is built in once |
| **State pattern (enum + switch form)** | Each class in `statemachines/` and Auto's step list | The classic "class per state" State pattern is replaced by its simplest form, an `enum` and a `switch`, because R3 forbids interfaces |
| **Mediator** | `Robot.startLaunching()` cancels `CollectStateMachine` first, because both use Storage | State machines never call each other; the one place that knows about conflicts is Robot |
| **Dependency injection** (constructor injection) + **Composition root** | Robot builds the mechanisms, then passes them into each state machine's constructor | A state machine can be tested with just the mechanisms it needs; nothing finds its own dependencies |
| **Factory method** | `FieldPaths.lineTo(from, to)`, `FieldPaths.curveToLoadingZone(from, ...)` | One place builds paths; TeleOp and Auto get the same spot |
| **Monostate / shared static state** | `MatchInfo`, `PoseMemory` (static fields that survive from Auto to TeleOp) | Used only where the SDK gives no other way to pass data between OpModes; named as a known risk |

**Not used, on purpose:** the Command pattern and command schedulers (FTCLib, NextFTC), because they need lambdas and interfaces and hide the flow (R3); Observer/event buses, because direct calls are easier to trace; Strategy with interfaces, because auto routines are an `enum` plus a `switch`.

---

## 5. Questions for the team

Team decisions were entered in the shared review doc on Oct 19, 2026 and applied in Requirements v2.1.

| # | Question | Recommendation | Team decision |
| --- | --- | --- | --- |
| Q1 | "Always start with S1": did you mean (a) with no auto pose, TeleOp starts as S1 and assists are refused until the pose is known, or (b) TeleOp always starts as S1, even after Auto, and assists are turned on some other way? | (a), written that way in v2.0 | Agreed: (a) |
| Q2 | Which CELL is up: how should the robot know? (a) the operator presses a button at each TIP, (b) the HuskyLens, (c) both | (a) first: simple and reliable. The camera can confirm later. Written as (a) with the camera as optional | Agreed: (a) |
| Q3 | FLOWER scoring (Bottom NECTAR Bonus, owned FLOWER) is not possible without a placer. Should the software plan for it at all? | No, for now. Leave a TODO | Agreed: not planned |
| Q4 | Without a camera pose fix, the only way to recover x/y in TeleOp is a "set pose here" button pressed with the robot backed into a known corner (for example the LOADING ZONE corner). Add it? | Yes: one gamepad-1 button and one `FieldConfig` pose | Agreed |
| Q5 | Storage sensing: which sensors count the elements held and read their colour (one colour sensor at the intake mouth, a distance sensor per slot, …)? | Needed before Storage can be designed; TODO in the LLD | **Deferred:** "this will come later once the design is evolved" |
| Q6 | Confirm: no button may command both driving and mechanisms (section 2.3) | Yes | Agreed: gamepad 1 for drive, gamepad 2 for operator |
| Q7 | Confirm the field is rotationally symmetric (red = blue turned 180° about the centre), from Figure 9-2 or the CAD | Our field image shows rotation, not a mirror | Agreed: chain both reflections, `mirrorX(72.0).mirrorY(72.0)` |
| Q8 | Confirm the field frame: the field image as drawn, origin at the bottom-left corner (red GARDEN corner), x to the right, y up, audience at the bottom. Then red drivers face 0° and blue drivers face 180° | Yes | Agreed |
| Q9 | HuskyLens: one unit looking up at the HIVE (tags), or also one looking forward for element colour? It runs one algorithm at a time | One, looking up, tag mode only | **Changed:** add a 2nd camera for field AprilTags, POLLEN and NECTAR; it is a Logitech USB webcam |
| Q10 | Which auto routines for the first event? For example "near: launch 4, collect GARDEN, launch, park" and "far: launch 4, park" | Start with these two | Agreed |

**Follow-up from Q9.** A second HuskyLens would have shared the first one's fixed I2C address and had to switch between tag and colour mode. The team chose a Logitech USB webcam instead: the SDK's `VisionPortal` runs AprilTag and colour processing at the same time, with real AprilTag IDs and a tag pose. Its cost is Control Hub CPU, so the loop time is measured with the webcam streaming.

---

## 6. Review round 2 (Oct 19, 2026)

| # | Team input | Change in v2.2 |
| --- | --- | --- |
| R2-1 | Show Pedro Pathing in the design diagram as off-the-shelf | Diagrams in the HLD, Requirements and the shared review doc show Pedro Pathing, the FTC SDK and FTC Dashboard as libraries we use as they come; only `Drive` and `FieldPaths` call Pedro |
| R2-2 | Key-value pairs instead of an array, so students don't remember index numbers | The list stays, but it is written by name (`{ intake, storage, launcher, ... }`) and walked with a "for each" loop, so no index numbers appear anywhere; mechanisms are always used by their field name. A `Map<String, Mechanism>` was considered: it adds generics and string keys that fail only while the robot runs, and Robot never needs to look one up. R3 now allows "for each" loops |
| R2-3 | Standardize on `isBusy` | State machines use `isBusy()` (Robot's `isCollecting()` / `isLaunching()` call it) |
| R2-4 | Remove `game/` if it adds little | Removed: `FieldPaths` moved to `drive/`, `Element` to `mechanisms/`, the HIVE state (`HiveState`) folded into `MatchInfo` with the other match facts |
| R2-5 | Rookie 7th graders with no Java will own the code | Requirements Audience and R3 rewritten around them; student zone and mentor zone, named in each file's first line; plain-English names; the HLD rewritten in simpler words with the patterns moved to a "for mentors" section; a student-level Intake sketch in the LLD |
| R2-6 | No near or far zones: launch from anywhere | Routines renamed `LAUNCH_PARK` and `LAUNCH_COLLECT_PARK`; Auto launches its preloads right after LEAVE; one favourite `LAUNCH_SPOT` (was one per CELL) for the assist; the launcher speed follows the distance to the upward CELL |
| R2-7 | Default poses for RED | All poses are written for RED, the default alliance (`MatchInfo` starts as RED); BLUE poses are turned 180° by `FieldPaths.forAlliance` |

---

## 7. Review round 3 (Oct 19, 2026)

| # | Team input | Change in v2.3 |
| --- | --- | --- |
| R3-1 | What is `Element.java` for? Rename to `GameElement` if really needed | Not needed: it told the launcher which ball was next and spotted opponent NECTAR, and both need Storage sensors we don't have. Removed; the front camera uses plain questions (`seesPollen()`, `seesRedNectar()`, `seesBlueNectar()`) |
| R3-2 | Should Robot call the mechanisms' `update()` when state machines sit between them in the diagram? | Yes. A layer may call any layer below it. Every mechanism needs its `update()` once per loop even when no state machine uses it (cameras, launcher speed), and a shared mechanism must be updated exactly once. State machines only command mechanisms. The diagrams now show the Robot → mechanisms arrow and say why |
| R3-3 | No sensors to count balls: keep Storage for the future | No Storage mechanism now (future improvement, with `CollectStateMachine`). A separate `Feeder` mechanism pushes balls into the launcher. The intake is manual (gamepad 2 A on/off, B hold reverse). G407 is met by the hopper holding 4; G408 is the drive team's job. `LaunchStateMachine` feeds `count` times; launcher speed by distance only |

---

## 8. Found while building steps 5–9 (Oct 22, 2026, Requirements v2.7)

These came up while writing the code. Each is resolved as below; details in `LLD.md`, section 13.

| # | Found | Resolved by |
| --- | --- | --- |
| B1 | SDK 12's `AprilTagProcessor.getDetections()` returns a base class without `id` | `FrontCamera` reads `AprilTagSingleDetection`; the cameras are mentor-zone files |
| B2 | An idle Pedro follower brakes the motors in every `update()`, which fights a hand push | Hand-push Field Checks and the brake test read the localizer only (`Drive.updatePoseOnly()`) |
| B3 | The GARDEN path ends facing away from the HIVE, so "launch from the end of the GARDEN path" would miss | New Auto step `DRIVE_TO_LAUNCH` before `LAUNCH_AGAIN` |
| B4 | One telemetry switch per mechanism, while Robot walks one list | A `Mechanism.isTelemetryOn()` hook: adding a mechanism is still two edits in Robot |
| B5 | Field Check 12 "camera position vs Pinpoint" needs the SDK's centred field frame and BIOBUZZ tags in its library | Compare the measured tag range with the expected range from a placed pose |
| B6 | The Quickstart remote is named `pedro` in this repository, not `quickstart` | Guides and `UPSTREAM.md` use `pedro` |
| B7 | FTC Dashboard lines were inline in `build.dependencies.gradle` | Moved into one `// ---- BioBuzz additions ----` block at the end |
| B8 | Every OpMode that builds `Robot` needs every mechanism device in the robot configuration | Intended; until the mechanisms exist, drive with Test: Drive |

**Still open for the team** (unchanged): mechanism hardware, configuration names, field poses, odometry pods, camera details, the gamepad 2 map (Open items in the Requirements).

---

## 9. Robot split into subsystems (Oct 23, 2026, Requirements v2.8)

**Why.** With every mechanism, every state machine and a method for every action in one file, `Robot.java` was the hardest file for a rookie to read (about 300 lines, seven `ADD ... HERE` spots). The team chose to split it into subsystems that OpModes call directly.

| # | Before (v2.7) | Now (v2.8) | Why the old concern does not return |
| --- | --- | --- | --- |
| S1 | `robot.toggleIntake()`, `robot.startLaunching(4)`, `robot.driveToLaunchSpot()` | `robot.intake.toggle()`, `robot.shooter.launch(4)`, `robot.driveToSpot.launchSpot()` | – |
| S2 | Robot held five mechanisms and one state machine, listed by hand in update, stop, log and telemetry | Each subsystem owns its parts (`addMechanism`, `addStateMachine`); `Subsystem` runs them; Robot walks `{ intake, shooter, vision }` | C1 (one brain per mechanism, fake states): a subsystem has NO states; a state machine is still one task that may use several mechanisms |
| S3 | Robot was the Mediator for every mechanism | Each subsystem is the Mediator for its own mechanisms (`spinUp()` waits while launching) | C12 (buttons fighting over a motor): a mechanism belongs to ONE subsystem and every state machine that uses it lives there, so a conflict can only happen inside one file. A task that needs two subsystems' mechanisms is a reason to merge them (mentor decision) |
| S4 | Robot.isBusy() was removed (C3) | No subsystem-wide `isBusy()`; Auto still checks the one thing it started (`robot.shooter.isLaunching()`) | C3 |
| S5 | State machines had no common type | `StateMachine`, a plain base class like `Mechanism` (five methods to override). An interface was tried first and dropped: it is a second idea for students to learn. The cost: the build does not catch a missing `cancel()`, so the template has all five | R3 amended: two more base classes (`Subsystem`, `StateMachine`) and a `List` inside `Subsystem.java`. Interfaces and team generics stay forbidden: constructors write `feeder = new Feeder(hardwareMap); addMechanism(feeder);` |
| S6 | `robot.markHiveTipped()` | `MatchInfo.markHiveTipped()` directly, as OpModes already call `MatchInfo.switchAlliance()` | – |
| S7 | Match-log columns: health, drive, every mechanism, `launch_state`, HIVE | Grouped by subsystem: `intake_*`, then `feeder_*`, `launcher_*`, `launch_state`, then the cameras | `LogSummary` and `plot_match.py` read columns by name |

## 10. Readability, tuning and how we work (Oct 23–24, 2026, Requirements v2.9–v2.10)

Decisions made after step 10, with the reason for each, so they are not re-argued later.

| # | Decision | Why | Rejected |
| --- | --- | --- | --- |
| P1 | `Assists` renamed `DriveToSpot`: `robot.driveToSpot.launchSpot()`, `loadingZone()` | "Assists" did not say what the class does; the new call reads as a sentence | – |
| P2 | "Set pose here" moved to `robot.drive.setPoseAtResetCorner()` | It does not drive anywhere, so it did not belong in `DriveToSpot`; the pose belongs to `Drive` | – |
| P3 | Every `if` / `else` and every method has `{ }` with the body on its own lines, even one line (R3) | Students can always see what an `if` controls, and adding a second line cannot break it. 292 `if`s and 195 methods reformatted; empty hooks get a comment inside | Keep one-line forms for short code |
| P4 | `pedro/` (the Quickstart) is not reformatted | Quickstart merges stay clean | – |
| P5 | Hiding test OpModes with one switch: a future improvement, not built | Needs `@OpModeRegistrar`, the `@TeleOp` line removed from 25 files, and one more step for every new test; a Dashboard switch cannot work (the list is built at app start) | Build it now |
| P6 | Drive tuning follows the team's Pedro tuning kit (`smrc-pune/pedropathing`), linked, not copied | One source for the tuning steps; the kit has gates, a sign-off log and a value checker. Its order (Mecanum, then Pinpoint, then Foresight) replaced ours (Pinpoint first) | Copy the steps into `TUNING.md` |
| P7 | Quickstart merged to `9dc8978` (Pedro 3.0.2) before tuning | The Foresight tuner's NaN and runaway stops, and its braking fix, protect the first tuning runs | Wait until after tuning |
| P8 | `master` = students' version; `biobuzz-dev` = mentor work; tagged releases | Students always have code that builds while work continues; values (students) and structure (mentors) change in different places | Everyone on one branch |
| P9 | Front page in `.github/README.md` | GitHub shows it in place of the SDK's `README.md`, which FIRST rewrites every SDK release: editing that file would conflict at every update | Replace the root `README.md` |
| P10 | Release builds use the shared FTC debug key | Release and debug install over each other; no key file to share or leak | A team signing key |
| P11 | No code shrinking (`minifyEnabled` off) | OpModes and `@Config` classes are found by reflection; most of the APK is the SDK | R8 / ProGuard |

## 11. One launch speed (Oct 26, 2026, Requirements v2.11)

| # | Decision | Why | Rejected |
| --- | --- | --- | --- |
| L1 | The launcher has ONE speed, `LauncherConfig.LAUNCH_RPM`, tuned from our launch spot | The speed-by-distance table (5 distances, 5 speeds, in-between values) was too much for the rookie team to tune first. Auto and the driver's A button already launch from the launch spot, so one number covers how we play. The spot is about the same distance from both CELLS, so it also works after a TIP | Keep the table now |
| L2 | The table code is taken out, not left switched off | Code nobody uses confuses new readers. LLD section 14 lists exactly what to bring back, and commit `054aa10` still has it | A `USE_SPEED_TABLE` switch |
| L3 | `LaunchStateMachine` no longer gets Drive | It only needed Drive for the distance. Fewer parts to follow when tracing a launch | – |

## 12. One camera, one Auto plan, fewer lines (Oct 26, 2026, Requirements v2.12)

| # | Decision | Why | Rejected |
| --- | --- | --- | --- |
| V1 | One camera: the HuskyLens looking up at the CELL tags. The Logitech webcam (`FrontCamera`) is removed | BIOBUZZ has AprilTags only under the CELLS, none on the walls, so a forward camera has no field tags to see. Nothing used the webcam's POLLEN / NECTAR colours (no Storage sensing). One camera is one less device to wire, mount and tune at every event, and less load on the Control Hub | Keep the webcam for a pose fix; a webcam tilted up instead of the HuskyLens (it would give a tag distance, so a real pose fix, but the HuskyLens is already mounted pointing up and is simpler) |
| V2 | No camera pose fix | The HuskyLens gives 2D boxes, not distances; "set pose here" fixes a lost position | Rough fixes from the box size (wrong fixes are worse than none) |
| V3 | Field Check 12 checks that the HuskyLens sees the upward CELL's tag from the launch spot | The old check measured the webcam's tag range. Seeing the tag under the event lights is what matters now | Remove Field Check 12 (renumbering 13 checks and their docs) |
| A1 | Auto has one plan: leave, launch 4, park. `LAUNCH_COLLECT_PARK` is a future improvement | Three fewer steps, paths and timeouts to tune before the first event; a reliable LEAVE + 4 + PARK scores well | Keep both routines |
| T1 | Telemetry starts with drive, launcher and launch only (`INTAKE`, `FEEDER`, `CAMERAS`, `HISTORY` off). ALERTs, WARNINGs and FAULTED lines always show | The Driver Station screen scrolled; drivers need a few lines they can read at a glance. The history is still in the match log | Leave everything on |

## 13. Easier to start (Oct 26, 2026, Requirements v2.13)

| # | Decision | Why | Rejected |
| --- | --- | --- | --- |
| E1 | A "Start here" reading order at the top of the student guide: README sections 1–4, `GETTING_STARTED`, `FIRST_CHANGES`, `CONTROLS` | 18 guides and about 3,800 lines; a rookie needs four of them to start, in a known order | Merge or delete guides (they are all used later) |
| E2 | "Start here: the first numbers" in `TUNING.md`: 8 rows, in order | About 180 tunable values; a new robot needs about a dozen. The rest have sensible starting values | A separate "first numbers" config file (it would split each mechanism's numbers across two files) |
| E3 | HLD, LLD, Requirements, Design Review and Updating Pedro marked **For mentors** | Students opening them first get lost in design detail | Move them to another folder (breaks every link) |
| E4 | `HealthConfig` and `LogConfig` move to the mentor zone; `FieldCheckConfig` stays in the student zone | Health limits and log settings are set from match logs by mentors. The drive team sets `FieldCheckConfig.FIELD_NAME` at every event | All four "non-mechanism" configs to the mentor zone |


## 14. The real robot: goBILDA StarterBot with mecanum wheels (Nov 16, 2026, Requirements v2.15)

**Why.** The robot is built from the goBILDA "FTC StarterBot with Mecanum Wheels (for BIOBUZZ)" kit, `3200-2627-0004`. Its assembly guide and goBILDA's example TeleOp for it ([resource guide](https://www.gobilda.com/ftc-starterbot-base-with-mecanum-wheels-resource-guide-2026-2027/), [example code](https://www.gobilda.com/content/downloads/3200-2627-0004_example-code.zip)) were compared with our design. The layers, subsystems and the launcher's speed control fit. The feeder, the intake and the device names did not.

**What the robot has** (assembly steps in brackets):

| Mechanism | Hardware | How goBILDA's example runs it | Our part |
| --- | --- | --- | --- |
| Drive | Strafer chassis, 4 × 19.2:1 motors through 1:1 miter gears, 104 mm mecanum wheels (1–14, 34) | Left side reversed, BRAKE | `Drive` (Pedro), unchanged |
| Intake roller | 7 × 48 mm grip wheels on one shaft, 50.9:1 motor, 100T → 20T gears, about 585 RPM (15–31) | `intake`, power from the triggers, BRAKE | `Intake` |
| Intake side wheels | 2 "speed" servos at the front corners, each turning a 72 mm wheel flat, pulling balls to the middle (32–33) | **Continuous-rotation** servos `left_intake_servo`, `right_intake_servo` (right reversed), same power as the intake motor | `Intake` (**new**: 2 continuous servos) |
| Hopper / ramp | Gridplate ramp and guide posts; goBILDA: holds up to 4 POLLEN (41–50, 57) | – | none (GR4: the hopper holds 4) |
| Feeder | A "torque" servo turning a 4-paddle **windmill** (52–56) | **Continuous-rotation** servo `windmillServo` (reversed), runs nonstop while the flywheel is above its minimum speed | `Feeder` (**changed**: continuous servo, not two positions) |
| Launcher | 19.2:1 motor converted to 1:1 (bare, 28 ticks per turn), 96 mm wheel, curved hood (38–39, 51, 55) | 1250 ticks/s (about 2680 RPM), feeds above 1200 ticks/s (about 2570 RPM), PIDF 40 / 0 / 0 / 12.5 | `Launcher` (new starting numbers) |
| Odometry | **Not in the kit** | – | Pinpoint + 2 pods (goBILDA 4-Bar Odometry Pack), being added |
| Camera | Not in the kit | – | HuskyLens, mounted by the team |

Devices: 6 motors (needs the Expansion Hub: the Control Hub has 4 motor ports) and 3 servos, inside GR12 (8 and 8). The three servos are goBILDA dual-mode servos: each MUST be set to continuous mode with the goBILDA servo programmer before it is mounted.

**Decisions**

| # | Decision | Why | Rejected |
| --- | --- | --- | --- |
| H1 | **The feeder runs continuously.** `Feeder` drives a continuous servo: `feed()`, `hold()` (power 0) and `unjam()` (short reverse). `LaunchStateMachine`: SPINNING_UP → FEEDING (windmill on while the flywheel is at least `MIN_FEED_RPM`) → back to SPINNING_UP (windmill off until up to speed) → IDLE once the windmill has fed for `FEED_TOTAL_MS` in total. (A separate RECOVERING state was planned; as built it did exactly what SPINNING_UP does, so the two were merged.) `robot.shooter.launch(4)` becomes `robot.shooter.launch()`: empty the hopper | It is how goBILDA runs this exact windmill, tested on this robot. The robot cannot count balls leaving (no sensors), so "launch 4" was already "feed 4 times"; a total feed time says the same thing honestly | Timed quarter-turn bursts, one per ball: a quarter turn of a continuous servo depends on battery and load, so "one ball" would not be exact anyway, and it adds a number per ball to tune |
| H2 | **The shooter never runs the intake.** goBILDA's example adds +0.5 intake power while feeding, "to dislodge stuck elements". We do not | The intake belongs to `intake`, the windmill to `shooter`; running both from one state machine would break "a state machine uses only its own subsystem's mechanisms" (section 9, S3). goBILDA says only that it "can sometimes help". The operator can still have the intake on while launching: the toggle does not depend on the shooter. Revisit only if balls stick on the real robot | Merge intake and shooter into one subsystem now; have TeleOp and Auto turn the intake on around `launch()` |
| H3 | **Odometry: Pinpoint + 2 pods are being added** (4-Bar Odometry Pack). The Pinpoint design stays as it is | Field-centric driving, Pedro paths, Auto, the S2 assists, the Pinpoint safeguards and Field Checks 03–07 all depend on it | Localization from the drive encoders only (no heading from a gyro; every one of those features would change) |
| H4 | **Device names: goBILDA's names.** `left_front_drive`, `right_front_drive`, `left_back_drive`, `right_back_drive`, `intake`, `launcher`, `windmillServo`, `left_intake_servo`, `right_intake_servo`; ours stay for `pinpoint` and `hiveCamera`. The constants in `HardwareNames` keep their names (`SERVO_FEEDER` = `"windmillServo"`); new `SERVO_INTAKE_LEFT`, `SERVO_INTAKE_RIGHT` and a reversed flag per servo | goBILDA's example TeleOp then runs on our robot configuration unchanged: a hardware check on day one, before any of our code. Only `HardwareNames` holds names (R10), so nothing else changes | Keep our names (camelCase); the cost of goBILDA's is a mix of styles (`left_front_drive` vs `windmillServo`) |
| H5 | **Intake side wheels in `Intake`.** `collect()`, `reverse()` and `stop()` drive the motor and both side servos together; `IntakeConfig.SIDE_COLLECT_POWER` and `SIDE_REVERSE_POWER` | They are one job (pull a ball in), always run together in goBILDA's code, and so stay one mechanism with one test | A separate `SideWheels` mechanism |
| H6 | **Launcher starting numbers from goBILDA:** `LAUNCH_RPM` 2680, `MIN_FEED_RPM` 2570, PIDF P 40, I 0, D 0, F 12.5. `TICKS_PER_REV` 28 was already right | Tested values on this motor and wheel; still tuned from our launch spot (GR7) | Keep the guesses (3100, P 10, F 12) |

**To find on the built robot** (Open items in the Requirements): the hub and port of each device; whether it launches out of the front or the back (`LauncherConfig.AIM_OFFSET_DEG` 0 or 180); whether a NECTAR (3.6 in) goes through the intake, hopper and windmill at all (goBILDA names only POLLEN); whether launching works without the intake (H2); the robot's length and width (start poses assume 18 in); where the Pinpoint, pods and HuskyLens mount (the ramp takes the middle of the chassis); the drive motor and pod directions (Pedro tuning kit).

**Implementation order** on `biobuzz-dev`, one commit each, docs and the student guide in the same commit: (1) this section and Requirements v2.15; (2) `HardwareNames` (H4); (3) `PartsTest` moves continuous servos; (4) `Intake` side wheels (H5); (5) `Feeder`, `LaunchStateMachine`, `ShooterSubsystem` and their configs (H1, H6); (6) Field Check 11 runs a launch, so the windmill turns (`RobotCheck` has no mechanism step: no change); (7) HLD, LLD, `CONTROLS`, `HOW_TO_ADD_A_MECHANISM`. Then, on the robot: goBILDA's example TeleOp first, the facts above, our tests, drive tuning.

## 15. Two cameras, each optional, and a camera pose fix (Dec 7, 2026, Requirements v2.16)

**Why.** The team has an Arducam OV9281 (1 MP, global shutter, 100 fps, monochrome, USB/UVC) to read the CELL tags and correct the robot's position before launching. The HuskyLens moves to a new job: recognising NECTAR and POLLEN by colour. The team decides, by strategy, whether to fit one camera, the other, or both.

**What changed since section 12.** V1 kept one camera because a forward webcam had no field tags to see, and V2 had no pose fix because the HuskyLens gives no distances. Both reasons are gone: the webcam now looks **up** at the CELL tags (V1's rejected option), and the SDK 12 `AprilTagProcessor` gives a 3D pose for them. Two facts checked in the SDK 12.0.0 jars:

- `AprilTagGameDatabase.getBioBuzzTagLibrary()` groups each CELL's four tags (30–33, 34–37, 38–41, 42–45; 3.25 in) as one **cluster**. The SDK returns one `AprilTagClusterDetection` per CELL, with `percentClusterFound` (the share of its 4 tags in view) and one pose for the whole cluster: steadier than one tag.
- The clusters have **no field position** (`(0, 0, 0)`, no rotation), because the HIVE tips. So the SDK's `robotPose` is the robot relative to the CELL, not on the field. Our code turns it into a field pose with the upward CELL's position in `FieldConfig`.

**Decisions**

| # | Decision | Why | Rejected |
| --- | --- | --- | --- |
| C1 | **Up to two cameras, each optional, one job each.** Each has a switch in `HardwareNames` (`USE_HIVE_WEBCAM`, `USE_OBJECT_HUSKYLENS`). Off = never looked for; on but missing or not answering = FAULTED, the OpMode runs. Every OpMode works with none, one or both | The team picks cameras by strategy, and may change its mind between events. A camera problem must never stop a match | Both cameras required; one switch for both |
| C2 | **The HIVE camera is a generic USB webcam.** Code, names and docs say "webcam" (`WEBCAM_HIVE`); nothing is Arducam-specific. What differs between webcams is data: the lens numbers, resolution, exposure and gain (`CameraConfig`), and where it is mounted (`CameraConfig`) | Another webcam (a Logitech C920, already in the SDK's built-in calibrations: lens numbers 0) can replace it by changing only `CameraConfig`. Manual exposure and the resolution are checked at INIT: a camera without them is warned about or FAULTED, by name | A class per camera model; the lens numbers in `teamwebcamcalibrations.xml` (chosen on 2026-12-07, changed on 2026-12-26: a second place for camera numbers, not tunable in the Dashboard, needs the right USB IDs, and it is a Quickstart file) |
| C3 | **`HiveCamera` keeps its name** (it is named for what it looks at) and is rewritten on `VisionPortal` + `AprilTagProcessor` with the BIOBUZZ library. The device name `hiveCamera` stays, but its type in the robot configuration changes from HuskyLens to Webcam | Fewer renames for students; `vision` still owns "the HIVE camera" | A new `WebcamCamera` class |
| C4 | **The HuskyLens becomes `ObjectCamera`** (device `objectCamera`), in `COLOR_RECOGNITION`, trained as learned ID 1 = red NECTAR, 2 = blue NECTAR, 3 = POLLEN (yellow). Questions only (`seesOurNectar()`, `seesOpponentNectar()`, `seesPollen()`, offset and size in its picture), shown in telemetry and logged. **No code uses its answers yet** | Uses (an intake hint, a rumble when opponent NECTAR is ahead, G408) come once its answers are proven on a field under event lights. GR5 is unchanged: opponent NECTAR is still the drive team's job | `FrontCamera` (named by where it points; it may not point forward); start with an automatic opponent-NECTAR reverse |
| C5 | **No HuskyLens fallback for the CELL tags.** Without the webcam, the HIVE is known from the operator's TIP button only, as today, and there is no pose fix | A HuskyLens runs one algorithm at a time: tag mode would fight the colour job | Switch the HuskyLens between colour and tag mode |
| C6 | **The pose fix (GR14) corrects x and y only**, in `Robot.update()`, and only when every limit in GR14 holds: on, calibrated, our upward CELL, at least 2 of 4 tags, fresh, near, robot nearly still, camera and Pinpoint headings agree, jump not too big | The Pinpoint's heading (IMU) is better than a camera's. Applying only when still avoids latency errors (a frame is tens of ms old). A wrong fix is worse than none: the robot would aim and drive to the wrong place with full confidence | Correct the heading too; correct every loop with smoothing (more numbers to tune, harder to see in the log) |
| C7 | **The fix may set the pose when it is not known** (S1), so the S2 assists work again without "set pose here" | That is the main gain during TeleOp after a restart or a Pinpoint fault | Only correct a pose that is already known |
| C8 | **Only our upward CELL is used.** Its position in `FieldConfig` is measured with it facing up. Seeing our other CELL while `MatchInfo` says this one is up is logged as `CELL_MISMATCH` (a missed TIP press shows in the log), not used | We know where the upward CELL is; the tipped one moves | Use every cluster seen, including the opponent's; let the camera flip `MatchInfo` (Q2: the operator's button stays first) |
| C9 | **The aim button and the assists do not change.** They already work from the pose, so they get better once it is corrected | Nothing new to learn for the drive team | A separate camera aim that turns toward the CELL's bearing (a future improvement, if the fix is not enough) |
| C10 | **Safety switches:** `CameraConfig.WEBCAM_CALIBRATED` (false until the team has measured its lens numbers) and `POSE_FIX_ON` | An uncalibrated camera gives wrong distances. One switch turns the fix off at an event without touching the camera | – |
| C11 | **Field Check 12 has two parts**: the HIVE camera (sees the upward CELL from the launch spot on 80% of reads, and its field position is within tolerance of the launch spot) and the object camera (each of the three colours recognised). A camera that is off is a WARN | Event lighting is the most common camera problem, and colour recognition is the most sensitive to it | A new Field Check 14 (the Summary is 13; renumbering touches every guide) |
| C12 | **Telemetry and the log per camera:** `TelemetryConfig.HIVE_CAMERA` and `OBJECT_CAMERA` replace `CAMERAS`; log columns `hive_cam_*` and `obj_cam_*`; EVENTs `POSE_FIX`, `POSE_FIX_REFUSED:<reason>` (once per reason, not every loop) and `CELL_MISMATCH` | The drive team switches one camera's lines on at a time | – |

**As built** (Dec 7, 2026, Requirements v2.17; differences from the decisions above):
- The fix is its own small class, `drive/CameraPoseFix.java`, called from `Robot.update()` after `drive.update()`, not code inside `Robot`: `Robot` was already over 220 lines, and the fix has ten checks. It sits with `DriveToSpot` (a plain drive helper, no base class).
- Two more limits: the Pinpoint must be `READY` (otherwise a camera fix would make the pose "known" while odometry is broken), and corrections under `FIX_MIN_JUMP_IN` (0.5 in) are skipped, so a robot sitting still under the CELL does not log a fix every `FIX_EVERY_MS`.
- "Frames stopped" is watched by `HiveCamera` itself, not `HealthMonitor`: no new picture for `WEBCAM_NO_PICTURE_MS` while streaming marks it FAULTED, like any mechanism whose device stops answering, and the fix stops.
- The CELL's height is not needed: the SDK's cluster solve already gives x/y in the CELL's own plane. `FieldConfig` gets only `CELL_A_FACING_DEG` / `CELL_B_FACING_DEG`.
- Both cameras are switched off (`USE_*` false) and `WEBCAM_CALIBRATED` is false until the team has done the robot steps below.

**Arducam notes** (for `CAMERA_GUIDE.md`, not code): global shutter, so use a short exposure with more gain and the tags stay sharp while moving; monochrome, so it cannot see colours (the HuskyLens does); the M12 lens focus must be locked (glue) after calibrating, or the calibration is wrong; it is not in the SDK's built-in calibration list.

**On the robot, before any of the code is trusted:** the SDK's ConceptAprilTag sample shows the BIOBUZZ tags with the Arducam on the Control Hub; the lens calibrated and its numbers in `CameraConfig`; the camera's mount position (x, y, z, yaw, pitch, roll) measured; `FieldConfig` CELL A / CELL B positions measured on a real field, and which way each tag strip faces; the HuskyLens trained on the three colours. **The robot configuration changes:** `hiveCamera` becomes a Webcam and the HuskyLens is renamed `objectCamera`.

**Implementation order** on `biobuzz-dev`, docs and the student guide in the same commit as each change: (1) this section, Requirements v2.16, HLD section 8, LLD sections 13 and 14; (2) the cameras: `HardwareNames` switches and names (this folds in the uncommitted HuskyLens on/off switch), `HiveCamera` on `VisionPortal` with answers only, the new `ObjectCamera`, `VisionSubsystem`, `CameraConfig`, `TelemetryConfig`, Test: Camera, Test: Parts, Field Checks 01 and 12, LLD sections 5, 9 and 10, `CAMERA_GUIDE`, `NEW_ROBOT_CHECKLIST`, README; (3) the pose fix (GR14): `Robot.update()`, its limits, events and log columns, `HealthMonitor` watching for stopped frames, `TUNING`, `MATCH_LOGS`. The fix stays off (`WEBCAM_CALIBRATED = false`) until the robot facts above are in.

## 16. Autonomous routines (Dec 25, 2026, Requirements v2.18)

The students want more than one Autonomous, depending on the strategy, and each may have its own steps.

| # | Decision | Why | Rejected |
| --- | --- | --- | --- |
| U1 | One OpMode (delay, path checks, PARK, log) and one class per routine, extending a plain base class, `AutoRoutine`. R3 amended: four base classes | Changing one routine cannot break another, and none can forget to park | One big `switch` for all routines; one OpMode per routine (the safety code gets copied) |
| U2 | The routine is picked at the field, in INIT (D-pad up/down). It replaces `AutoConfig.START`; each routine has its own start | The partner's plan changes every match. A routine and its start can no longer disagree | Only the alliance at the field (v2.5) |
| U3 | Four routines: launch + park; park only (the backup); launch, collect our GARDEN, launch again; launch from the far wall after our partner's TIP. The last two have a lock (`FieldConfig ..._MEASURED`) | A small choice for the drive team. The lock takes out a routine that does not work yet, so it is not picked by accident | Every combination of start, launch spot and GARDEN; two GARDEN routines (along the near wall, down the alliance wall): each alliance has one GARDEN, and the robot must face the near wall to meet all 4 POLLEN |
| U4 | A name is the whole plan: `<wall>_START`, then every action. Walls are named from our side: `NEAR_WALL` (our GARDEN's), `FAR_WALL` (across from it), `ALLIANCE_WALL` (our drivers'). INIT also shows the real wall | BLUE is turned half a turn: "audience wall" would be the wrong wall for BLUE | `AUDIENCE_WALL`, `DRIVER_WALL`; short names (`LAUNCH_PARK`) |
| U5 | Numbers belong to places (`FieldConfig`), never to routines | Two routines and the driver's B button share the park place | A config or position file per routine |
| U6 | The park-only routine drives a straight line with a constant heading | 13 in is too short to turn next to the wall | The same curve as the launch routine (it bends the wrong way first) |
| U7 | Routine 4 waits a fixed time for the TIP (`AutoConfig.HIVE_TIP_WAIT_S`) and then marks the HIVE as tipped | The HIVE camera is off and not calibrated | Wait for the camera to see the other CELL (later, once it is proven) |
| U8 | The GARDEN routine checks for a TIP before it goes to the GARDEN (`CHECK_HIVE_TIP`, HIVE camera). Same CELL still up: launch again. TIP, or can't tell: collect, keep the 4 for TeleOp, park. **Camera off or not working: no check, the regular flow** (launch again) | After a TIP the other CELL is about 77 in from the launch spot instead of 50, and `LAUNCH_RPM` is not tuned for it. Full hopper at the start of TeleOp instead of 4 misses | Launch at the other CELL from the same spot; launch at it from the park place (only 46 in, but the CELLS open toward the near and far walls, so from there we face its side); no second launch without the camera (the routine must work without one) |
| U9 | Every place is worked out for an 18 x 18 in robot from the manual (section 9): 9 in from a wall = touching it. The CELL places are the middle of each CELL while it is up | The first guesses were read off the picture: the starts were 10 in from the wall, and CELL B was where it is when it is down | Wait until every place is measured on a field |
