package org.firstinspires.ftc.teamcode.biobuzz.auto.routines;

import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import org.firstinspires.ftc.teamcode.biobuzz.Robot;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.AutoConfig;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.FieldConfig;
import org.firstinspires.ftc.teamcode.biobuzz.drive.FieldPaths;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.MatchInfo;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.MatchLogger;

/**
 * STUDENTS: you will change this file.
 *
 * LaunchGardenCollectLaunchLoadingZoneParkRoutine.java  -  launch 4, collect the 4 POLLEN in our
 * GARDEN, launch again.                                                        ROLE: auto routine
 *
 *   GO_TO_LAUNCH_SPOT -> LAUNCH -> CHECK_HIVE_TIP -> GO_TO_GARDEN -> COLLECT
 *       no TIP, or no camera: -> BACK_TO_LAUNCH_SPOT -> LAUNCH_AGAIN -> (the OpMode parks)
 *       TIP, or can't tell:   -> keep the 4 POLLEN for TeleOp        -> (the OpMode parks)
 *       TIP, and AutoConfig.LAUNCH_FROM_PARK_AFTER_TIP is true (OFF until tested):
 *                             -> GO_TO_PARK_SPOT -> AIM_FROM_PARK -> LAUNCH_FROM_PARK (already parked)
 *
 * WHY THE CHECK: after a TIP the other CELL is up. It is much farther from our launch spot, and
 * LAUNCH_RPM is not tuned for it. Only the HIVE camera can see a TIP. Camera off or not working:
 * no check, the regular flow (launch again), as if there was no TIP.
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
        CHECK_HIVE_TIP,        // let the HIVE settle, then ask the camera which CELL is up
        GO_TO_GARDEN,          // to the line-up place in front of the GARDEN, facing the POLLEN
        COLLECT,               // intake on, drive straight into the GARDEN
        BACK_TO_LAUNCH_SPOT,   // not after a TIP: back out, facing the upward CELL again
        LAUNCH_AGAIN,          // intake off, launch what we collected
        GO_TO_PARK_SPOT,       // after a TIP, if switched on: to our park place, near the other CELL
        AIM_FROM_PARK,         // turn to the CELL that is up now
        LAUNCH_FROM_PARK       // intake off, launch what we collected; we are already parked
    }

    private static final double PAST_FLOWER_IN = 45;   // this close to the park place, the FLOWER is behind us

    private final boolean alongNearWall;
    private Step step = Step.GO_TO_LAUNCH_SPOT;
    private boolean sawTip = false;           // the camera saw that our first launch TIPPED the HIVE
    private boolean canLaunchAgain = false;   // no TIP, or no camera to check with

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
        String way = "down the alliance wall";
        if (alongNearWall) {
            way = "along the near wall";
        }
        String after = "launch again if no TIP";
        if (!robot.vision.isHiveCameraWorking()) {
            after = "launch again (HIVE camera off: no TIP check)";
        }
        return "launch 4 > GARDEN " + way + " > " + after + " > park in the LOADING ZONE";
    }

    @Override
    public Pose startPose(boolean isRed) {
        return FieldPaths.nearWallStart(isRed);
    }

    /** The park-by guard can stop us in the GARDEN: from there the path must go around the FLOWER. */
    @Override
    public Path parkPath(Pose from, boolean isRed) {
        if (FieldPaths.distanceIn(from, parkPlace(isRed)) < PAST_FLOWER_IN) {
            return FieldPaths.lineToLoadingZone(from, isRed);
        }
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
                    goToStep(Step.CHECK_HIVE_TIP, "launched");
                } else if (isTimedOut(AutoConfig.LAUNCH_TIMEOUT_MS)) {
                    stopLaunchOnTimeout();
                    goToStep(Step.CHECK_HIVE_TIP, "TIMEOUT");
                }
                break;

            case CHECK_HIVE_TIP:
                if (!robot.vision.isHiveCameraWorking()) {
                    canLaunchAgain = true;                           // no camera: the regular flow
                    goToStep(Step.GO_TO_GARDEN, "no HIVE camera: not checked");
                } else if (isTimedOut(AutoConfig.HIVE_CHECK_MS)) {   // the HIVE has settled: look now
                    goToStep(Step.GO_TO_GARDEN, checkHiveTip());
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
                    leaveGarden("GARDEN collected");
                } else if (isTimedOut(AutoConfig.COLLECT_TIMEOUT_MS)) {
                    stopDriveOnTimeout();
                    leaveGarden("TIMEOUT");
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

            case GO_TO_PARK_SPOT:                           // the intake stays on: it keeps the balls in
                if (firstLoop) {
                    robot.drive.followPath(FieldPaths.gardenToLoadingZone(here, isRed));
                }
                if (robot.drive.isPathDone()) {
                    goToStep(Step.AIM_FROM_PARK, "at park place");
                } else if (isTimedOut(AutoConfig.DRIVE_TIMEOUT_MS)) {
                    stopDriveOnTimeout();
                    finish("could not reach the park place");   // the OpMode tries to park again
                }
                break;

            case AIM_FROM_PARK:
                if (firstLoop) {
                    robot.drive.driveTo(FieldPaths.loadingParkAimed(isRed));
                }
                if (robot.drive.isAtTarget()) {
                    goToStep(Step.LAUNCH_FROM_PARK, "aimed");
                } else if (isTimedOut(AutoConfig.DRIVE_TIMEOUT_MS)) {
                    stopDriveOnTimeout();
                    finish("could not aim, keep the POLLEN for TeleOp");
                }
                break;

            case LAUNCH_AGAIN:
            case LAUNCH_FROM_PARK:                          // the same launch, from another place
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

    /** Which of our CELLS does the camera see? Sets canLaunchAgain. @return the answer, for the log. */
    private String checkHiveTip() {
        boolean seesSameCell = robot.vision.seesUpCell();
        boolean seesOtherCell = robot.vision.seesOurOtherCell();
        String answer = "can't tell";                  // sees no CELL, or both
        if (seesSameCell && !seesOtherCell) {
            canLaunchAgain = true;
            answer = "no TIP";
        } else if (seesOtherCell && !seesSameCell) {
            sawTip = true;
            MatchInfo.markHiveTipped();                // TeleOp aims at the right CELL
            answer = "TIP";
        }
        MatchLogger.event("HIVE_CHECK", answer);
        return answer;
    }

    /** After COLLECT: launch again, launch from the park place, or keep the POLLEN (see the top). */
    private void leaveGarden(String reason) {
        if (canLaunchAgain) {
            goToStep(Step.BACK_TO_LAUNCH_SPOT, reason);
        } else if (sawTip && AutoConfig.LAUNCH_FROM_PARK_AFTER_TIP) {
            goToStep(Step.GO_TO_PARK_SPOT, reason);
        } else {
            finish(reason + ", keep the POLLEN for TeleOp");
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
