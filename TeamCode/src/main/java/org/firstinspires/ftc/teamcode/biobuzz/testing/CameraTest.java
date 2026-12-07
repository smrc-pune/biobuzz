package org.firstinspires.ftc.teamcode.biobuzz.testing;

import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.CameraConfig;
import org.firstinspires.ftc.teamcode.biobuzz.drive.FieldPaths;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.DashboardTelemetry;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.GamepadInput;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.MatchInfo;
import org.firstinspires.ftc.teamcode.biobuzz.mechanisms.HiveCamera;
import org.firstinspires.ftc.teamcode.biobuzz.mechanisms.ObjectCamera;

/**
 * STUDENTS: you will change this file.
 *
 * CameraTest.java  -  see what both cameras see.                               ROLE: OpMode (test)
 *
 * It works in INIT too (cameras are not actuators), so you can check them before PLAY.
 * Gamepad 1: D-pad left/right = switch alliance; B = flip which CELL is up.
 * WHAT TO WATCH:
 *   HIVE camera (webcam): put the robot under our upward CELL. "Tags" counts its 4 tags. "On the
 *   field" is where the camera thinks the robot is: compare it with where it really is (tile
 *   seams are every 24 in). Wrong? docs/CAMERA_GUIDE.md, "Check the position".
 *   Object camera (HuskyLens): hold a red NECTAR, a blue NECTAR, a POLLEN in front of it; each
 *   should show up as itself. Wrong one? the ids in CameraConfig, or teach it again.
 * A camera that is switched off in HardwareNames shows "OFF".
 */
@TeleOp(name = "Test: Camera", group = "Tests")
public class CameraTest extends OpMode {

    private Telemetry t;
    private GamepadInput pad;
    private HiveCamera hiveCamera;
    private ObjectCamera objectCamera;

    @Override
    public void init() {
        t = DashboardTelemetry.create(telemetry);
        pad = new GamepadInput(gamepad1);
        hiveCamera = new HiveCamera(hardwareMap);
        objectCamera = new ObjectCamera(hardwareMap);
    }

    @Override
    public void init_loop() {
        showCameras();
    }

    @Override
    public void loop() {
        showCameras();
    }

    private void showCameras() {
        if (pad.isDpadLeftPressed() || pad.isDpadRightPressed()) {
            MatchInfo.switchAlliance();
        }
        if (pad.isBPressed()) {
            MatchInfo.markHiveTipped();
        }
        hiveCamera.runUpdate();
        objectCamera.runUpdate();

        t.addLine("--- HIVE camera (webcam) ---");
        t.addData("Looking for", "%s CELL %s (%s)", MatchInfo.alliance, MatchInfo.getUpCellName(), HiveCamera.upCellSdkName());
        t.addData("State", "%s, %.0f fps", hiveCamera.getCameraState(), hiveCamera.getFps());
        t.addData("Tags", "%d of 4, %.0f in away, %+.0f deg", hiveCamera.getTagsSeen(), hiveCamera.getRangeIn(), hiveCamera.getBearingDeg());
        t.addData("Under the CELL", "x %+.1f in, y %+.1f in, front %.0f deg", hiveCamera.getRobotXInCellIn(),
                hiveCamera.getRobotYInCellIn(), hiveCamera.getRobotForwardInCellDeg());
        if (hiveCamera.seesUpCell()) {
            Pose onField = FieldPaths.fieldPoseFromUpCell(hiveCamera.getRobotXInCellIn(),
                    hiveCamera.getRobotYInCellIn(), hiveCamera.getRobotForwardInCellDeg(), MatchInfo.isRed());
            t.addData("On the field", "x %.1f in, y %.1f in, heading %.0f deg", onField.x(), onField.y(), Math.toDegrees(onField.heading()));
        }
        t.addData("Other CELL in view", hiveCamera.getOtherCellSeen());
        t.addData("Picture age", "%.0f ms", hiveCamera.getAgeMs());
        if (!CameraConfig.WEBCAM_CALIBRATED) {
            t.addLine("Not calibrated (CameraConfig.WEBCAM_CALIBRATED): distances are rough.");
        }
        hiveCamera.addTelemetry(t);

        t.addLine("--- Object camera (HuskyLens) ---");
        t.addData("red NECTAR", "%s, offset %+.0f px", objectCamera.seesRedNectar(), objectCamera.getOffsetPx(CameraConfig.RED_NECTAR_ID));
        t.addData("blue NECTAR", "%s, offset %+.0f px", objectCamera.seesBlueNectar(), objectCamera.getOffsetPx(CameraConfig.BLUE_NECTAR_ID));
        t.addData("POLLEN", "%s, offset %+.0f px", objectCamera.seesPollen(), objectCamera.getOffsetPx(CameraConfig.POLLEN_ID));
        objectCamera.addTelemetry(t);
        t.update();
    }

    @Override
    public void stop() {
        hiveCamera.runClose();
    }
}
