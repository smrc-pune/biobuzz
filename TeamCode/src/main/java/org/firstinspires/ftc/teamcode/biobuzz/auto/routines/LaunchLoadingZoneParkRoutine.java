package org.firstinspires.ftc.teamcode.biobuzz.auto.routines;

import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import org.firstinspires.ftc.teamcode.biobuzz.Robot;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.AutoConfig;
import org.firstinspires.ftc.teamcode.biobuzz.drive.FieldPaths;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.MatchInfo;

/**
 * STUDENTS: you will change this file.
 *
 * LaunchLoadingZoneParkRoutine.java  -  our normal Autonomous.                 ROLE: auto routine
 * Picked with AutoConfig.Routine.AUDIENCE_WALL_START_LAUNCH_LOADING_ZONE_PARK.
 *
 *   GO_TO_LAUNCH_SPOT -> LAUNCH -> (the OpMode parks)
 *
 * EACH STEP: on its first loop it STARTS something (a drive, a launch); then it CHECKS whether
 * that is done; then it checks its TIMEOUT (AutoConfig), so one jam does not waste all of Auto.
 */
public class LaunchLoadingZoneParkRoutine extends AutoRoutine {

    // ==================== 1. STEPS ====================
    private enum Step {
        GO_TO_LAUNCH_SPOT,   // to our launch spot, facing the upward CELL (already there: only turn)
        LAUNCH               // launch the 4 balls we started with
    }

    private Step step = Step.GO_TO_LAUNCH_SPOT;

    public LaunchLoadingZoneParkRoutine(Robot robot) {
        super(robot);
    }

    // ==================== 2. THE PLAN (INIT screen, start, park) ====================

    @Override
    public String getPlaceText(boolean isRed) {
        if (isRed) {
            return "back on the AUDIENCE WALL";
        }
        return "back on the wall OPPOSITE THE AUDIENCE";   // BLUE is turned half a turn
    }

    @Override
    public String getPlanText() {
        return "launch 4 > park in the LOADING ZONE";
    }

    @Override
    public Pose startPose(boolean isRed) {
        return FieldPaths.audienceWallStart(isRed);
    }

    @Override
    public Path parkPath(Pose from, boolean isRed) {
        return FieldPaths.curveToLoadingZone(from, isRed);   // a line would hit the HIVE box
    }

    @Override
    protected void checkMyPaths(boolean isRed) {
        Pose launchSpot = FieldPaths.launchSpotAimed(isRed);
        checkDriveTo("GO_TO_LAUNCH_SPOT", startPose(isRed), launchSpot, isRed);
        checkPath("PARK", parkPath(launchSpot, isRed), isRed);
    }

    // ==================== 3. EVERY LOOP ====================

    @Override
    public void update() {
        boolean firstLoop = isFirstLoop();

        switch (step) {
            case GO_TO_LAUNCH_SPOT:
                if (firstLoop) {
                    robot.drive.driveTo(FieldPaths.launchSpotAimed(MatchInfo.isRed()));
                }
                if (robot.drive.isAtTarget()) {
                    goToStep(Step.LAUNCH, "at launch spot");
                } else if (isTimedOut(AutoConfig.DRIVE_TIMEOUT_MS)) {
                    stopDriveOnTimeout();
                    goToStep(Step.LAUNCH, "TIMEOUT");
                }
                break;

            case LAUNCH:
                if (firstLoop) {
                    robot.shooter.launch();
                }
                if (!robot.shooter.isLaunching()) {
                    finish("launched");
                } else if (isTimedOut(AutoConfig.LAUNCH_TIMEOUT_MS)) {
                    stopLaunchOnTimeout();
                    finish("launch TIMEOUT");
                }
                break;
        }
    }

    // ==================== 4. BOOKKEEPING ====================

    private void goToStep(Step newStep, String reason) {
        stepChanged(step, newStep, reason);
        step = newStep;
    }

    @Override
    public String getStepName() {
        return step.toString();
    }
}
