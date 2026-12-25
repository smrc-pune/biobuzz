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
 * WaitHiveTipLaunchLoadingZoneParkRoutine.java  -  our partner has the GARDEN side and launches
 * first. We wait for their TIP, then launch into the other CELL.               ROLE: auto routine
 * Picked with AutoConfig.Routine.FAR_WALL_START_WAIT_HIVE_TIP_LAUNCH_LOADING_ZONE_PARK.
 *
 *   WAIT_HIVE_TIP -> AIM -> LAUNCH -> (the OpMode parks, at the far end of the LOADING ZONE)
 *
 * THE ROBOT DOES NOT SEE THE TIP. It waits until AutoConfig.HIVE_TIP_WAIT_S and then BELIEVES the
 * HIVE has tipped. If it has not, all 4 launches miss. So ask our partner how many seconds they
 * need, and add about 3. Not sure they will TIP it? Use the park-only routine.
 * LOCKED in the picker until its place is measured (FieldConfig.FAR_WALL_MEASURED).
 */
public class WaitHiveTipLaunchLoadingZoneParkRoutine extends AutoRoutine {

    // ==================== 1. STEPS ====================
    private enum Step {
        WAIT_HIVE_TIP,       // stand still until HIVE_TIP_WAIT_S after PLAY
        AIM,                 // turn to the CELL that faces up now
        LAUNCH               // launch the 4 balls we started with
    }

    private Step step = Step.WAIT_HIVE_TIP;

    public WaitHiveTipLaunchLoadingZoneParkRoutine(Robot robot) {
        super(robot);
    }

    // ==================== 2. THE PLAN (INIT screen, start, park) ====================

    @Override
    public boolean isMeasured() {
        return FieldConfig.FAR_WALL_MEASURED;
    }

    @Override
    public String getPlaceText(boolean isRed) {
        return farWallText(isRed);
    }

    @Override
    public String getPlanText() {
        return "wait " + AutoConfig.HIVE_TIP_WAIT_S + " s for our partner's TIP > launch 4 > park in the LOADING ZONE";
    }

    @Override
    public Pose startPose(boolean isRed) {
        return FieldPaths.farWallStart(isRed);
    }

    @Override
    public Pose parkPlace(boolean isRed) {
        return FieldPaths.loadingParkFarEnd(isRed);
    }

    @Override
    public Path parkPath(Pose from, boolean isRed) {
        return FieldPaths.farWallToLoadingZone(from, isRed);   // away from the wall first: a FLOWER is there
    }

    @Override
    protected void checkMyPaths(boolean isRed) {
        checkPath("PARK", parkPath(startPose(isRed), isRed), isRed);
    }

    // ==================== 3. EVERY LOOP ====================

    @Override
    public void update() {
        boolean firstLoop = isFirstLoop();

        switch (step) {
            case WAIT_HIVE_TIP:
                if (robot.clock.secondsSinceStart() >= AutoConfig.HIVE_TIP_WAIT_S) {
                    MatchInfo.markHiveTipped();   // from now on we aim at the other CELL (TeleOp too)
                    goToStep(Step.AIM, "TIP wait over");
                }
                break;

            case AIM:
                if (firstLoop) {
                    robot.drive.driveTo(FieldPaths.farWallAimed(MatchInfo.isRed()));
                }
                if (robot.drive.isAtTarget()) {
                    goToStep(Step.LAUNCH, "aimed");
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
