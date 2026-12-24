# Debugging – what is wrong?

## The 6 questions (ask them in this order)

1. **What does the screen say?** The header lines (alliance, time, loop ms, battery, FIELD/ROBOT,
   heading, S1/S2; intake, launcher, up CELL, tips), any **ALERT**, any **WARNING** line.
2. **What state is it in, and why?** Each state machine shows its state and seconds in it.
   Turn on `TelemetryConfig.HISTORY` (off at first) to see its "last change (reason)" and the 4 before it.
3. **Was the command given?** Follow the loop: the button is read once in `handleDriver()` /
   `handleOperator()` → the subsystem method (`robot.shooter.launch()`) → the state machine or mechanism.
4. **Was it refused?** A WARNING says why (position unknown, already launching, FAULTED).
5. **Does the hardware do what it is told?** Test the one part alone: `Test: Parts`, then
   `Test: Intake` / `Feeder` / `Launcher` / `Camera` / `Launch` / `Drive`.
6. **Is it a number?** Every tunable number is in `configurations/`. Change it live in the
   Dashboard (http://192.168.43.1:8080/dash); type good values back into the file.

## Run tests from FTC Dashboard

You can start any test from a laptop, not only from the Driver Station. This helps in the
pits: one person watches the numbers and graphs on a big screen while another changes them.

1. Join the robot's Wi-Fi and open **http://192.168.43.1:8080/dash**.
2. In the **OpMode** box, pick the test from the list: `Robot Check`, `Test: Parts`,
   `Test: Flywheel Speed`, `Field Check 05: Spin`, ... (the same names as on the Driver Station).
3. Press **INIT**, then **START**. Press **STOP** to end it. Stop on the Driver Station
   works too.
4. Read the **Telemetry** box: it shows the same lines as the Driver Station.
   The **Field** box draws the robot. The **Graph** box plots numbers (`launcher_rpm`,
   `launcher_target_rpm`, `loop_ms`, `battery_v`).
5. Change numbers in the **Configuration** box while the test runs (see `TUNING.md`,
   "Mechanism tuning").

**The gamepad.** Every test is driven with gamepad 1. Two ways:
- Keep using the gamepad on the Driver Station. It works even when the Dashboard
  started the test.
- Or plug a gamepad into the laptop, and press **Start + A** on it (Start + B for gamepad 2).
  Use only one of the two at a time. (Not tried on our robot yet: if it does not work,
  use the Driver Station gamepad.)

**Rules.**
- Someone stands by the robot, ready to press STOP, every time. The laptop may be far away.
- Only in the pits and at practice. In a match, the Driver Station runs the robot, and
  no laptop joins the robot's Wi-Fi.
- Live Configuration changes are lost when the app restarts. Type good values back into
  the file.
- `HardwareNames` is not in the Configuration box on purpose: names are `final`.
  Change that file and deploy.

## ALERTs

| ALERT | Means | Fix |
| --- | --- | --- |
| `SLOW LOOP: average .. ms, worst .. ms` | The loop is slow; driving feels laggy | Fewer telemetry lines (`TelemetryConfig`), then bulk reads (`LLD.md` section 14) |
| `LOW BATTERY .. V` | The battery sagged under 9 V | Fresh battery; retire one that sags every time |
| `PINPOINT ...: robot-centric. Y when READY` | Pinpoint fault or restart | Cable and mount; then Y; set pose here for assists |
| `HEADING JUMP .. deg: robot-centric` | The heading changed impossibly fast | Pinpoint cable / power dip; Y facing away |
| `<mechanism> FAULTED: <reason>` | An error inside that mechanism (often a cable) | Check its cable and name; `Test: Parts` |
| `hiveCamera FAULTED: no pictures ...` or `camera ERROR` | The webcam stopped (USB cable), or the picture size is wrong | USB cable; `CameraConfig.WEBCAM_WIDTH_PX` (`CAMERA_GUIDE.md`). The camera fix stops until the next INIT |
| `LAUNCHER TIMEOUT: .. of .. RPM` | The flywheel never reached its speed | Battery; `LauncherConfig` PIDF and `TICKS_PER_REV` (`Tuning: Flywheel PIDF`, `PIDF_TUNING.md`) |
| `LOG OFF: ...` | The match log could not be written | Free storage; it never stops the robot |

## Symptoms

| Symptom | Likely causes | In the log | Fix |
| --- | --- | --- | --- |
| Field-centric suddenly rotated | Pinpoint reset, an accidental Y, heading jump | `PINPOINT:` event, `ALERT:HEADING JUMP`, a `CHANGE:Drive` heading event | Secure the Pinpoint cable; check for a voltage dip then; Y facing away |
| Field-centric slowly rotated | Gyro calibration at INIT, mounting | Heading creeps while still | Hands off in INIT; Y; remount; Field Check 03 |
| "Unable to find a hardware device with name ..." at INIT | A name in `HardwareNames` doesn't match the robot configuration | – | Fix the name or the configuration; check the hub and port in the comment |
| "DRIVE NOT SET UP" at INIT | `pedro/Constants.java` is still the Quickstart stub | – | Drive tuning (`PEDRO_TUNING.md`) |
| A or B (assists) only buzz | Position unknown (S1), or the path would hit the HIVE | `WARN:Drive: ... refused` | Set pose here in our reset corner, or stop under our upward CELL so the HIVE camera fixes the position |
| The robot suddenly thinks it is somewhere else, near the HIVE | A wrong camera fix | `POSE_FIX` events and their size | `CameraConfig.POSE_FIX_ON = false` for now; then `CAMERA_GUIDE.md` step 7 |
| The camera never fixes the position | One of the limits | `POSE_FIX_REFUSED:<reason>`; telemetry "Camera fix" (`TelemetryConfig.HIVE_CAMERA`) | The reason says which: calibration, tags, range, headings differ, jump too big |
| Auto fine at home, off at the event | Different tile grip | Field Check 07–09 vs baseline | Use the measured deceleration; adjust end poses |
| Auto ends early or skips a step | A step timed out | `TIMEOUT:<step>` events | Longer timeout in `AutoConfig`, or fix what was slow |
| Launch stops with POLLEN left; windmill stops after every POLLEN | `flywheel too slow` then `spin-up timeout` (flywheel can't recover), or `hopper empty` (`FEED_TOTAL_MS` too short) | the `CHANGE:Launch` events, `launcher_rpm` vs target | `LAUNCH_SEQUENCE_GUIDE.md`, section 7 |
| Launches short or long | Not on our launch spot, wrong upward CELL (aim), low battery | `up_cell_a`, pose, `launcher_rpm` vs target, `battery_v` at each `LAUNCH` | Launch from the launch spot (driver's A); press TIP at every tip; retune `LAUNCH_RPM`; fresh battery |
| Laggy, jerky driving | Slow loop | `worst_loop_ms` spikes | See SLOW LOOP above |
| Log ends early (no `# END`) | Crash, power loss | The last voltage reading | Robot Controller log for the crash; power connectors |
| A button does nothing | Read twice in one loop | – | Read each button once into a `boolean` |

When you find a new symptom, add a row here.
