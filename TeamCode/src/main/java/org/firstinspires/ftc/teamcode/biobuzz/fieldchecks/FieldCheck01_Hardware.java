package org.firstinspires.ftc.teamcode.biobuzz.fieldchecks;

import com.qualcomm.hardware.dfrobot.HuskyLens;
import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.hardware.lynx.LynxModule;
import com.qualcomm.robotcore.eventloop.opmode.Disabled;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.HardwareDevice;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
import org.firstinspires.ftc.robotcore.external.navigation.VoltageUnit;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.FieldCheckConfig;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.HardwareNames;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.BatteryMonitor;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.DashboardTelemetry;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.FieldCheckHelper;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.StateTimer;

/**
 * MENTORS: you do not need to change this file.
 *
 * FieldCheck01_Hardware.java  -  is every device there and answering?         ROLE: OpMode (field check)
 *
 * The robot does NOTHING. PASS when: every name in HardwareNames.ALL_DEVICES is found
 * (each missing one is listed), both hubs answer, the Pinpoint is READY and the object camera
 * (HuskyLens) answers. A camera switched off in HardwareNames (USE_...) is not checked: it
 * shows "off". The webcam is only looked for here (Test: HIVE Camera shows it working).
 * It uses hardwareMap.tryGet(...), so a missing device is listed, not a crash.
 * Press PLAY and wait 2 seconds.
 */
// Hidden from the Driver Station for now (2026-12-08). To bring it back, delete @Disabled.
@Disabled
@TeleOp(name = "Field Check 01: Hardware", group = "Field Checks")
public class FieldCheck01_Hardware extends OpMode {

    private static final double WAIT_S = 2;   // give the Pinpoint time to report READY

    private Telemetry t;
    private BatteryMonitor battery;
    private GoBildaPinpointDriver pinpoint;
    private final StateTimer timer = new StateTimer();
    private boolean done = false;

    @Override
    public void init() {
        t = DashboardTelemetry.create(telemetry);
        battery = new BatteryMonitor(hardwareMap);
        pinpoint = hardwareMap.tryGet(GoBildaPinpointDriver.class, HardwareNames.PINPOINT);
        t.addLine("Field Check 01: the robot does nothing. Press PLAY.");
        t.update();
    }

    @Override
    public void start() {
        FieldCheckHelper.start("FieldCheck01_Hardware", battery.getVoltage());
        timer.reset();
    }

    @Override
    public void loop() {
        if (pinpoint != null) {
            pinpoint.update();
        }
        if (!done && timer.seconds() >= WAIT_S) {
            done = true;
            check();
        }
        if (!done) {
            t.addLine("checking...");
        }
        FieldCheckHelper.show(t, 1);
        t.update();
    }

    private void check() {
        String missing = "";
        for (String name : HardwareNames.ALL_DEVICES) {
            if (!HardwareNames.isSwitchedOff(name) && hardwareMap.tryGet(HardwareDevice.class, name) == null) {
                missing += name + " ";
            }
        }
        int hubsAnswering = 0;
        for (LynxModule hub : hardwareMap.getAll(LynxModule.class)) {
            if (!hub.isNotResponding() && hub.getInputVoltage(VoltageUnit.VOLTS) > 0) {
                hubsAnswering++;
            }
        }
        String pinpointStatus = "MISSING";
        if (pinpoint != null) {
            pinpointStatus = pinpoint.getDeviceStatus().toString();
        }
        boolean huskyLensOk = true;   // a camera that is switched off is not checked
        String huskyLensText = "off";
        if (HardwareNames.USE_OBJECT_HUSKYLENS) {
            HuskyLens huskyLens = hardwareMap.tryGet(HuskyLens.class, HardwareNames.HUSKYLENS_OBJECT);
            huskyLensOk = huskyLens != null && huskyLens.knock();
            huskyLensText = "NO ANSWER";
            if (huskyLensOk) {
                huskyLensText = "answers";
            }
        }

        boolean pass = missing.isEmpty() && hubsAnswering >= FieldCheckConfig.EXPECTED_HUBS
                && pinpointStatus.equals("READY") && huskyLensOk;
        String webcamText = "off";
        if (HardwareNames.USE_HIVE_WEBCAM) {
            webcamText = "MISSING";
            if (hardwareMap.tryGet(WebcamName.class, HardwareNames.WEBCAM_HIVE) != null) {
                webcamText = "found";
            }
        }
        String text = "hubs " + hubsAnswering + " of " + FieldCheckConfig.EXPECTED_HUBS
                + ", Pinpoint " + pinpointStatus + ", object camera " + huskyLensText
                + ", HIVE webcam " + webcamText;
        if (!missing.isEmpty()) {
            text = "MISSING: " + missing + "; " + text;
        }
        if (pass) {
            FieldCheckHelper.record(1, FieldCheckHelper.PASS, text);
        } else {
            FieldCheckHelper.record(1, FieldCheckHelper.FAIL, text);
        }
    }

    @Override
    public void stop() {
        FieldCheckHelper.stop();
    }
}
