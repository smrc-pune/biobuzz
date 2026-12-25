package org.firstinspires.ftc.teamcode.biobuzz.auto;

import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.teamcode.biobuzz.Robot;
import org.firstinspires.ftc.teamcode.biobuzz.auto.routines.AutoRoutine;
import org.firstinspires.ftc.teamcode.biobuzz.auto.routines.LaunchGardenCollectLaunchLoadingZoneParkRoutine;
import org.firstinspires.ftc.teamcode.biobuzz.auto.routines.LaunchLoadingZoneParkRoutine;
import org.firstinspires.ftc.teamcode.biobuzz.auto.routines.LoadingZoneParkRoutine;
import org.firstinspires.ftc.teamcode.biobuzz.auto.routines.WaitHiveTipLaunchLoadingZoneParkRoutine;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.AutoConfig;
import org.firstinspires.ftc.teamcode.biobuzz.drive.FieldPaths;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.DashboardTelemetry;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.FieldDrawing;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.GamepadInput;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.MatchClock;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.MatchInfo;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.MatchLogger;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.PoseMemory;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.StateLog;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.StateTimer;

/**
 * STUDENTS: you will change makeRoutine() in this file when you add a routine.
 *
 * BioBuzzAuto.java  -  the 30-second Autonomous (stage S3).                     ROLE: OpMode
 * PATTERN: a step list (enum Step + switch), laid out like a state machine.
 *
 *   WAIT_DELAY -> RUN_ROUTINE -> PARK -> DONE
 *
 * This file is the same for EVERY routine: the delay, the path checks, the park and the log.
 * What the robot does in RUN_ROUTINE is in auto/routines/ (one file for each routine).
 * At AutoConfig.PARK_BY_S, whatever is running, the robot goes to PARK.
 *
 * AT THE FIELD, in INIT, gamepad 1:  D-pad left/right = alliance,  D-pad up/down = routine.
 * Then READ THE SCREEN: it says where to put the robot, shows the plan, and checks every path
 * (stays on our side, misses the HIVE). PLACE THE ROBOT EXACTLY at the start position:
 * a wrong start is the most common cause of a bad Autonomous.
 *
 * TO ADD A ROUTINE: docs/AUTO_GUIDE.md, "Adding a routine".
 */
@Autonomous(name = "BioBuzz Auto", group = "BioBuzz", preselectTeleOp = "BioBuzz TeleOp")
public class BioBuzzAuto extends OpMode {

    // ==================== 1. STEPS ====================
    private enum Step {
        WAIT_DELAY,        // wait AutoConfig.START_DELAY_S (to stay out of our partner's way)
        RUN_ROUTINE,       // the chosen routine does its own steps (auto/routines/)
        PARK,              // stop the mechanisms, drive into our LOADING ZONE (PARK points)
        DONE               // hold still until the end of AUTO
    }

    private Telemetry t;
    private GamepadInput driver;
    private Robot robot;
    private AutoRoutine routine;                    // the one that will run
    private AutoConfig.Routine routineName;         // its name (AutoConfig.ROUTINE when it was made)
    private Step step = Step.WAIT_DELAY;
    private boolean stepStarted = false;            // false until a step's first loop has run
    private final StateTimer stepTimer = new StateTimer();
    private final StateLog log = new StateLog("Auto");

    // ==================== 2. WHICH ROUTINE ====================

    /** ADD A ROUTINE HERE: one "case" for each name in AutoConfig.Routine. */
    private AutoRoutine makeRoutine(AutoConfig.Routine name) {
        switch (name) {
            case ALLIANCE_WALL_START_LOADING_ZONE_PARK:
                return new LoadingZoneParkRoutine(robot);
            case NEAR_WALL_START_LAUNCH_NEAR_WALL_GARDEN_COLLECT_LAUNCH_LOADING_ZONE_PARK:
                return new LaunchGardenCollectLaunchLoadingZoneParkRoutine(robot, true);
            case NEAR_WALL_START_LAUNCH_ALLIANCE_WALL_GARDEN_COLLECT_LAUNCH_LOADING_ZONE_PARK:
                return new LaunchGardenCollectLaunchLoadingZoneParkRoutine(robot, false);
            case FAR_WALL_START_WAIT_HIVE_TIP_LAUNCH_LOADING_ZONE_PARK:
                return new WaitHiveTipLaunchLoadingZoneParkRoutine(robot);
            case NEAR_WALL_START_LAUNCH_LOADING_ZONE_PARK:
            default:
                return new LaunchLoadingZoneParkRoutine(robot);
        }
    }

    /**
     * INIT: D-pad up/down goes through the list and skips the LOCKED routines (places not measured
     * yet). The Dashboard changes the same value; a locked one there becomes the first routine.
     */
    private void pickRoutine() {
        AutoConfig.Routine[] all = AutoConfig.Routine.values();
        int number = AutoConfig.ROUTINE.ordinal();
        int move = 0;
        if (driver.isDpadDownPressed()) {
            move = 1;
        } else if (driver.isDpadUpPressed()) {
            move = all.length - 1;   // one back, going around the end of the list
        }
        if (move != 0) {
            number = (number + move) % all.length;
            while (!makeRoutine(all[number]).isMeasured()) {
                number = (number + move) % all.length;   // always ends: the first routine is never locked
            }
        } else if (!makeRoutine(all[number]).isMeasured()) {
            number = 0;
        }
        AutoConfig.ROUTINE = all[number];
        if (routine == null || routineName != AutoConfig.ROUTINE) {
            routineName = AutoConfig.ROUTINE;
            routine = makeRoutine(routineName);
        }
    }

    // ==================== 3. THE OPMODE ====================

    @Override
    public void init() {
        t = DashboardTelemetry.create(telemetry);
        driver = new GamepadInput(gamepad1);
        robot = new Robot(hardwareMap);
        MatchInfo.resetForNewMatch();   // a new match: the HIVE as set up, no TIPS
        PoseMemory.clear();             // TeleOp must not use the last match's pose
        robot.shooter.holdPreloads();   // the ONLY move allowed in INIT (rule G304)
        pickRoutine();
    }

    /** INIT screen: how many routines the picker skips because their places are not measured. */
    private int countLockedRoutines() {
        int locked = 0;
        for (AutoConfig.Routine name : AutoConfig.Routine.values()) {
            if (!makeRoutine(name).isMeasured()) {
                locked++;
            }
        }
        return locked;
    }

    @Override
    public void init_loop() {
        if (driver.isDpadLeftPressed() || driver.isDpadRightPressed()) {
            MatchInfo.switchAlliance();
        }
        pickRoutine();
        routine.checkPaths(MatchInfo.isRed());

        t.addData("Alliance (D-pad left/right)", MatchInfo.alliance);
        t.addData("Routine " + (routineName.ordinal() + 1) + " of " + AutoConfig.Routine.values().length
                + " (D-pad up/down)", routineName);
        if (countLockedRoutines() > 0) {
            t.addLine(countLockedRoutines() + " locked: places not measured (FieldConfig ..._MEASURED)");
        }
        t.addData("PLACE ROBOT", routine.getPlaceText(MatchInfo.isRed()));
        t.addData("Plan", routine.getPlanText());
        t.addData("Start delay", AutoConfig.START_DELAY_S + " s   (set in AutoConfig)");
        t.addData("Up CELL at start", MatchInfo.getUpCellName());
        if (routine.getPathWarnings().isEmpty()) {
            t.addLine("Paths: all on our side and clear of the HIVE");
        } else {
            t.addLine("!!! PATH WARNING: " + routine.getPathWarnings() + " - check FieldConfig !!!");
        }
        if (!routine.getPathNotes().isEmpty()) {
            t.addLine(routine.getPathNotes());
        }
        t.addData("Battery", "%.1f V", robot.battery.getVoltage());
        FieldDrawing.send();
        t.update();
    }

    @Override
    public void start() {
        // The routine the INIT screen showed is the one that runs, whatever the Dashboard does now.
        robot.startMatch("BioBuzzAuto", MatchClock.AUTO_S, "routine=" + routineName
                + " delay_s=" + AutoConfig.START_DELAY_S);
        robot.drive.setAlliance(MatchInfo.isRed());
        robot.drive.setStartingPose(routine.startPose(MatchInfo.isRed()));
        if (!routine.getPathWarnings().isEmpty()) {
            MatchLogger.event("AUTO_PATH_OFFSIDE", routine.getPathWarnings());
        }
        goToStep(Step.WAIT_DELAY, "PLAY");
    }

    @Override
    public void loop() {
        // PARK-BY GUARD: always PARK in time, whatever step is running (rule 10.5).
        if (robot.clock.secondsSinceStart() > AutoConfig.PARK_BY_S && step.ordinal() < Step.PARK.ordinal()) {
            MatchLogger.event("PARK_BY", step + " " + routine.getStepName());
            goToStep(Step.PARK, "park-by time");
        }
        runStep();
        robot.update();
        PoseMemory.save(robot.drive.getPose());   // every loop, so TeleOp has it even if Auto is cut short

        t.addData("Step", step + String.format("  (%.1f s)", stepTimer.seconds()));
        if (step == Step.RUN_ROUTINE) {
            routine.addTelemetry(t);
        } else if (!log.getLastChange().isEmpty()) {
            t.addData("Auto last change", log.getLastChange());
        }
        robot.addTelemetry(t);
        t.update();
    }

    @Override
    public void stop() {
        robot.endMatch();
        PoseMemory.save(robot.drive.getPose());   // TeleOp starts from here (pose known: S2)
    }

    // ==================== 4. THE STEPS ====================

    private void runStep() {
        boolean firstLoop = !stepStarted;
        stepStarted = true;

        switch (step) {
            case WAIT_DELAY:
                if (stepTimer.seconds() >= AutoConfig.START_DELAY_S) {
                    goToStep(Step.RUN_ROUTINE, "delay over");
                }
                break;

            case RUN_ROUTINE:
                if (firstLoop) {
                    routine.begin();
                }
                routine.update();
                if (routine.isFinished()) {
                    goToStep(Step.PARK, routine.getFinishReason());
                }
                break;

            case PARK:
                if (firstLoop) {
                    robot.stopMechanisms();
                    startParking();
                }
                if (robot.drive.isPathDone()) {
                    goToStep(Step.DONE, "parked");
                } else if (stepTimer.isTimeUp(AutoConfig.PARK_TIMEOUT_MS)) {
                    robot.drive.holdHere();
                    MatchLogger.event("TIMEOUT", step.toString());
                    goToStep(Step.DONE, "TIMEOUT");
                }
                break;

            case DONE:
                // Pedro holds the robot where the last path ended.
                break;
        }
    }

    /** Drive the routine's park path from where the robot REALLY is. */
    private void startParking() {
        boolean isRed = MatchInfo.isRed();
        Pose here = robot.drive.getPose();
        if (FieldPaths.isAlreadyAt(here, routine.parkPlace(isRed))) {
            robot.drive.holdHere();   // already parked: no path (Pedro refuses a line of zero length)
            return;
        }
        Path park = routine.parkPath(here, isRed);
        if (!FieldPaths.avoidsHive(park)) {
            MatchLogger.event("PATH_WARNING", "PARK hits the HIVE from here");   // it still drives
        }
        robot.drive.followPath(park);
    }

    // ==================== 5. BOOKKEEPING ====================

    private void goToStep(Step newStep, String reason) {
        log.record(step, newStep, reason);
        step = newStep;
        stepStarted = false;
        stepTimer.reset();
    }
}
