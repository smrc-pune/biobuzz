package org.firstinspires.ftc.teamcode.biobuzz.auto.routines;

import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import org.firstinspires.ftc.teamcode.biobuzz.Robot;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.AutoConfig;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.FieldConfig;
import org.firstinspires.ftc.teamcode.biobuzz.drive.FieldPaths;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.MatchInfo;

/**
 * STUDENTS: you will change this file.
 *
 * LaunchGardenCollectLaunchLoadingZoneParkRoutine.java  -  launch 4, collect the 4 POLLEN in our
 * GARDEN, launch again.                                                        ROLE: auto routine
 *
 *   GO_TO_LAUNCH_SPOT -> LAUNCH -> GO_TO_GARDEN -> COLLECT -> BACK_TO_LAUNCH_SPOT -> LAUNCH_AGAIN
 *
 * TWO WAYS INTO THE SAME GARDEN, so two names in AutoConfig.Routine use this file:
 *   alongNearWall = true    ..._NEAR_WALL_GARDEN_COLLECT_...       drives along the near wall
 *   alongNearWall = false   ..._ALLIANCE_WALL_GARDEN_COLLECT_...   comes down the alliance wall
 *
 * TIME IS TIGHT: keep AutoConfig.START_DELAY_S near 0. If it gets late, the OpMode's park-by
 * guard stops this routine and parks.
 * LOCKED in the picker until its places are measured (FieldConfig.GARDEN_..._MEASURED).
 */
public class LaunchGardenCollectLaunchLoadingZoneParkRoutine extends AutoRoutine {

    // ==================== 1. STEPS ====================
    private enum Step {
        GO_TO_LAUNCH_SPOT,     // to our launch spot, facing the upward CELL (already there: only turn)
        LAUNCH,                // launch the 4 balls we started with
        GO_TO_GARDEN,          // to the line-up place in front of the GARDEN, facing the POLLEN
        COLLECT,               // intake on, drive straight into the GARDEN
        BACK_TO_LAUNCH_SPOT,   // back out, facing the upward CELL again
        LAUNCH_AGAIN           // intake off, launch what we collected
    }

    private final boolean alongNearWall;
    private Step step = Step.GO_TO_LAUNCH_SPOT;

    public LaunchGardenCollectLaunchLoadingZoneParkRoutine(Robot robot, boolean alongNearWall) {
        super(robot);
        this.alongNearWall = alongNearWall;
    }

    // ==================== 2. THE PLAN (INIT screen, start, park) ====================

    @Override
    public boolean isMeasured() {
        if (alongNearWall) {
            return FieldConfig.GARDEN_NEAR_WALL_MEASURED;
        }
        return FieldConfig.GARDEN_ALLIANCE_WALL_MEASURED;
    }

    @Override
    public String getPlaceText(boolean isRed) {
        return nearWallText(isRed);
    }

    @Override
    public String getPlanText() {
        if (alongNearWall) {
            return "launch 4 > GARDEN along the near wall > launch > park in the LOADING ZONE";
        }
        return "launch 4 > GARDEN down the alliance wall > launch > park in the LOADING ZONE";
    }

    @Override
    public Pose startPose(boolean isRed) {
        return FieldPaths.nearWallStart(isRed);
    }

    /** The park-by guard can stop us in the GARDEN: from there the path must go around the FLOWER. */
    @Override
    public Path parkPath(Pose from, boolean isRed) {
        double toGardenIn = FieldPaths.distanceIn(from, FieldPaths.gardenStop(alongNearWall, isRed));
        double toLaunchSpotIn = FieldPaths.distanceIn(from, FieldPaths.launchSpot(isRed));
        if (toGardenIn < toLaunchSpotIn) {
            return FieldPaths.gardenToLoadingZone(from, isRed);
        }
        return FieldPaths.curveToLoadingZone(from, isRed);
    }

    @Override
    protected void checkMyPaths(boolean isRed) {
        Pose launchSpot = FieldPaths.launchSpotAimed(isRed);
        Pose lineup = FieldPaths.gardenLineup(alongNearWall, isRed);
        Pose stop = FieldPaths.gardenStop(alongNearWall, isRed);
        checkDriveTo("GO_TO_LAUNCH_SPOT", startPose(isRed), launchSpot, isRed);
        checkDriveTo("GO_TO_GARDEN", launchSpot, lineup, isRed);
        checkPath("COLLECT", FieldPaths.collectGarden(lineup, alongNearWall, isRed), isRed);
        checkPath("BACK_TO_LAUNCH_SPOT", FieldPaths.gardenToLaunchSpot(stop, alongNearWall, isRed), isRed);
        checkPath("PARK", parkPath(launchSpot, isRed), isRed);
        checkPath("PARK from the GARDEN", parkPath(stop, isRed), isRed);
    }

    // ==================== 3. EVERY LOOP ====================

    @Override
    public void update() {
        boolean firstLoop = isFirstLoop();
        boolean isRed = MatchInfo.isRed();
        Pose here = robot.drive.getPose();

        switch (step) {
            case GO_TO_LAUNCH_SPOT:
                if (firstLoop) {
                    robot.drive.driveTo(FieldPaths.launchSpotAimed(isRed));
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
                    goToStep(Step.GO_TO_GARDEN, "launched");
                } else if (isTimedOut(AutoConfig.LAUNCH_TIMEOUT_MS)) {
                    stopLaunchOnTimeout();
                    goToStep(Step.GO_TO_GARDEN, "TIMEOUT");
                }
                break;

            case GO_TO_GARDEN:
                if (firstLoop) {
                    robot.drive.driveTo(FieldPaths.gardenLineup(alongNearWall, isRed));
                }
                if (robot.drive.isAtTarget()) {
                    goToStep(Step.COLLECT, "lined up");
                } else if (isTimedOut(AutoConfig.DRIVE_TIMEOUT_MS)) {
                    stopDriveOnTimeout();
                    finish("could not reach the GARDEN");   // do not push on from a wrong place
                }
                break;

            case COLLECT:
                if (firstLoop) {
                    robot.intake.collect();
                    robot.drive.followPath(FieldPaths.collectGarden(here, alongNearWall, isRed));
                }
                if (robot.drive.isPathDone()) {
                    goToStep(Step.BACK_TO_LAUNCH_SPOT, "GARDEN collected");
                } else if (isTimedOut(AutoConfig.COLLECT_TIMEOUT_MS)) {
                    stopDriveOnTimeout();
                    goToStep(Step.BACK_TO_LAUNCH_SPOT, "TIMEOUT");
                }
                break;

            case BACK_TO_LAUNCH_SPOT:                       // the intake stays on: it keeps the balls in
                if (firstLoop) {
                    robot.drive.followPath(FieldPaths.gardenToLaunchSpot(here, alongNearWall, isRed));
                }
                if (robot.drive.isPathDone()) {
                    goToStep(Step.LAUNCH_AGAIN, "at launch spot");
                } else if (isTimedOut(AutoConfig.DRIVE_TIMEOUT_MS)) {
                    stopDriveOnTimeout();
                    finish("could not get back to the launch spot");   // a launch from here would miss
                }
                break;

            case LAUNCH_AGAIN:
                if (firstLoop) {
                    robot.intake.stop();
                    robot.shooter.launch();
                }
                if (!robot.shooter.isLaunching()) {
                    finish("launched again");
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
