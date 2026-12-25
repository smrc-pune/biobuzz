# New robot checklist – from a built robot to a match-ready robot

Use this when the mechanical build is done and the wiring is in. Go **in order**: each step
needs the one before it. Tick the boxes as you go, and write the date next to each step.
The other guides explain the details; this page tells you which one to open, and when.

**Who:** most steps are for students. The steps marked **(mentor)** need a mentor there.
**Time:** about 4 to 6 sessions. Drive tuning (step 6) is the longest: it has its own kit.

**Safety, every time the robot is powered:**
- Wheels off the floor (on blocks) unless the step says "on the floor".
- One person holds the Driver Station and can press **STOP** at once.
- Hands, hair and cables away from the wheels, the intake and the flywheel.

---

## Step 0 – The laptop and the code

- [ ] Android Studio installed, project opened, **Build → Make Project** ends with
      "BUILD SUCCESSFUL" (`GETTING_STARTED.md`, sections 1–2).
- [ ] You have read `README.md` sections 1–4 (the big idea, the parts, where things live, one loop).
- [ ] A charged battery (about 13 V or more), and a spare.

**Done when:** the project builds on the laptop that will deploy to the robot.

## Step 1 – Write down the wiring

Open `configurations/HardwareNames.java`. It is the wiring sheet.

- [ ] For every motor, servo and sensor: the **name**, the **hub** (Control Hub or Expansion
      Hub) and the **port**, in the comment next to it. Drive motors on the Control Hub.
- [ ] A new device? Add its name here AND to `ALL_DEVICES`.
- [ ] Count: at most 8 motors and 8 servos (game rules R503, R701). Update the count in the
      file's header.

**Done when:** the file matches the real robot, cable by cable.

## Step 2 – Robot configuration on the Driver Station

- [ ] Driver Station: ⋮ → **Configure Robot** → a new configuration named `BioBuzz`.
- [ ] Every device on the hub and port from step 1, with **exactly** the same name
      (capital letters count). The Pinpoint (goBILDA Pinpoint) on an I2C bus **other than 0** (Pedro needs this); each camera
      you fit: the webcam as a **Webcam** named `hiveCamera` (USB), the HuskyLens as
      **HuskyLens** named `objectCamera` (both optional, `CAMERA_GUIDE.md`). The windmill and both intake side-wheel servos as
      **Continuous Rotation Servo** (they are set to continuous mode with the goBILDA servo
      programmer before they are mounted).
- [ ] Optional first check: goBILDA's example TeleOp for the StarterBot uses the same names,
      so it runs on this configuration (`docs/DESIGN-REVIEW.md`, section 14).
- [ ] Save, and make it the **active** configuration.

**Done when:** the Driver Station shows `BioBuzz` as the active configuration.

## Step 3 – Put the code on the robot

- [ ] Deploy (`GETTING_STARTED.md`, section 3): Wi-Fi or USB, pick "REV Control Hub", **Run**.
- [ ] The Driver Station connects, and the lists show BioBuzz TeleOp, the Tests and the
      Field Checks.

**Done when:** you can pick an OpMode on the Driver Station.

## Step 4 – Every motor and servo, one at a time (on blocks)

Run **Test: Parts** (group "Tests"). D-pad up/down picks a device; only that one moves.

- [ ] Nothing says **MISSING**. If something does, the name in step 1 and step 2 differ.
- [ ] Each motor: push the left stick UP gently. It turns the "forward" way (wheels forward,
      intake pulls in, launcher shoots out), and its encoder count goes UP. If not, flip its
      `..._REVERSED` value in `HardwareNames` (true ↔ false), deploy, check again.
- [ ] Each **continuous servo** (listed as "continuous servo"): push the left stick UP gently.
      The side wheels pull a ball IN, the windmill pushes a ball TOWARD the flywheel. If not,
      flip its `..._REVERSED` value. A servo listed as plain "servo" that spins nonstop is
      configured wrong: make it a Continuous Rotation Servo (step 2).
- [ ] Each plain servo (none on the StarterBot today): move it SLOWLY with the right stick. Write down the positions where it is
      safe; do not push it into a hard stop.

**Done when:** every device moves the right way and none is missing.

## Step 5 – Robot Check (on blocks)

Run **Robot Check** (group "Tests"). A = next step, B = repeat.

- [ ] BATTERY, PINPOINT, GYRO_STILL, LOGGER: all PASS.
- [ ] DRIVE_MOTORS: each wheel turns forward (A). X = wrong way: fix it in `HardwareNames`.
- [ ] It ends with **READY FOR MATCH**.

**Done when:** READY FOR MATCH. (Drive tuning in step 6 may change wheel directions again.)

## Step 6 – Drive tuning with the Pedro tuning kit (mentor)

Until this step, every OpMode that drives stops at INIT with **"DRIVE NOT SET UP"**. That is
expected. Drive tuning has its own kit and checklist, in a separate repository:
**[smrc-pune/pedropathing → pedro-tuning-kit](https://github.com/smrc-pune/pedropathing/tree/main/pedro-tuning-kit)**. `PEDRO_TUNING.md` explains how it
fits our code.

- [ ] Print the kit's [**Tuning Checklist**](https://github.com/smrc-pune/pedropathing/blob/main/pedro-tuning-kit/docs/pedro-tuning/Tuning_Checklist.md) (there is a PDF).
      Keep the [Constants Explained guide](https://github.com/smrc-pune/pedropathing/blob/main/pedro-tuning-kit/docs/pedro-tuning/Pedro_Pathing_Constants_Explained.md) open.
- [ ] **(mentor)** Give `pedro/Constants.java` its three blocks, `drivetrainConfig`,
      `localizerConfig`, `foresightConfig`, and `create(hardwareMap)`. Copy the kit's staged
      `Tuning.java` over `pedro/Tuning.java`. Write both changes in `UPSTREAM.md`
      (`PEDRO_TUNING.md`, "Before Stage 0").
- [ ] Stage 0 – Before you start. Gate 0 passed.
- [ ] Stage 1 – Mecanum (motor directions). Gate 1 passed; **FRONT** taped on the robot.
      Put the directions it found into `HardwareNames.MOTOR_DRIVE_*_REVERSED`.
- [ ] Stage 2 – Pinpoint (pod directions, offsets). Gates 2a, 2b, 2c passed.
- [ ] Stage 3 – Foresight, run 2–3 times, averaged in the
      (downloaded) [tuning checker](https://github.com/smrc-pune/pedropathing/blob/main/pedro-tuning-kit/docs/pedro-tuning/tuning-checker/index.html). Gate 3 passed.
- [ ] Stage 4 – Wire it in (`new Foresight(foresightConfig)`, not `null`). Gate 4 passed.
- [ ] Stage 5 – Tests: Hold, Line, Curved, Interpolation all pass.
- [ ] The kit's sign-off log filled in. `pedro/Constants.java` committed with the date.

**Done when:** every gate in the kit's sign-off log is signed, and "DRIVE NOT SET UP" is gone.

## Step 7 – Driving by hand (on the floor)

Run **Test: Drive**.

- [ ] Robot facing away from the drivers, press **Y**: the heading reads the driver heading
      (`DriveConfig.RED_DRIVER_HEADING_DEG`).
- [ ] Turn the robot 90°, push the stick away from you: it still drives away from you
      (field-centric). X switches to robot-centric and back.
- [ ] Strafe and turn are the right way round. If not: the sign flip in
      `drive/Drive.driveWithSticks()` (`DriveTest.java`'s header explains).

**Done when:** a driver can drive it around comfortably.

## Step 8 – Mechanisms, one at a time (on blocks first)

For each one: run its test, change numbers live in the **Dashboard**
(http://192.168.43.1:8080/dash → Configuration), then **type the good values into the config
file and commit them** (`TUNING.md`, "Mechanism tuning").

- [ ] **Test: Intake**: `IntakeConfig.COLLECT_POWER`, `REVERSE_POWER`, and the side wheels' `SIDE_COLLECT_POWER`, `SIDE_REVERSE_POWER`.
- [ ] **Test: Feeder**: `FeederConfig.FEED_POWER` (hold A: the windmill pushes balls toward
      the flywheel), `UNJAM_POWER` (hold B), `HOLD_BACK_POWER` (hold X: 4 balls fit, none reach
      the flywheel, also not carried around the other side of the windmill).
- [ ] **Tuning: Flywheel PIDF**: X measures and shows `LauncherConfig.SPEED_F`, a starting `SPEED_P` (I = 0), and
      the full-power time to `LAUNCH_RPM` (set `SPIN_UP_TIMEOUT_MS` above it);
      type them in, then check with **Test: Flywheel Speed**; check `TICKS_PER_REV`
      (`PIDF_TUNING.md`).
- [ ] **Test: Launch Sequence** (needs step 6), robot on our launch spot facing the CELL:
      `LauncherConfig.LAUNCH_RPM` (and `MIN_FEED_RPM`, about 250 below it), then `FEED_TOTAL_MS`
      (the order and why: `LAUNCH_SEQUENCE_GUIDE.md`, section 6).
- [ ] A new mechanism that is not in the code yet? Follow `HOW_TO_ADD_A_MECHANISM.md`.

**Done when:** 4 balls go into the CELL from the launch spot.

## Step 9 – Cameras

Follow `CAMERA_GUIDE.md`, then check with **Test: HIVE Camera** and **Test: Object Camera** (both work in INIT).

Each camera is optional: do only the ones the team fits.

- [ ] HIVE camera (webcam): steps 1–7 of `CAMERA_GUIDE.md` (plugged in, the SDK sample sees the
      tags, picture size, mounted pointing up and measured, lens calibrated, exposure, position
      checked), then `HardwareNames.USE_HIVE_WEBCAM = true`.
- [ ] Object camera (HuskyLens): mounted where it sees balls in front of the intake, trained on
      red NECTAR, blue NECTAR, POLLEN, then `HardwareNames.USE_OBJECT_HUSKYLENS = true`.

**Done when:** Test: HIVE Camera shows "On the field" within 2 in of where the robot really is
under our upward CELL, and Test: Object Camera shows each ball colour as itself.

## Step 10 – The buttons

- [ ] Drive team tries **BioBuzz TeleOp**. Agree on the gamepad 2 map; change it in
      `teleop/BioBuzzTeleOp.java` (`handleOperator()`) and `ControlsConfig` if needed.
- [ ] Update and print the cheat sheets in `CONTROLS.md`.

**Done when:** the drivers know every button, and the printed sheet matches the code.

## Step 11 – Field places (on a real field, or a taped copy)

Follow `AUTO_GUIDE.md`, "Measuring a pose". Measure against **tile seams** (every 24 in).

- [ ] Start positions, our launch spot, LOADING ZONE approach and park, the GARDEN line and
      our reset corner, into `configurations/FieldConfig.java` (RED side only; BLUE is turned
      for you).
- [ ] BioBuzz Auto in INIT shows **no PATH WARNING**, and the Dashboard field draws the paths
      where you expect.

**Done when:** every place in `FieldConfig` is measured, not guessed.

## Step 12 – Autonomous and the drive-to-spot buttons

`AUTO_GUIDE.md`, "Testing Autonomous" (the order and what each step checks).

- [ ] **INIT only:** BioBuzz Auto, RED and BLUE, each start: no PATH WARNING.
- [ ] **On blocks:** BioBuzz Auto with 4 POLLEN. The Step line goes through every step and
      the POLLEN launch. The Dashboard robot stays at the start (the odometry pods are off the
      floor too), so `TIMEOUT:GO_TO_LAUNCH_SPOT` and `TIMEOUT:PARK` are expected here, and only those.
- [ ] **On the floor, slowly:** lower `maxPathSpeed` in `pedro/Constants.java`, run Auto, then
      put it back. The match log has no `TIMEOUT` lines.
- [ ] Right after Auto, BioBuzz TeleOp says **"Pose from auto ... S2 ready"**. Driver A drives
      to the launch spot, B to the LOADING ZONE; moving a stick takes over at once.
- [ ] Without Auto: in the reset corner, hold **D-pad left** 1 s (long buzz), then A and B work.

**Done when:** Auto scores and parks, and A/B drive to their spots.

## Step 13 – The home baseline

`PEDRO_TUNING.md`, "Then record the home baseline", and `MATCH_DAY.md` for what each check does.

- [ ] In `FieldCheckConfig`: `FIELD_NAME` = `home`.
- [ ] A check in `FieldCheck11_Mechanisms` for every mechanism the robot has (today: intake, launcher, launch with the windmill).
- [ ] The Field Checks are hidden for now (`@Disabled`): delete that line in each `fieldchecks/` file first.
- [ ] Run **Field Check 01 … 12**, then **13 Summary**. Copy its numbers into the `BASELINE_`
      values in `FieldCheckConfig`, with `BASELINE_DATE`. Commit.

**Done when:** Field Check 13 shows all PASS against the baseline.

## Step 14 – Ready for competition

- [ ] No `TODO(BioBuzz)` left (see the table below).
- [ ] Tick the **Open items** in `BioBuzz-Requirements.md` that this checklist answered.
- [ ] Practise a full match: Auto, then TeleOp; read the match log afterwards (`MATCH_LOGS.md`).
- [ ] Deploy a **release** build (`README.md`, section 13). Robot Check: READY FOR MATCH.
- [ ] Print `MATCH_DAY.md` and `CONTROLS.md` for the pit box.

**Done when:** you could hand the robot to the drive team at an event.

---

## Which step clears each `TODO(BioBuzz)`

Search the code for `TODO(BioBuzz)` (Android Studio: Edit → Find → Find in Files). When a step
is done, delete the TODO line it answers.

| File | The TODO | Step |
| --- | --- | --- |
| `configurations/HardwareNames.java` | names, ports, directions, the localizer | 1, 4, 6 (kit Stage 1) |
| `configurations/FeederConfig.java`, `mechanisms/Feeder.java` | windmill powers (`FEED_POWER`, `UNJAM_POWER`, `HOLD_BACK_POWER`) and the `HOLD_BACK_ON` switch | 4, 8 |
| `configurations/LauncherConfig.java` | the launch speed (`LAUNCH_RPM`) | 8 |
| `configurations/CameraConfig.java`, `HardwareNames` (`USE_*`), `res/xml/teamwebcamcalibrations.xml` | the webcam's size, mount position, calibration, exposure; the HuskyLens's colour ids; switching each camera on | 9 |
| `configurations/FieldConfig.java` (`CELL_*`) | the CELL places and directions, measured on a real field (the HIVE camera needs them) | 9, 11 |
| `configurations/ControlsConfig.java`, `teleop/BioBuzzTeleOp.java` | the gamepad 2 map | 10 |
| `configurations/FieldConfig.java` | every field place | 11 |
| `configurations/FieldCheckConfig.java`, `fieldchecks/FieldCheck11_Mechanisms.java` | the baseline; the camera check place; a check per mechanism | 13 |

## When a step fails

- An OpMode stops at INIT with a red message: read it, then `DEBUGGING.md`.
- "Unable to find a hardware device": go back to steps 1 and 2.
- Something moves the wrong way: step 4 (motors), step 7 (stick directions).
- Still stuck: `TROUBLESHOOTING.md`, then ask a mentor. Write what you found in the team log.
