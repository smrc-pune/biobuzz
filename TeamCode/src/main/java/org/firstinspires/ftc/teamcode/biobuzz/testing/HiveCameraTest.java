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

/**
 * STUDENTS: you will change this file.
 *
 * HiveCameraTest.java  -  see what the HIVE camera (webcam) sees.             ROLE: OpMode (test)
 *
 * It works in INIT too (cameras are not actuators), so you can check it before PLAY.
 * Gamepad 1: D-pad left/right = switch alliance; B = flip which CELL is up.
 * WHAT TO WATCH: put the robot under our upward CELL. "Tags" counts its 4 tags. "On the
 * field" is where the camera thinks the robot is: compare it with where it really is (tile
 * seams are every 24 in). Wrong? docs/CAMERA_GUIDE.md, "Check the position".
 * Switched off in HardwareNames (USE_HIVE_WEBCAM)? It shows "OFF".
 * The HuskyLens has its own test: "Test: Object Camera".
 */
@TeleOp(name = "Test: HIVE Camera", group = "Tests")
public class HiveCameraTest extends OpMode {

    private Telemetry t;
    private GamepadInput pad;
    private HiveCamera hiveCamera;

    @Override
    public void init() {
        t = DashboardTelemetry.create(telemetry);
        pad = new GamepadInput(gamepad1);
        hiveCamera = new HiveCamera(hardwareMap);
    }

    @Override
    public void init_loop() {
        showCamera();
    }

    @Override
    public void loop() {
        showCamera();
    }

    private void showCamera() {
        if (pad.isDpadLeftPressed() || pad.isDpadRightPressed()) {
            MatchInfo.switchAlliance();
        }
        if (pad.isBPressed()) {
            MatchInfo.markHiveTipped();
        }
        hiveCamera.runUpdate();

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
        t.update();
    }

    @Override
    public void stop() {
        hiveCamera.runClose();
    }
}
