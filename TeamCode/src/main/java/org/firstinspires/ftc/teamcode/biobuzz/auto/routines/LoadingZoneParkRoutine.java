package org.firstinspires.ftc.teamcode.biobuzz.auto.routines;

import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import org.firstinspires.ftc.teamcode.biobuzz.Robot;
import org.firstinspires.ftc.teamcode.biobuzz.drive.FieldPaths;

/**
 * STUDENTS: you will change this file.
 *
 * LoadingZoneParkRoutine.java  -  the backup Autonomous: no launch, only park.  ROLE: auto routine
 * Picked with AutoConfig.Routine.ALLIANCE_WALL_START_LOADING_ZONE_PARK.
 *
 * USE IT when our partner needs the near wall (our GARDEN side), or our launcher is broken. The robot keeps
 * its 4 balls for TeleOp. It has no steps of its own: the OpMode does the parking.
 */
public class LoadingZoneParkRoutine extends AutoRoutine {

    public LoadingZoneParkRoutine(Robot robot) {
        super(robot);
    }

    @Override
    public String getPlaceText(boolean isRed) {
        return allianceWallText();
    }

    @Override
    public String getPlanText() {
        return "no launch > park in the LOADING ZONE";
    }

    @Override
    public Pose startPose(boolean isRed) {
        return FieldPaths.allianceWallStart(isRed);
    }

    @Override
    public Path parkPath(Pose from, boolean isRed) {
        return FieldPaths.lineToLoadingZone(from, isRed);   // short, nothing in the way
    }

    @Override
    protected void checkMyPaths(boolean isRed) {
        checkPath("PARK", parkPath(startPose(isRed), isRed), isRed);
    }

    @Override
    public void update() {
        finish("no launch");   // nothing to do before the park
    }

    @Override
    public String getStepName() {
        return "NO_LAUNCH";
    }
}
