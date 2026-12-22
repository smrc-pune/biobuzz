package org.firstinspires.ftc.teamcode.biobuzz.testing;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.LauncherConfig;
import org.firstinspires.ftc.teamcode.biobuzz.Robot;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.DashboardTelemetry;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.GamepadInput;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.MatchInfo;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.MatchLogger;

/**
 * STUDENTS: you will change this file.
 *
 * LaunchTest.java  -  test the LAUNCH state machine (feeder + flywheel together).   ROLE: OpMode (test)
 *
 * It builds the whole Robot (the shooter needs the feeder, the launcher and Drive),
 * but the robot does not drive. Put balls in the hopper and the robot where you want to test.
 * CONTROLS (gamepad 1):   A = launch      B = cancel    Y = spin up early
 *                         X = "HIVE tipped" (switches the upward CELL; launching waits TIP_PAUSE_MS)
 *                         D-pad down = stop all mechanisms
 * WHAT TO WATCH: the Launch line goes SPINNING_UP -> FEEDING, back to SPINNING_UP each time
 * the flywheel slows too much ("flywheel too slow"), then IDLE "hopper empty". The "Fed"
 * line counts up to FEED_TOTAL_MS.
 * TO TUNE FEED_TOTAL_MS: launch a full hopper (4 balls). Balls left over: raise it. The
 * windmill keeps turning long after the last ball: lower it (a little spare time is good).
 * Flywheel slows a lot with each ball: check the PIDF and MIN_FEED_RPM in LauncherConfig.
 * TO TUNE THE LAUNCH SPEED: put the robot on our launch spot (FieldConfig.LAUNCH_SPOT), facing
 * the upward CELL. Launch a full hopper (4 balls). Short: raise LauncherConfig.LAUNCH_RPM in the Dashboard (try 100
 * at a time). Long: lower it. Repeat until all 4 go in, then type the number into LauncherConfig.
 * Change MIN_FEED_RPM with it (about 250 below LAUNCH_RPM).
 * THE DROP: each POLLEN slows the flywheel for a moment. Once the flywheel has been up to
 * speed in a launch, each time it falls below the START line (LAUNCH_RPM - SPEED_TOLERANCE_RPM)
 * is one dip: its lowest RPM, the drop (LAUNCH_RPM - lowest) and the recovery time (lowest
 * point -> back at the start line) show on telemetry, and each dip is one DROP event in the
 * match log. Smaller dips cannot stop the windmill, so they are not counted. Two POLLEN close
 * together can make one dip. Use the biggest drop in docs/LAUNCH_SEQUENCE_GUIDE.md, section 5.1.
 * Every launch number, how they work together, the tuning order: docs/LAUNCH_SEQUENCE_GUIDE.md.
 */
@TeleOp(name = "Test: Launch Sequence", group = "Tests")
public class LaunchTest extends OpMode {

    private Telemetry t;
    private GamepadInput pad;
    private Robot robot;

    // ---- The drop: how far each POLLEN slows the flywheel (see the comment above) ----
    // A dip less than this far below the start line is noise (the speed reading moves in
    // steps of about 40 RPM), not a POLLEN: it is not counted.
    private static final double DROP_NOISE_RPM = 25;
    private boolean wasLaunching = false;
    private boolean reachedSpeed = false;   // up to speed at least once in this launch
    private boolean inDip = false;
    private double dipLowestRpm = 0;
    private final ElapsedTime sinceLowest = new ElapsedTime();   // recovery time: from the lowest point
    private int launchNumber = 0;
    private int dropCount = 0;              // dips in this launch
    private double biggestDrop = 0;         // in this launch
    private String dropsText = "";          // "4210 (-290) 0.42 s | ..." for telemetry

    @Override
    public void init() {
        t = DashboardTelemetry.create(telemetry);
        pad = new GamepadInput(gamepad1);
        robot = new Robot(hardwareMap);
    }

    @Override
    public void start() {
        robot.startMatch("LaunchTest", 0);   // 0 = no match clock; still writes a match log
        robot.drive.setStartingPoseFacingAway();
    }

    @Override
    public void loop() {
        boolean launch = pad.isAPressed();
        boolean cancel = pad.isBPressed();
        boolean spinUp = pad.isYPressed();
        boolean tipped = pad.isXPressed();
        boolean stopAll = pad.isDpadDownPressed();

        if (launch) {
            robot.shooter.launch();
        }
        if (cancel) {
            robot.shooter.cancelLaunch();
        }
        if (spinUp) {
            robot.shooter.spinUp();
        }
        if (tipped) {
            MatchInfo.markHiveTipped();
        }
        if (stopAll) {
            robot.stopMechanisms();
        }
        robot.update();
        watchDrops();

        t.addLine("A = launch   B = cancel   Y = spin up   X = HIVE tipped   D-pad down = stop all");
        t.addData("isLaunching()", robot.shooter.isLaunching());
        t.addData("LAUNCH_RPM", "%.0f", LauncherConfig.LAUNCH_RPM);
        showDrops();
        robot.addTelemetry(t);
        t.update();
    }

    /** Every loop: follow the flywheel's speed during a launch and find each dip. */
    private void watchDrops() {
        boolean launching = robot.shooter.isLaunching();
        if (launching && !wasLaunching) {   // a new launch
            launchNumber++;
            dropCount = 0;
            biggestDrop = 0;
            dropsText = "";
            reachedSpeed = false;
            inDip = false;
        }
        if (launching) {
            double rpm = robot.shooter.getRpm();
            if (!reachedSpeed) {
                reachedSpeed = robot.shooter.isUpToSpeed();   // the first spin-up is not a dip
            } else if (!inDip) {
                if (rpm < startLineRpm()) {
                    inDip = true;
                    dipLowestRpm = rpm;
                    sinceLowest.reset();
                }
            } else {
                if (rpm < dipLowestRpm) {
                    dipLowestRpm = rpm;
                    sinceLowest.reset();
                }
                if (robot.shooter.isUpToSpeed()) {   // back at the start line
                    finishDip(sinceLowest.seconds());
                }
            }
        } else if (wasLaunching && inDip) {
            finishDip(-1);   // the launch ended before the flywheel came back
        }
        wasLaunching = launching;
    }

    /** Feeding may start at or above this speed (Launcher.isUpToSpeed()). */
    private double startLineRpm() {
        return LauncherConfig.LAUNCH_RPM - LauncherConfig.SPEED_TOLERANCE_RPM;
    }

    /** A dip is over: count it, and write one DROP event. recoverySeconds -1 = never came back. */
    private void finishDip(double recoverySeconds) {
        inDip = false;
        if (dipLowestRpm > startLineRpm() - DROP_NOISE_RPM) {
            return;   // noise, not a POLLEN
        }
        dropCount++;
        double drop = LauncherConfig.LAUNCH_RPM - dipLowestRpm;
        biggestDrop = Math.max(biggestDrop, drop);
        String windmillStopped = "no";
        if (dipLowestRpm < LauncherConfig.MIN_FEED_RPM) {
            windmillStopped = "yes";   // below the stop line: "flywheel too slow"
        }
        String recovery = "never";
        if (recoverySeconds >= 0) {
            recovery = String.format("%.2f s", recoverySeconds);
        }
        String text = String.format("%.0f (-%.0f) %s", dipLowestRpm, drop, recovery);
        if (dropsText.isEmpty()) {
            dropsText = text;
        } else {
            dropsText = dropsText + " | " + text;
        }
        MatchLogger.event("DROP", String.format(
                "launch=%d dip=%d lowest_rpm=%.0f drop=%.0f recovery_s=%.2f windmill_stopped=%s"
                        + " launch_rpm=%.0f start_line=%.0f min_feed_rpm=%.0f p=%.3f f=%.3f battery_v=%.1f",
                launchNumber, dropCount, dipLowestRpm, drop, recoverySeconds, windmillStopped,
                LauncherConfig.LAUNCH_RPM, startLineRpm(), LauncherConfig.MIN_FEED_RPM,
                LauncherConfig.SPEED_P, LauncherConfig.SPEED_F, robot.battery.getVoltage()));
    }

    /** The dips of the newest launch, and what the biggest one means (LAUNCH_SEQUENCE_GUIDE 5.1). */
    private void showDrops() {
        if (launchNumber == 0) {
            return;
        }
        if (dropCount == 0) {
            t.addData("Drops (launch " + launchNumber + ")", "none below the start line yet");
            return;
        }
        t.addData("Drops (launch " + launchNumber + ")", dropsText);
        double gap = startLineRpm() - LauncherConfig.MIN_FEED_RPM;
        String meaning = "smaller than the gap: no stops";
        if (biggestDrop > gap) {
            meaning = "bigger than the gap: the windmill may stop";
        }
        t.addData("Biggest drop", "%.0f RPM, gap %.0f: %s", biggestDrop, gap, meaning);
    }

    @Override
    public void stop() {
        robot.endMatch();
    }
}
