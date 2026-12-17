package org.firstinspires.ftc.teamcode.biobuzz.testing;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.internal.system.AppUtil;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.HardwareNames;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.LauncherConfig;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.BatteryMonitor;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.GamepadInput;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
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
 * Start from stopped. Wait until "Top speed" stops rising (about 3 s), then press B.
 *
 * It drives the motor directly (not through Launcher): full power, no speed control, and it
 * keeps the highest speed it sees. From it:
 *   F = 32767 / top speed in ticks per second (REV's formula, docs.revrobotics.com/first-global/fgc-pid).
 *   P = 0.1 x F is REV's STARTING point only. It is usually far too low: the TrialBot needed
 *       P 30 (REV gave 1.3), goBILDA's StarterBot uses 40. Find P with "Test: Flywheel Speed".
 *   I = 0 and D = 0. REV says I = 0.1 x P, but on the TrialBot any I made the flywheels
 *       overshoot and stay too fast.
 * Type them into LauncherConfig (SPEED_F, SPEED_P, SPEED_I, SPEED_D), then tune P with
 * "Test: Flywheel Speed".
 *
 * FULL-POWER TIME: how long the flywheel takes from X to LAUNCH_RPM at full power. No PIDF can
 * get there faster, so this is the shortest spin-up time possible. SPIN_UP_TIMEOUT_MS must be
 * longer than it (with room for a weaker battery). If it is long, a higher IDLE_RPM between
 * launches helps more than any PIDF.
 *
 * BATTERY: the top speed, and so F, depends on it. Use a charged battery. It shows the voltage
 * before X, and the lowest and highest while the motor runs (it drops as the motor speeds up).
 *
 * LOG: each measurement (B after X, or STOP) adds one row to
 *   /sdcard/FIRST/data/biobuzz-tuning/pidf_tuning.csv
 * date, battery (before, lowest, highest), motor, TICKS_PER_REV, top speed, full-power time,
 * and the numbers. Not in biobuzz-logs: Log Viewer reads every file there as a match log.
 * A file with older columns is renamed (..._old_<date>.csv) and a new one started.
 */
@TeleOp(name = "Tuning: Flywheel PIDF", group = "Tuning")
public class FlywheelPidfTuning extends OpMode {

    private static final File LOG_FILE =
            new File(AppUtil.FIRST_FOLDER, "data/biobuzz-tuning/pidf_tuning.csv");
    private static final String LOG_HEADER = "date,battery_v,battery_min_v,battery_max_v,"
            + "motor,ticks_per_rev,top_ticks_per_s,top_rpm,launch_rpm,full_power_s,"
            + "speed_p,speed_i,speed_d,speed_f";

    private DcMotorEx flywheel;
    private BatteryMonitor battery;
    private GamepadInput pad;
    private boolean running = false;
    private double topTicksPerSecond = 0;
    private double startVolts = 0;      // before full power
    private double lowestVolts = 0;     // the battery sags at full power: keep the lowest
    private double highestVolts = 0;    // and the highest

    // Full-power time: from X until the flywheel reaches LAUNCH_RPM. -1 = not reached yet.
    private final ElapsedTime fullPowerTimer = new ElapsedTime();
    private double launchRpm = 0;       // LAUNCH_RPM when X was pressed
    private double fullPowerSeconds = -1;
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

        double ticksPerSecond = Math.abs(flywheel.getVelocity());

        if (measure && !running) {
            running = true;
            topTicksPerSecond = 0;   // a new measurement
            startVolts = battery.getVoltage();
            lowestVolts = startVolts;
            highestVolts = startVolts;
            launchRpm = LauncherConfig.LAUNCH_RPM;
            fullPowerSeconds = -1;
            logStatus = "";
            flywheel.setPower(1.0);
            fullPowerTimer.reset();
        }
        if (stop && running) {
            running = false;
            flywheel.setPower(0);
            writeLogRow();
        }

        if (running) {
            topTicksPerSecond = Math.max(topTicksPerSecond, ticksPerSecond);
            double volts = battery.getVoltage();
            lowestVolts = Math.min(lowestVolts, volts);
            highestVolts = Math.max(highestVolts, volts);
            if (fullPowerSeconds < 0 && toRpm(ticksPerSecond) >= launchRpm) {
                fullPowerSeconds = fullPowerTimer.seconds();
            }
        }

        telemetry.addLine("X = full power and measure (from stopped)    B = stop");
        telemetry.addData("Running", running);
        telemetry.addData("Speed now", "%.0f ticks/s = %.0f RPM",
                ticksPerSecond, toRpm(ticksPerSecond));
        if (topTicksPerSecond > 0) {
            double f = 32767.0 / topTicksPerSecond;
            double p = 0.1 * f;
            telemetry.addData("Top speed", "%.0f ticks/s = %.0f RPM",
                    topTicksPerSecond, toRpm(topTicksPerSecond));
            showFullPowerTime();
            telemetry.addLine("Type into LauncherConfig:");
            telemetry.addData("SPEED_F", "%.2f", f);
            telemetry.addData("SPEED_P", "%.2f to start; raise it in Test: Flywheel Speed", p);
            telemetry.addData("SPEED_I", "0 (I makes a flywheel overshoot)");
            telemetry.addData("SPEED_D", "0");
            telemetry.addData("Battery", "%.1f V before, %.1f V lowest, %.1f V highest",
                    startVolts, lowestVolts, highestVolts);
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

    /** The full-power time to LAUNCH_RPM: the fastest any PIDF can spin up. */
    private void showFullPowerTime() {
        String caption = "Full power to " + Math.round(launchRpm) + " RPM";
        if (fullPowerSeconds >= 0) {
            telemetry.addData(caption, "%.2f s", fullPowerSeconds);
            telemetry.addLine("  No PIDF is faster. SPIN_UP_TIMEOUT_MS must be longer (now "
                    + Math.round(LauncherConfig.SPIN_UP_TIMEOUT_MS) + ").");
            if (fullPowerSeconds * 1000 > LauncherConfig.SPIN_UP_TIMEOUT_MS) {
                telemetry.addData("CHECK", "longer than SPIN_UP_TIMEOUT_MS: a launch from stopped will time out");
            }
        } else if (running) {
            telemetry.addData(caption, "%.1f s so far", fullPowerTimer.seconds());
        } else {
            telemetry.addData(caption, "NOT reached: LAUNCH_RPM is above the top speed");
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
        String date = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
        String row = String.format(Locale.US,
                "%s,%.2f,%.2f,%.2f,%s,%.0f,%.0f,%.0f,%.0f,%.2f,%.2f,0,0,%.2f",
                date, startVolts, lowestVolts, highestVolts, HardwareNames.MOTOR_LAUNCHER,
                LauncherConfig.TICKS_PER_REV,
                topTicksPerSecond, toRpm(topTicksPerSecond),
                launchRpm, fullPowerSeconds, p, f);
        try {
            File folder = LOG_FILE.getParentFile();
            if (folder != null && !folder.isDirectory()) {
                folder.mkdirs();
            }
            String moved = moveOldLogAside();
            boolean isNew = !LOG_FILE.exists();
            try (FileWriter writer = new FileWriter(LOG_FILE, true)) {   // true = add to the end
                if (isNew) {
                    writer.write(LOG_HEADER + "\n");
                }
                writer.write(row + "\n");
            }
            logStatus = "written to " + LOG_FILE.getPath() + moved;
        } catch (IOException e) {
            logStatus = "NOT written: " + e.getMessage();
        }
    }

    /**
     * A log file with different columns (from an older version of this OpMode) is renamed, so
     * every row in the file matches its header. Returns a note for the telemetry ("" = nothing moved).
     */
    private String moveOldLogAside() throws IOException {
        if (!LOG_FILE.exists()) {
            return "";
        }
        String header;
        try (BufferedReader reader = new BufferedReader(new FileReader(LOG_FILE))) {
            header = reader.readLine();
        }
        if (LOG_HEADER.equals(header)) {
            return "";
        }
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        File old = new File(LOG_FILE.getParentFile(), "pidf_tuning_old_" + stamp + ".csv");
        if (!LOG_FILE.renameTo(old)) {
            throw new IOException("could not rename the old log (other columns) to " + old.getName());
        }
        return " (the old file, with other columns, is now " + old.getName() + ")";
    }

    private double toRpm(double ticksPerSecond) {
        return ticksPerSecond * 60.0 / LauncherConfig.TICKS_PER_REV;
    }
}
