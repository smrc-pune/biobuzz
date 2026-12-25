package org.firstinspires.ftc.teamcode.biobuzz.auto.routines;

import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import org.firstinspires.ftc.teamcode.biobuzz.Robot;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.AutoConfig;
import org.firstinspires.ftc.teamcode.biobuzz.drive.FieldPaths;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.MatchInfo;

/**
 * STUDENTS: COPY this file to make a new Autonomous routine. Do not change this one.
 *
 * TemplateRoutine.java  -  a routine with one step. It is not in the picker.    ROLE: template
 *
 * TO USE IT (docs/AUTO_GUIDE.md, "Adding a routine"):
 *   1. Copy it and rename the class after its actions, for example LaunchGardenCollect...Routine.
 *   2. Fill in the steps and the plan below.
 *   3. AutoConfig: add its full name to "enum Routine" (WALL_START, then every action in order).
 *   4. BioBuzzAuto.makeRoutine(): add a "case" for that name.
 */
public class TemplateRoutine extends AutoRoutine {

    // ==================== 1. STEPS ====================
    private enum Step {
        DRIVE_SOMEWHERE      // TODO: your steps, in order. PARK is not a step here: the OpMode does it
    }

    private Step step = Step.DRIVE_SOMEWHERE;

    public TemplateRoutine(Robot robot) {
        super(robot);
    }

    // ==================== 2. THE PLAN (INIT screen, start, park) ====================

    @Override
    public String getPlaceText(boolean isRed) {
        if (isRed) {
            return "TODO: where to put the robot for RED";
        }
        return "TODO: the same place turned half a turn, for BLUE";
    }

    @Override
    public String getPlanText() {
        return "TODO: what it does > park in the LOADING ZONE";
    }

    @Override
    public Pose startPose(boolean isRed) {
        return FieldPaths.audienceWallStart(isRed);
    }

    @Override
    public Path parkPath(Pose from, boolean isRed) {
        return FieldPaths.curveToLoadingZone(from, isRed);
    }

    @Override
    protected void checkMyPaths(boolean isRed) {
        Pose somewhere = FieldPaths.launchSpot(isRed);
        checkDriveTo("DRIVE_SOMEWHERE", startPose(isRed), somewhere, isRed);
        checkPath("PARK", parkPath(somewhere, isRed), isRed);
    }

    // ==================== 3. EVERY LOOP ====================

    @Override
    public void update() {
        boolean firstLoop = isFirstLoop();

        switch (step) {
            case DRIVE_SOMEWHERE:
                if (firstLoop) {                                              // START
                    robot.drive.driveTo(FieldPaths.launchSpot(MatchInfo.isRed()));
                }
                if (robot.drive.isAtTarget()) {                               // DONE?
                    finish("arrived");       // the last step: finish(...). Others: goToStep(Step.NEXT, "why")
                } else if (isTimedOut(AutoConfig.DRIVE_TIMEOUT_MS)) {         // OUT OF TIME?
                    stopDriveOnTimeout();
                    finish("drive TIMEOUT");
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
