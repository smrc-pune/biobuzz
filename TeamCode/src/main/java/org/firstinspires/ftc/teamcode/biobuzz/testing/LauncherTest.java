package org.firstinspires.ftc.teamcode.biobuzz.testing;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.robotcore.internal.system.AppUtil;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.HardwareNames;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.LauncherConfig;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.BatteryMonitor;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.DashboardTelemetry;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.FieldDrawing;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.GamepadInput;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.MatchLogger;
import org.firstinspires.ftc.teamcode.biobuzz.mechanisms.Launcher;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * STUDENTS: you will change this file.
 *
 * LauncherTest.java  -  test the FLYWHEEL by itself, and tune its speed.        ROLE: OpMode (test)
 *
 * CONTROLS (gamepad 1):   A = spin up to LAUNCH_RPM    Y = idle speed    B = stop
 * Change LAUNCH_RPM, IDLE_RPM, TICKS_PER_REV or the PIDF in the Dashboard while it spins:
 * the Launcher uses the new numbers at once.
 * STEP BY STEP: docs/PIDF_TUNING.md. First get SPEED_F, P and I from "Tuning: Flywheel PIDF".
 * WHAT TO WATCH: RPM should reach the target within about a second and stay there
 * ("READY"). Open the Dashboard's Graph view: launcher_rpm and launcher_target_rpm.
 * SPIN-UP TIME: start from stopped (B), then press A. "Spin-up time" counts how long the flywheel
 * takes to get within SPEED_TOLERANCE_RPM of LAUNCH_RPM (what a launch waits for). Over
 * SPIN_UP_TIMEOUT_MS, a real launch would stop with LAUNCHER TIMEOUT.
 * TOP RPM: the fastest RPM from A until SETTLE_SECONDS after the target is reached. Above the
 * target = overshoot (P too high).
 * THE LOG: each run is one SPIN_UP event in the match log, with the PIDF, the time, the top RPM
 * and the battery. The DATA rows have the RPM 20 times a second (docs/MATCH_LOGS.md).
 * The same run is also one row in /sdcard/FIRST/data/biobuzz-tuning/spin_up.csv, which is never
 * deleted (match logs are, after LogConfig.KEEP_FILES), so runs can be compared over weeks.
 * A file with older columns is renamed (..._old_<date>.csv) and a new one started.
 *   Slow to reach it, or sags after each ball -> raise LauncherConfig.SPEED_F, then SPEED_P.
 *   Overshoots and wobbles -> lower SPEED_P.
 *   RPM reads about double or half of what it should -> TICKS_PER_REV is wrong.
 * To tune LAUNCH_RPM itself, use "Test: Launch Sequence" (it feeds real balls) from our
 * launch spot.
 */
@TeleOp(name = "Test: Flywheel Speed", group = "Tests")
public class LauncherTest extends OpMode {

    private Telemetry t;
    private GamepadInput pad;
    private BatteryMonitor battery;
    private Launcher launcher;

    // Spin-up timing: starts when A is pressed. One run ends SETTLE_SECONDS after the target is
    // reached (to catch any overshoot), or when A, Y, B or STOP is pressed first.
    private static final double SETTLE_SECONDS = 2.0;
    private final ElapsedTime spinUpTimer = new ElapsedTime();
    private boolean timing = false;
    private int runNumber = 0;
    private double startRpm = 0;
    private double startVolts = 0;
    private double secondsToTarget = -1;   // -1 = not reached yet
    private double maxRpm = 0;             // the fastest RPM in this run
    private double minVolts = 0;           // the lowest battery voltage in this run (it drops while the motor speeds up)

    // The spin-up log: one row per run, kept apart from the match logs (Log Viewer reads every
    // file in biobuzz-logs as a match log).
    private static final File SPIN_UP_FILE =
            new File(AppUtil.FIRST_FOLDER, "data/biobuzz-tuning/spin_up.csv");
    private static final String SPIN_UP_HEADER = "date,run,end,battery_v,battery_min_v,"
            + "motor,ticks_per_rev,speed_p,speed_i,speed_d,speed_f,"
            + "target_rpm,from_rpm,time_s,spin_up_timeout_s,max_rpm,overshoot_rpm";
    private String logStatus = "";

    @Override
    public void init() {
        t = DashboardTelemetry.create(telemetry);
        pad = new GamepadInput(gamepad1);
        battery = new BatteryMonitor(hardwareMap);
        launcher = new Launcher(hardwareMap);   // ONLY the launcher; nothing moves
    }

    @Override
    public void start() {
        MatchLogger.start("LauncherTest", battery.getVoltage());
    }

    @Override
    public void loop() {
        boolean spinUp = pad.isAPressed();
        boolean idle = pad.isYPressed();
        boolean stop = pad.isBPressed();

        if (spinUp) {
            finishRun("A pressed again");
            launcher.spinUp();
            startRun();
        }
        if (idle) {
            finishRun("idle (Y)");
            launcher.idle();
        }
        if (stop) {
            finishRun("stopped (B)");
            launcher.runStop();
        }
        launcher.runUpdate();
        if (timing) {
            watchRun();
        }
        writeLogRow();

        t.addLine("A = spin up   Y = idle   B = stop");
        t.addData("LAUNCH_RPM", "%.0f", LauncherConfig.LAUNCH_RPM);
        t.addData("getRpm() / getTargetRpm()", "%.0f / %.0f", launcher.getRpm(), launcher.getTargetRpm());
        t.addData("isUpToSpeed()", launcher.isUpToSpeed());
        t.addData("isFaulted()", launcher.isFaulted());
        showRun();
        t.addData("Battery", "%.1f V", battery.getVoltage());
        launcher.addTelemetry(t);
        FieldDrawing.graph("launcher_rpm", launcher.getRpm());
        FieldDrawing.graph("launcher_target_rpm", launcher.getTargetRpm());
        FieldDrawing.send();
        t.update();
    }

    /** A was pressed: start a new run. */
    private void startRun() {
        spinUpTimer.reset();
        timing = true;
        runNumber++;
        startRpm = launcher.getRpm();
        startVolts = battery.getVoltage();
        minVolts = startVolts;
        secondsToTarget = -1;
        maxRpm = 0;
    }

    /** Every loop of a run: when the flywheel first gets close enough, and the top RPM. */
    private void watchRun() {
        double seconds = spinUpTimer.seconds();
        if (secondsToTarget < 0 && launcher.isUpToSpeed()) {
            secondsToTarget = seconds;
        }
        maxRpm = Math.max(maxRpm, launcher.getRpm());
        minVolts = Math.min(minVolts, battery.getVoltage());

        boolean settled = secondsToTarget >= 0 && seconds >= secondsToTarget + SETTLE_SECONDS;
        if (settled) {
            finishRun("done");
        }
    }

    /** End the run (if one is going) and write it to the log as one SPIN_UP event. */
    private void finishRun(String how) {
        if (!timing) {
            return;
        }
        timing = false;
        double target = launcher.getTargetRpm();
        MatchLogger.event("SPIN_UP", String.format(
                "run=%d end=%s p=%.3f i=%.4f d=%.3f f=%.3f target=%.0f from_rpm=%.0f time_s=%.2f"
                        + " max_rpm=%.0f overshoot=%.0f battery_v=%.1f min_battery_v=%.1f",
                runNumber, how, LauncherConfig.SPEED_P, LauncherConfig.SPEED_I, LauncherConfig.SPEED_D,
                LauncherConfig.SPEED_F, target, startRpm, secondsToTarget,
                maxRpm, maxRpm - target, startVolts, minVolts));
        writeSpinUpRow(how, target);
    }

    /** One row in spin_up.csv for this run. The header is written once. */
    private void writeSpinUpRow(String how, double target) {
        String date = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
        String row = String.format(Locale.US,
                "%s,%d,%s,%.2f,%.2f,%s,%.0f,%.3f,%.4f,%.3f,%.3f,%.0f,%.0f,%.2f,%.2f,%.0f,%.0f",
                date, runNumber, how.replace(",", ";"), startVolts, minVolts,
                HardwareNames.MOTOR_LAUNCHER, LauncherConfig.TICKS_PER_REV,
                LauncherConfig.SPEED_P, LauncherConfig.SPEED_I, LauncherConfig.SPEED_D, LauncherConfig.SPEED_F,
                target, startRpm, secondsToTarget, LauncherConfig.SPIN_UP_TIMEOUT_MS / 1000.0,
                maxRpm, maxRpm - target);
        try {
            File folder = SPIN_UP_FILE.getParentFile();
            if (folder != null && !folder.isDirectory()) {
                folder.mkdirs();
            }
            String moved = moveOldLogAside();
            boolean isNew = !SPIN_UP_FILE.exists();
            try (FileWriter writer = new FileWriter(SPIN_UP_FILE, true)) {   // true = add to the end
                if (isNew) {
                    writer.write(SPIN_UP_HEADER + "\n");
                }
                writer.write(row + "\n");
            }
            logStatus = "run " + runNumber + " written to " + SPIN_UP_FILE.getPath() + moved;
        } catch (IOException e) {
            logStatus = "NOT written: " + e.getMessage();
        }
    }

    /**
     * A spin_up.csv with different columns (from an older version of this test) is renamed, so
     * every row in the file matches its header. Returns a note for the telemetry ("" = nothing moved).
     */
    private String moveOldLogAside() throws IOException {
        if (!SPIN_UP_FILE.exists()) {
            return "";
        }
        String header;
        try (BufferedReader reader = new BufferedReader(new FileReader(SPIN_UP_FILE))) {
            header = reader.readLine();
        }
        if (SPIN_UP_HEADER.equals(header)) {
            return "";
        }
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        File old = new File(SPIN_UP_FILE.getParentFile(), "spin_up_old_" + stamp + ".csv");
        if (!SPIN_UP_FILE.renameTo(old)) {
            throw new IOException("could not rename the old log (other columns) to " + old.getName());
        }
        return " (the old file, with other columns, is now " + old.getName() + ")";
    }

    /** One DATA row: the RPM and the target (from the Launcher), the run, the PIDF and the battery. */
    private void writeLogRow() {
        if (!MatchLogger.isRowDue()) {
            return;
        }
        launcher.addLogData();
        MatchLogger.value("run", timing ? runNumber : 0);
        MatchLogger.value("speed_p", LauncherConfig.SPEED_P);
        MatchLogger.value("speed_i", LauncherConfig.SPEED_I);
        MatchLogger.value("speed_f", LauncherConfig.SPEED_F);
        MatchLogger.value("battery_v", battery.getVoltage());
        MatchLogger.endRow();
    }

    private void showRun() {
        if (runNumber == 0) {
            t.addData("Spin-up time", "press B, wait, then A");
            return;
        }
        String time;
        if (secondsToTarget >= 0) {
            time = String.format("%.2f s", secondsToTarget);
        } else if (timing) {
            time = String.format("%.1f s so far...", spinUpTimer.seconds());
        } else {
            time = "not reached";
        }
        t.addData("Run " + runNumber + " spin-up time", "%s (from %.0f rpm)", time, startRpm);
        t.addData("Top RPM", "%.0f (%+.0f vs target)", maxRpm, maxRpm - launcher.getTargetRpm());
        if (timing && secondsToTarget >= 0) {
            t.addLine("Watching for overshoot...");
        } else if (!timing) {
            t.addLine("Run " + runNumber + " saved in the log");
        }
        if (!logStatus.isEmpty()) {
            t.addData("Log", logStatus);
        }
        double limit = LauncherConfig.SPIN_UP_TIMEOUT_MS / 1000.0;
        boolean tooSlow = (secondsToTarget > limit) || (secondsToTarget < 0 && timing && spinUpTimer.seconds() > limit);
        if (tooSlow) {
            t.addLine(String.format("CHECK: slower than SPIN_UP_TIMEOUT_MS (%.1f s): a launch would time out", limit));
        }
    }

    @Override
    public void stop() {
        finishRun("STOP");
        launcher.runStop();
        MatchLogger.stop("");
    }
}
