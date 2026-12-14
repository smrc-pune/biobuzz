package org.firstinspires.ftc.teamcode.biobuzz.testing;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;

import org.firstinspires.ftc.robotcore.internal.system.AppUtil;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.HardwareNames;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.LauncherConfig;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.BatteryMonitor;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.GamepadInput;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * FlywheelPidfTuning.java  -  measure the flywheel's top speed, get its PIDF. ROLE: OpMode (tuning)
 * A one-time job on a new robot (or a changed flywheel). Step by step: docs/PIDF_TUNING.md.
 *
 * CONTROLS (gamepad 1):   X = run at full power and measure    B = stop
 * Wait until "Top speed" stops rising (about 3 s), then press B.
 *
 * It drives the motor directly (not through Launcher): full power, no speed control, and it
 * keeps the highest speed it sees. From it, REV's formulas give the PIDF numbers
 * (docs.revrobotics.com/first-global/fgc-pid):
 *   F = 32767 / top speed in ticks per second,  P = 0.1 x F,  I = 0.1 x P,  D = 0.
 * Type them into LauncherConfig (SPEED_F, SPEED_P, SPEED_I, SPEED_D), then check the
 * speed with "Test: Flywheel".
 *
 * Use a charged battery: the top speed, and so F, depends on it.
 *
 * LOG: each measurement (B after X, or STOP) adds one row to
 *   /sdcard/FIRST/data/biobuzz-tuning/pidf_tuning.csv
 * date, battery (before, and lowest at full power), motor, TICKS_PER_REV, top speed, and
 * the numbers. Not in biobuzz-logs:
 * Log Viewer reads every file there as a match log.
 */
@TeleOp(name = "Tuning: Flywheel PIDF", group = "Tuning")
public class FlywheelPidfTuning extends OpMode {

    private static final File LOG_FILE =
            new File(AppUtil.FIRST_FOLDER, "data/biobuzz-tuning/pidf_tuning.csv");
    private static final String LOG_HEADER = "date,battery_v,battery_min_v,motor,ticks_per_rev,"
            + "top_ticks_per_s,top_rpm,speed_p,speed_i,speed_d,speed_f";

    private DcMotorEx flywheel;
    private BatteryMonitor battery;
    private GamepadInput pad;
    private boolean running = false;
    private double topTicksPerSecond = 0;
    private double startVolts = 0;      // before full power
    private double lowestVolts = 0;     // the battery sags at full power: keep the lowest
    private String logStatus = "";

    @Override
    public void init() {
        flywheel = hardwareMap.get(DcMotorEx.class, HardwareNames.MOTOR_LAUNCHER);
        if (HardwareNames.MOTOR_LAUNCHER_REVERSED) {
            flywheel.setDirection(DcMotor.Direction.REVERSE);
        } else {
            flywheel.setDirection(DcMotor.Direction.FORWARD);
        }
        flywheel.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);   // the encoder is still read
        flywheel.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        battery = new BatteryMonitor(hardwareMap);
        pad = new GamepadInput(gamepad1);
    }

    @Override
    public void loop() {
        boolean measure = pad.isXPressed();
        boolean stop = pad.isBPressed();

        if (measure && !running) {
            running = true;
            topTicksPerSecond = 0;   // a new measurement
            startVolts = battery.getVoltage();
            lowestVolts = startVolts;
            logStatus = "";
            flywheel.setPower(1.0);
        }
        if (stop && running) {
            running = false;
            flywheel.setPower(0);
            writeLogRow();
        }

        double ticksPerSecond = Math.abs(flywheel.getVelocity());
        if (running) {
            topTicksPerSecond = Math.max(topTicksPerSecond, ticksPerSecond);
            lowestVolts = Math.min(lowestVolts, battery.getVoltage());
        }

        telemetry.addLine("X = full power and measure    B = stop");
        telemetry.addData("Running", running);
        telemetry.addData("Speed now", "%.0f ticks/s = %.0f RPM",
                ticksPerSecond, toRpm(ticksPerSecond));
        if (topTicksPerSecond > 0) {
            double f = 32767.0 / topTicksPerSecond;
            double p = 0.1 * f;
            double i = 0.1 * p;
            telemetry.addData("Top speed", "%.0f ticks/s = %.0f RPM",
                    topTicksPerSecond, toRpm(topTicksPerSecond));
            telemetry.addLine("Type into LauncherConfig:");
            telemetry.addData("SPEED_F", "%.2f", f);
            telemetry.addData("SPEED_P", "%.2f", p);
            telemetry.addData("SPEED_I", "%.2f", i);
            telemetry.addData("SPEED_D", "0");
            telemetry.addData("Battery", "%.1f V before, %.1f V lowest", startVolts, lowestVolts);
            if (!logStatus.isEmpty()) {
                telemetry.addData("Log", logStatus);
            }
        } else {
            telemetry.addData("Top speed", "not measured yet: press X");
        }
        telemetry.update();
    }

    @Override
    public void stop() {
        flywheel.setPower(0);
        if (running) {
            writeLogRow();   // stopped from the Driver Station instead of B: keep the measurement
        }
    }

    /** One row in pidf_tuning.csv for this measurement. The header is written once. */
    private void writeLogRow() {
        if (topTicksPerSecond <= 0) {
            logStatus = "nothing measured, not written";
            return;
        }
        double f = 32767.0 / topTicksPerSecond;
        double p = 0.1 * f;
        double i = 0.1 * p;
        String date = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
        String row = String.format(Locale.US, "%s,%.2f,%.2f,%s,%.0f,%.0f,%.0f,%.2f,%.2f,0,%.2f",
                date, startVolts, lowestVolts, HardwareNames.MOTOR_LAUNCHER,
                LauncherConfig.TICKS_PER_REV,
                topTicksPerSecond, toRpm(topTicksPerSecond), p, i, f);
        try {
            File folder = LOG_FILE.getParentFile();
            if (folder != null && !folder.isDirectory()) {
                folder.mkdirs();
            }
            boolean isNew = !LOG_FILE.exists();
            try (FileWriter writer = new FileWriter(LOG_FILE, true)) {   // true = add to the end
                if (isNew) {
                    writer.write(LOG_HEADER + "\n");
                }
                writer.write(row + "\n");
            }
            logStatus = "written to " + LOG_FILE.getPath();
        } catch (IOException e) {
            logStatus = "NOT written: " + e.getMessage();
        }
    }

    private double toRpm(double ticksPerSecond) {
        return ticksPerSecond * 60.0 / LauncherConfig.TICKS_PER_REV;
    }
}
