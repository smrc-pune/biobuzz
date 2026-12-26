# Camera guide – the HIVE camera and the object camera

The robot can have **two cameras**. Each one is **optional**: the team decides, by strategy,
whether to fit none, one or both. Check them with **Test: HIVE Camera** and **Test: Object Camera** (both work in INIT) and, at
each field, **Field Check 12**.

| Camera | File | Device | Sees | Used for |
| --- | --- | --- | --- | --- |
| HIVE camera | `mechanisms/HiveCamera.java` | A USB webcam (ours: Arducam OV9281). Any webcam works: the code just says "webcam" | The AprilTags under the CELLS (looking up) | Where the robot is on the field, to correct its position before launching (the position fix, below) |
| Object camera | `mechanisms/ObjectCamera.java` | DFRobot HuskyLens, I2C | Red NECTAR, blue NECTAR, yellow POLLEN, by colour | Telemetry and the match log for now; nothing acts on it yet |

BIOBUZZ has AprilTags **only under the CELLS**, facing down; there are none on the walls. So the
camera that finds the robot's position looks **up**.

## Switching a camera on or off

Each camera has a switch in `configurations/HardwareNames.java`:

| Switch | Camera | While it is `false` |
| --- | --- | --- |
| `USE_HIVE_WEBCAM` | HIVE camera (webcam, `hiveCamera`) | The code never looks for it: every OpMode runs without it, telemetry shows "OFF", Field Check 01 skips it, Field Check 12 WARNs "off" |
| `USE_OBJECT_HUSKYLENS` | Object camera (HuskyLens, `objectCamera`) | The same |

Set a switch to `true` once that camera is mounted and in the robot configuration, then deploy.
When a camera is switched on but **not in the configuration** or **not answering** (cable), the
OpMode still starts: that camera is marked FAULTED ("hiveCamera FAULTED: not found ...") with an
ALERT, and everything else works.

**Changed on 2026-12-07:** the name `hiveCamera` used to be the HuskyLens. Now it is the webcam.
In the Robot Controller's configuration: change `hiveCamera`'s type to **Webcam**, and add the
HuskyLens again as **HuskyLens** named `objectCamera`.

---

## HIVE camera (USB webcam)

Do these in order. Each step says how you know it worked.

**1. Plug it in and add it.** USB cable into the Control Hub's USB port (strain-relieve the
cable: a loose USB plug is the most common camera failure). In Configure Robot, under the
Control Hub's USB devices, the webcam appears: name it `hiveCamera` (type Webcam).
*Worked when:* the configuration saves with it.

**2. Check it sees the tags, before our code.** Run the SDK's sample OpMode **Concept: AprilTag**
(copy it from `FtcRobotController/.../external/samples/ConceptAprilTag.java` into TeamCode, set
its webcam name to `hiveCamera`, remove its `@Disabled`). For the Arducam also add
`builder.setStreamFormat(VisionPortal.StreamFormat.MJPEG);` before `builder.build()`. Hold a printed CELL tag (or stand under
a field CELL). *Worked when:* it lists tag ids 30–45.

**3. Pick the picture size.** `CameraConfig.WEBCAM_WIDTH_PX` × `WEBCAM_HEIGHT_PX` MUST be a size
the camera offers, or it stops with "camera ERROR" (FAULTED). The Arducam offers 320 × 240,
640 × 480, 800 × 600, 1280 × 720 and 1280 × 800 (its datasheet). Start with **640 × 480**.
Smaller is faster for the Control Hub but sees tags from less far away. Our code asks for
compressed pictures (MJPEG), because the Arducam sends 640 × 480 only that way. If it says ERROR,
look for the camera's error in the Robot Controller log (it may list the sizes it offers).

**4. Mount it, pointing straight up** at the underside of the HIVE, where nothing blocks its view
when the robot is on the launch spot. Then **measure where it sits** and write it in `CameraConfig`:
`WEBCAM_RIGHT_IN` (+ right of the robot's centre), `WEBCAM_FORWARD_IN` (+ in front),
`WEBCAM_UP_IN` (lens height above the floor). Pointing straight up, the angles are all 0 and the
**bottom** of its picture points to the robot's front; if you mount it turned, set
`WEBCAM_YAW_DEG` (turned left = +). Press INIT again after changing these.

**5. Calibrate the lens.** To measure distances, the SDK needs four lens numbers. They are in
`CameraConfig`, in pixels: `WEBCAM_FOCAL_X_PX`, `WEBCAM_FOCAL_Y_PX` (how strongly the lens magnifies)
and `WEBCAM_CENTRE_X_PX`, `WEBCAM_CENTRE_Y_PX` (the middle of the picture). They belong to **one camera
at one picture size**.
- **A Logitech C270, C310 or C920:** set all four to 0. The SDK knows these cameras.
- **Our Arducam:** the SDK does not know it. The numbers in the file are calibration
  numbers for this camera at 640 × 480, but not yet checked on ours. Keep `WEBCAM_CALIBRATED = false`
  until the tape measure agrees.

First **lock the focus**: turn the lens until tags are sharp at 2–4 ft, then a drop of glue. If the
lens turns later, calibrate again.

*Quick check with a tape measure* (corrects the distance):
1. Hold a full-size CELL tag sheet flat, square to the lens, 36 in away. Read "in away" in
   Test: HIVE Camera.
2. **New focal length = the one now × real distance ÷ distance shown** (example: 560 × 36 ÷ 40 = 504).
3. Type it into both `WEBCAM_FOCAL_...` numbers in the Dashboard (CameraConfig). **Press INIT again**:
   the camera reads them only when it starts.
4. Check at 24 and 60 in. Then type the good number into `CameraConfig.java`: the Dashboard forgets it.

*Full calibration* (needed for the position fix; it also finds the real middle of the picture).
**Watch first:** [FTC AprilTag Camera Calibration](https://www.youtube.com/watch?v=bTcCY3DZM0k) by FTC
Team 7588 (6 minutes). It uses 3DF Zephyr, a Windows program. Our own script does the same job on any
laptop. What is different for us:

1. **The picture OpMode.** Copy the SDK sample `UtilityCameraFrameCapture.java` like in step 2. Set
   `USING_WEBCAM = true`, the webcam name to `hiveCamera`, the size from step 3, and add
   `.setStreamFormat(VisionPortal.StreamFormat.MJPEG)` after its `.setCameraResolution(...)`.
2. **The pattern.** On the laptop, once: `pip install opencv-python numpy`. Then
   `python tools/calibrate_camera.py --pattern pattern.png`. Print it and tape it to something flat, or
   show it full screen on a laptop.
3. **Take 15–20 pictures** (gamepad 1 X). Hold still for each one. The whole pattern must be in every
   picture, large, with no glare. Tilt it left, right, up and down, and put it near each edge too.
4. **Copy them to the laptop** before you run the OpMode again (it writes over them):
   ```
   mkdir pictures
   adb shell "ls /sdcard/VisionPortal-CameraFrameCapture-*.png" | tr -d '\r' | xargs -I{} adb pull {} pictures/
   ```
   On Windows, the Control Hub shows up as a drive over USB: copy them from there.
5. **Work out the numbers:** `python tools/calibrate_camera.py pictures`. It prints four lines for
   `CameraConfig.java`. "DO NOT USE THESE YET" says what was wrong with the pictures: take a new set.
   (With 3DF Zephyr: type its fx, fy, cx, cy into the four numbers.) The SDK's tag finder does not use
   the distortion numbers.
6. Deploy, and do the tape measure check above again. Good? Set `CameraConfig.WEBCAM_CALIBRATED = true`.

*Worked when:* Test: HIVE Camera no longer says "Not calibrated", and the range to a tag matches a tape
measure within an inch or two.

**6. Exposure and gain** (under the lights you will play in). With automatic exposure
(`WEBCAM_EXPOSURE_MS = 0`) moving tags blur. The OV9281 has a **global shutter**: it takes the whole
picture at once, so a short exposure gives sharp tags even while driving. Try `WEBCAM_EXPOSURE_MS`
2–5 and raise `WEBCAM_GAIN` until the tags are seen again. The SDK sample **Concept: AprilTag
Optimize Exposure** helps find good values. The OV9281 is black and white: it cannot see colours,
which is fine (the HuskyLens does colours). A webcam without manual exposure keeps automatic, with
a WARNING.

**7. Check the position it gives.** Test: HIVE Camera, robot under our upward CELL (gamepad 1 D-pad
picks the alliance, B flips which CELL is up). "On the field" is where the camera thinks the robot
is. Put the robot on a known spot (tile seams are every 24 in; the launch spot is in `FieldConfig`)
and compare.
- Wrong by the same amount everywhere: the mount numbers (step 4), or the CELL's place
  (`FieldConfig.CELL_A_X_IN` …, measured on a real field).
- Moving the robot right makes "On the field" go the wrong way, or the heading is off by a fixed
  angle: the CELL's direction, `FieldConfig.CELL_A_FACING_DEG` / `CELL_B_FACING_DEG`
  (the way its tag strip runs, first tag to last), or flip `CameraConfig.CELL_FRAME_MIRRORED`.
- *Worked when:* it is within 2 in of the real spot, from the launch spot and from two other places.

**The CELL tags** (Competition Manual TU06, section 9.9). Each CELL has one sticker with four
AprilTags (36h11 family, 3.25 in), facing down at the tiles. The SDK knows each four as one group
(a "cluster"), so seeing 2 of the 4 is enough, and more tags give a steadier answer:

| Our name | Where on the field | AprilTags | SDK name |
| --- | --- | --- | --- |
| RED CELL A | red CELL, audience side | 34, 35, 36, 37 | RED AUDIENCE |
| RED CELL B | red CELL, opposite the audience | 30, 31, 32, 33 | RED SCORING |
| BLUE CELL A | blue CELL, opposite the audience | 42, 43, 44, 45 | BLUE SCORING |
| BLUE CELL B | blue CELL, audience side | 38, 39, 40, 41 | BLUE AUDIENCE |

BLUE CELL A is the one **opposite** the audience: every BLUE place is the RED place turned half
a turn around the field centre (`FieldConfig`). The camera only uses **our upward CELL** (the one
`MatchInfo` says is up: the operator's TIP button). Another CELL in view is shown as "Other CELL".

**8. The position fix** (`drive/CameraPoseFix.java`, Requirements GR14). In every OpMode that
builds the Robot, when the robot is nearly still and the camera sees our upward CELL clearly, the
robot's **x and y** are corrected from the camera (never the heading). The aim button and the A/B
drive-to buttons then work from the corrected position. If the position was unknown (S1, no Auto
before TeleOp), a good fix makes it known, so A and B work again without "set pose here".
It is strict on purpose: it only fixes once the camera is calibrated (step 5), with the Pinpoint
READY, 2 or more tags seen, a fresh picture, the CELL near, the camera's heading agreeing with the
Pinpoint's, and a jump under 12 in. Each limit is a `FIX_*` number in `CameraConfig`.
- Watch it: `TelemetryConfig.HIVE_CAMERA = true` shows "Camera fix: 3 fixes, last 1.2 in, 4 s ago;
  refused: ...". The match log has a `POSE_FIX` event for each fix and `POSE_FIX_REFUSED` with why.
- Something looks wrong? `CameraConfig.POSE_FIX_ON = false` turns the fix off (the camera keeps
  answering), then fix step 7.

---

## Object camera (HuskyLens)

**Mounting:** where it sees balls in front of the intake. Plug it into a Control Hub I2C port and
add it to the robot configuration as "HuskyLens" named `objectCamera` (`HardwareNames.HUSKYLENS_OBJECT`),
on the bus in the comment. Then set `USE_OBJECT_HUSKYLENS = true` and deploy.

**Training** (on the HuskyLens itself, once per HuskyLens, under lights like the field's). The
HuskyLens gives each colour it learns its own ID, 1, 2, 3, in the order you teach them.
1. Turn the function dial to **Color Recognition**. (The code also selects it at INIT.)
2. Long-press the function button → enable "Learn Multiple".
3. Point it at a **red NECTAR** and press the learn button: it becomes ID 1. Then a **blue NECTAR**
   → 2, then a **POLLEN** (yellow) → 3.
4. Taught them in another order? Change `RED_NECTAR_ID`, `BLUE_NECTAR_ID`, `POLLEN_ID` in `CameraConfig`.

**Check:** Test: Object Camera, hold each ball in front of it: only its own line should say `true`; the
offset is near 0 when the ball is in the middle of the picture (+ = right). Values are read every
`CameraConfig.OBJECT_SAMPLE_MS` (100 ms). Red seen as blue, or nothing seen: teach it again under
better light.

---

## Field Check 12 (at each field, under its lights)

Set the alliance and the upward CELL as in the match, then PLAY.
- **Part 1, HIVE camera:** robot on our launch spot, facing the upward CELL. PASS when it sees that
  CELL on at least 80% of its pictures (`FieldCheckConfig.CAMERA_SEEN_FRACTION`) and, once
  calibrated, its position is within `CAMERA_POSE_TOLERANCE_IN` (4 in) of the launch spot.
- **Part 2, object camera:** hold a red NECTAR in front of it and press A, then a blue NECTAR, then
  a POLLEN. Each must be seen within `OBJECT_COLOUR_WAIT_S` (3 s).

If it fails: HIVE camera not seeing the CELL → exposure, gain and the lights (step 6). Seen but in
the wrong place → steps 4, 5 and 7. Object camera → its training and the lights.
