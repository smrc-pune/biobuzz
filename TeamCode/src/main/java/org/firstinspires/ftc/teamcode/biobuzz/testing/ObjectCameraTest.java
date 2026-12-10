package org.firstinspires.ftc.teamcode.biobuzz.testing;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.CameraConfig;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.DashboardTelemetry;
import org.firstinspires.ftc.teamcode.biobuzz.mechanisms.ObjectCamera;

/**
 * STUDENTS: you will change this file.
 *
 * ObjectCameraTest.java  -  see what the object camera (HuskyLens) sees.      ROLE: OpMode (test)
 *
 * It works in INIT too (cameras are not actuators), so you can check it before PLAY.
 * No buttons.
 * WHAT TO WATCH: hold a red NECTAR, a blue NECTAR, a POLLEN in front of it; each should show
 * up as itself, and only itself. Wrong one? the ids in CameraConfig, or teach it again
 * (docs/CAMERA_GUIDE.md).
 * Switched off in HardwareNames (USE_OBJECT_HUSKYLENS)? It shows "OFF".
 * The webcam has its own test: "Test: HIVE Camera".
 */
@TeleOp(name = "Test: Object Camera", group = "Tests")
public class ObjectCameraTest extends OpMode {

    private Telemetry t;
    private ObjectCamera objectCamera;

    @Override
    public void init() {
        t = DashboardTelemetry.create(telemetry);
        objectCamera = new ObjectCamera(hardwareMap);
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
        objectCamera.runUpdate();

        t.addData("red NECTAR", "%s, offset %+.0f px", objectCamera.seesRedNectar(), objectCamera.getOffsetPx(CameraConfig.RED_NECTAR_ID));
        t.addData("blue NECTAR", "%s, offset %+.0f px", objectCamera.seesBlueNectar(), objectCamera.getOffsetPx(CameraConfig.BLUE_NECTAR_ID));
        t.addData("POLLEN", "%s, offset %+.0f px", objectCamera.seesPollen(), objectCamera.getOffsetPx(CameraConfig.POLLEN_ID));
        objectCamera.addTelemetry(t);
        t.update();
    }
}
