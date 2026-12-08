package org.firstinspires.ftc.teamcode.biobuzz.fieldchecks;

import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.Disabled;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.CameraConfig;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.FieldCheckConfig;
import org.firstinspires.ftc.teamcode.biobuzz.drive.FieldPaths;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.BatteryMonitor;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.DashboardTelemetry;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.FieldCheckHelper;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.GamepadInput;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.MatchInfo;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.StateTimer;
import org.firstinspires.ftc.teamcode.biobuzz.mechanisms.HiveCamera;
import org.firstinspires.ftc.teamcode.biobuzz.mechanisms.ObjectCamera;

/**
 * MENTORS: you do not need to change this file.
 *
 * FieldCheck12_Camera.java  -  do the cameras work under THESE lights?        ROLE: OpMode (field check)
 *
 * Set the alliance and the upward CELL as in the match (INIT screen; gamepad 1 D-pad
 * left/right switches the alliance). Press PLAY. Two parts, one result:
 * PART 1, HIVE camera (webcam): robot on our launch spot (FieldConfig.LAUNCH_SPOT), facing the
 *   upward CELL. It watches for 1 s after it first sees that CELL. PASS: seen on at least
 *   CAMERA_SEEN_FRACTION of the pictures, and (once calibrated) its field position within
 *   CAMERA_POSE_TOLERANCE_IN of the launch spot. FAIL: not seen in 10 s.
 * PART 2, object camera (HuskyLens): hold a red NECTAR in front of it and press A, then a blue
 *   NECTAR, then a POLLEN. Each must be seen as itself within OBJECT_COLOUR_WAIT_S.
 * A camera switched off in HardwareNames is a WARN ("off"); one FAULTED at INIT is a FAIL.
 * Fixes: docs/CAMERA_GUIDE.md (exposure, mount numbers, training, lighting).
 */
// Hidden from the Driver Station for now (2026-12-08). To bring it back, delete @Disabled.
@Disabled
@TeleOp(name = "Field Check 12: Camera", group = "Field Checks")
public class FieldCheck12_Camera extends OpMode {

    private enum Step { HIVE_CAMERA, RED_NECTAR, BLUE_NECTAR, POLLEN, DONE }

    private static final double MEASURE_S = 1;
    private static final double GIVE_UP_S = 10;

    private Telemetry t;
    private GamepadInput pad;
    private BatteryMonitor battery;
    private HiveCamera hiveCamera;
    private ObjectCamera objectCamera;
    private Step step = Step.HIVE_CAMERA;
    private final StateTimer timer = new StateTimer();
    private boolean seenOnce = false;
    private boolean waitingForColour = false;
    private int pictures = 0;
    private int seenPictures = 0;
    private String hiveGrade = FieldCheckHelper.PASS;
    private String hiveText = "";
    private String objectGrade = FieldCheckHelper.PASS;
    private String objectText = "";

    @Override
    public void init() {
        t = DashboardTelemetry.create(telemetry);
        pad = new GamepadInput(gamepad1);
        battery = new BatteryMonitor(hardwareMap);
        hiveCamera = new HiveCamera(hardwareMap);
        objectCamera = new ObjectCamera(hardwareMap);
    }

    @Override
    public void init_loop() {
        if (pad.isDpadLeftPressed() || pad.isDpadRightPressed()) {
            MatchInfo.switchAlliance();
        }
        hiveCamera.runUpdate();
        t.addLine("Robot on our launch spot, facing the upward CELL. Then PLAY.");
        t.addData("Looking for", "%s CELL %s", MatchInfo.alliance, MatchInfo.getUpCellName());
        t.addData("CELL seen now", hiveCamera.seesUpCell());
        t.update();
    }

    @Override
    public void start() {
        FieldCheckHelper.start("FieldCheck12_Camera", battery.getVoltage());
        timer.reset();
        if (!hiveCamera.isOn()) {
            hiveGrade = FieldCheckHelper.WARN;
            hiveText = "off";
            step = Step.RED_NECTAR;
        } else if (hiveCamera.isFaulted()) {
            hiveGrade = FieldCheckHelper.FAIL;
            hiveText = "FAULTED at INIT";
            step = Step.RED_NECTAR;
        }
        if (!objectCamera.isOn()) {
            objectGrade = FieldCheckHelper.WARN;
            objectText = "off";
        } else if (objectCamera.isFaulted()) {
            objectGrade = FieldCheckHelper.FAIL;
            objectText = "FAULTED at INIT";
        }
    }

    @Override
    public void loop() {
        hiveCamera.runUpdate();
        objectCamera.runUpdate();
        if (step == Step.HIVE_CAMERA) {
            checkHiveCamera();
        } else if (step != Step.DONE) {
            checkColour();
        }
        FieldCheckHelper.show(t, 12);
        t.update();
    }

    // ---- Part 1: the HIVE camera ----
    private void checkHiveCamera() {
        boolean seen = hiveCamera.seesUpCell();
        t.addData("Part 1, HIVE camera", "CELL seen %s, %d of 4 tags", seen, hiveCamera.getTagsSeen());
        if (seen && !seenOnce) {
            seenOnce = true;
            timer.reset();
        }
        if (!seenOnce) {
            if (timer.seconds() >= GIVE_UP_S) {
                hiveGrade = FieldCheckHelper.FAIL;
                hiveText = "CELL not seen in " + GIVE_UP_S + " s";
                step = Step.RED_NECTAR;
            }
            return;
        }
        pictures++;
        if (seen) {
            seenPictures++;
        }
        if (timer.seconds() >= MEASURE_S) {
            gradeHiveCamera();
            step = Step.RED_NECTAR;
        }
    }

    private void gradeHiveCamera() {
        double fraction = (double) seenPictures / pictures;
        hiveText = String.format("seen %.0f%%", fraction * 100);
        if (fraction < FieldCheckConfig.CAMERA_SEEN_FRACTION) {
            hiveGrade = FieldCheckHelper.WARN;
        }
        if (!CameraConfig.WEBCAM_CALIBRATED) {
            hiveGrade = FieldCheckHelper.worse(hiveGrade, FieldCheckHelper.WARN);
            hiveText += ", position not checked (not calibrated)";
            return;
        }
        Pose fromCamera = FieldPaths.fieldPoseFromUpCell(hiveCamera.getRobotXInCellIn(),
                hiveCamera.getRobotYInCellIn(), hiveCamera.getRobotForwardInCellDeg(), MatchInfo.isRed());
        double offIn = FieldPaths.distanceIn(fromCamera, FieldPaths.launchSpot(MatchInfo.isRed()));
        hiveGrade = FieldCheckHelper.worse(hiveGrade, FieldCheckHelper.grade(offIn, FieldCheckConfig.CAMERA_POSE_TOLERANCE_IN));
        hiveText += String.format(", %.1f in from the launch spot", offIn);
    }

    // ---- Part 2: the object camera, one colour at a time ----
    private void checkColour() {
        if (!objectCamera.isOn() || objectCamera.isFaulted()) {
            finish();
            return;
        }
        t.addData("Part 2, object camera", "hold a %s in front of it, then press A", colourName());
        t.addData("Sees", "red NECTAR %s, blue NECTAR %s, POLLEN %s",
                objectCamera.seesRedNectar(), objectCamera.seesBlueNectar(), objectCamera.seesPollen());
        if (!waitingForColour) {
            if (pad.isAPressed()) {
                waitingForColour = true;
                timer.reset();
            }
            return;
        }
        if (seesColour()) {
            nextColour("");
        } else if (timer.seconds() >= FieldCheckConfig.OBJECT_COLOUR_WAIT_S) {
            objectGrade = FieldCheckHelper.FAIL;
            nextColour(colourName() + " not seen ");
        }
    }

    private void nextColour(String problem) {
        objectText += problem;
        waitingForColour = false;
        if (step == Step.RED_NECTAR) {
            step = Step.BLUE_NECTAR;
        } else if (step == Step.BLUE_NECTAR) {
            step = Step.POLLEN;
        } else {
            finish();
        }
    }

    private boolean seesColour() {
        if (step == Step.RED_NECTAR) {
            return objectCamera.seesRedNectar();
        }
        if (step == Step.BLUE_NECTAR) {
            return objectCamera.seesBlueNectar();
        }
        return objectCamera.seesPollen();
    }

    private String colourName() {
        if (step == Step.RED_NECTAR) {
            return "red NECTAR";
        }
        if (step == Step.BLUE_NECTAR) {
            return "blue NECTAR";
        }
        return "POLLEN";
    }

    private void finish() {
        step = Step.DONE;
        if (objectText.isEmpty()) {
            objectText = "all 3 colours seen";
        }
        FieldCheckHelper.record(12, FieldCheckHelper.worse(hiveGrade, objectGrade),
                "HIVE camera: " + hiveText + "; object camera: " + objectText.trim());
    }

    @Override
    public void stop() {
        hiveCamera.runClose();
        FieldCheckHelper.stop();
    }
}
