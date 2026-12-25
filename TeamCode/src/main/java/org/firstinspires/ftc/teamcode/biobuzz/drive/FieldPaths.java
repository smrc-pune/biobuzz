package org.firstinspires.ftc.teamcode.biobuzz.drive;

import com.pedropathing.api.PoseFactory;
import com.pedropathing.api.Paths;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import org.firstinspires.ftc.teamcode.biobuzz.configurations.DriveConfig;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.FieldConfig;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.LauncherConfig;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.MatchInfo;

/**
 * STUDENTS: you will change this file.
 *
 * FieldPaths.java  -  every path the robot drives by itself.                   ROLE: paths
 * PATTERN: Factory method. One method makes each kind of path, so TeleOp's assist
 * buttons and Auto always get the same path to the same place.
 *
 * Places come from configurations/FieldConfig.java, written for RED. place(...) turns
 * them for BLUE. This file and drive/Drive.java are the only ones that use Pedro.
 *
 * PEDRO WORDS USED HERE:
 *   new Pose(x, y, heading)          a place and the way the robot faces (heading in RADIANS)
 *   Paths.line(from, to)             a straight line
 *   Paths.curve(from, middle, to)    a smooth curve pulled toward the middle point
 *   .linear(from, to)                turn smoothly from the start heading to the end heading
 * Every Pedro path MUST say how the robot turns (.linear here), or Pedro stops with an error.
 * A line from a place to the SAME place is an error too ("Line cannot have zero length"): ask
 * isAlreadyAt(...) before you make a line. Drive.driveTo(...) does that for you.
 *
 * TO ADD AN ASSIST: add the place to FieldConfig, a method here, a method in Robot, and
 * one line in BioBuzzTeleOp.handleDriver().
 */
public class FieldPaths {

    private static final int CHECK_POINTS = 20;   // points checked along a path for the HIVE

    // ==================== PLACES ====================

    /** A RED place (inches, degrees). For BLUE it is turned half a turn around the field's middle. */
    public static Pose place(double xIn, double yIn, double headingDeg, boolean isRed) {
        if (isRed) {
            return new Pose(xIn, yIn, Math.toRadians(headingDeg));
        }
        // BLUE: flip across the middle line both ways = half a turn around the middle point.
        double centre = FieldConfig.FIELD_CENTRE_IN;
        return PoseFactory.degrees().mirrorX(centre).mirrorY(centre).of(xIn, yIn, headingDeg);
    }

    public static Pose launchSpot(boolean isRed) {
        return place(FieldConfig.LAUNCH_SPOT_X_IN, FieldConfig.LAUNCH_SPOT_Y_IN,
                FieldConfig.LAUNCH_SPOT_HEADING_DEG, isRed);
    }

    /** Our launch spot, but facing the CELL that is up now (Autonomous). */
    public static Pose launchSpotAimed(boolean isRed) {
        Pose spot = launchSpot(isRed);
        return new Pose(spot.x(), spot.y(), Math.toRadians(aimHeadingDeg(spot, isRed)));
    }

    public static Pose loadingPark(boolean isRed) {
        return place(FieldConfig.LOADING_PARK_X_IN, FieldConfig.LOADING_PARK_Y_IN,
                FieldConfig.LOADING_PARK_HEADING_DEG, isRed);
    }

    public static Pose loadingApproach(boolean isRed) {
        return place(FieldConfig.LOADING_APPROACH_X_IN, FieldConfig.LOADING_APPROACH_Y_IN,
                FieldConfig.LOADING_PARK_HEADING_DEG, isRed);
    }

    public static Pose resetCorner(boolean isRed) {
        return place(FieldConfig.RESET_CORNER_X_IN, FieldConfig.RESET_CORNER_Y_IN,
                FieldConfig.RESET_CORNER_HEADING_DEG, isRed);
    }

    // The walls are named from OUR side (FieldConfig): near = our GARDEN's wall, far = across from it.

    /** Autonomous start: back on the near wall. */
    public static Pose nearWallStart(boolean isRed) {
        return place(FieldConfig.NEAR_WALL_START_X_IN, FieldConfig.NEAR_WALL_START_Y_IN,
                FieldConfig.NEAR_WALL_START_HEADING_DEG, isRed);
    }

    /** Autonomous start: back on the alliance wall. */
    public static Pose allianceWallStart(boolean isRed) {
        return place(FieldConfig.ALLIANCE_WALL_START_X_IN, FieldConfig.ALLIANCE_WALL_START_Y_IN,
                FieldConfig.ALLIANCE_WALL_START_HEADING_DEG, isRed);
    }

    /** Autonomous start: back on the far wall. Routine 5 launches from here too. */
    public static Pose farWallStart(boolean isRed) {
        return place(FieldConfig.FAR_WALL_START_X_IN, FieldConfig.FAR_WALL_START_Y_IN,
                FieldConfig.FAR_WALL_START_HEADING_DEG, isRed);
    }

    /** The far wall start, but facing the CELL that is up now. */
    public static Pose farWallAimed(boolean isRed) {
        Pose spot = farWallStart(isRed);
        return new Pose(spot.x(), spot.y(), Math.toRadians(aimHeadingDeg(spot, isRed)));
    }

    /** Our park place, but facing the CELL that is up now (after a TIP: the nearer one from here). */
    public static Pose loadingParkAimed(boolean isRed) {
        Pose spot = loadingPark(isRed);
        return new Pose(spot.x(), spot.y(), Math.toRadians(aimHeadingDeg(spot, isRed)));
    }

    /** The far end of our LOADING ZONE. Routine 5 keeps its heading, so this one is its start's. */
    public static Pose loadingParkFarEnd(boolean isRed) {
        return place(FieldConfig.LOADING_PARK_X_IN, FieldConfig.LOADING_PARK_FAR_END_Y_IN,
                FieldConfig.FAR_WALL_START_HEADING_DEG, isRed);
    }

    /** In front of our GARDEN, facing the POLLEN: along the near wall, or down the alliance wall. */
    public static Pose gardenLineup(boolean alongNearWall, boolean isRed) {
        if (alongNearWall) {
            return place(FieldConfig.GARDEN_NEAR_WALL_LINEUP_X_IN, FieldConfig.GARDEN_NEAR_WALL_LINEUP_Y_IN,
                    FieldConfig.GARDEN_NEAR_WALL_HEADING_DEG, isRed);
        }
        return place(FieldConfig.GARDEN_ALLIANCE_WALL_LINEUP_X_IN, FieldConfig.GARDEN_ALLIANCE_WALL_LINEUP_Y_IN,
                FieldConfig.GARDEN_ALLIANCE_WALL_HEADING_DEG, isRed);
    }

    /** In our GARDEN: the robot's centre when it has the last POLLEN. */
    public static Pose gardenStop(boolean alongNearWall, boolean isRed) {
        if (alongNearWall) {
            return place(FieldConfig.GARDEN_NEAR_WALL_STOP_X_IN, FieldConfig.GARDEN_NEAR_WALL_STOP_Y_IN,
                    FieldConfig.GARDEN_NEAR_WALL_HEADING_DEG, isRed);
        }
        return place(FieldConfig.GARDEN_ALLIANCE_WALL_STOP_X_IN, FieldConfig.GARDEN_ALLIANCE_WALL_STOP_Y_IN,
                FieldConfig.GARDEN_ALLIANCE_WALL_HEADING_DEG, isRed);
    }

    /**
     * The CELL that faces up now (MatchInfo knows which), turned for BLUE. Its heading is the
     * way its tag strip runs (FieldConfig.CELL_A_FACING_DEG): the HIVE camera needs it; the
     * aim does not.
     */
    public static Pose upCellPose(boolean isRed) {
        if (MatchInfo.isCellAUp()) {
            return place(FieldConfig.CELL_A_X_IN, FieldConfig.CELL_A_Y_IN, FieldConfig.CELL_A_FACING_DEG, isRed);
        }
        return place(FieldConfig.CELL_B_X_IN, FieldConfig.CELL_B_Y_IN, FieldConfig.CELL_B_FACING_DEG, isRed);
    }

    /**
     * Where the robot is on the field, from where the HIVE camera says it is under the upward
     * CELL (HiveCamera.getRobotXInCellIn() and the two after it). The CELL's own place and
     * direction come from upCellPose(...): turn the robot's spot by the CELL's direction, then
     * add the CELL's place. Wrong FieldConfig CELL numbers make this wrong.
     */
    public static Pose fieldPoseFromUpCell(double xInCellIn, double yInCellIn, double forwardInCellDeg, boolean isRed) {
        Pose cell = upCellPose(isRed);
        double turn = cell.heading();
        double x = cell.x() + xInCellIn * Math.cos(turn) - yInCellIn * Math.sin(turn);
        double y = cell.y() + xInCellIn * Math.sin(turn) + yInCellIn * Math.cos(turn);
        return new Pose(x, y, turn + Math.toRadians(forwardInCellDeg));
    }

    /** Straight-line distance between two places, in inches. */
    public static double distanceIn(Pose a, Pose b) {
        return Math.hypot(a.x() - b.x(), a.y() - b.y());
    }

    /** true if the two places are too close together to need a path (only x and y count). */
    public static boolean isAlreadyAt(Pose here, Pose target) {
        return distanceIn(here, target) < DriveConfig.MIN_PATH_IN;
    }

    /** The heading (degrees) that points the launcher at the upward CELL from this spot. */
    public static double aimHeadingDeg(Pose robot, boolean isRed) {
        Pose cell = upCellPose(isRed);
        double towardCellDeg = Math.toDegrees(Math.atan2(cell.y() - robot.y(), cell.x() - robot.x()));
        return towardCellDeg + LauncherConfig.AIM_OFFSET_DEG;
    }

    // ==================== PATHS ====================

    /** A straight line, turning smoothly on the way. Check isAlreadyAt(from, to) first. */
    public static Path lineTo(Pose from, Pose to) {
        return Paths.line(from, to).linear(from, to);
    }

    /** A straight line into our LOADING ZONE. It keeps its heading, so it can't turn into the wall. */
    public static Path lineToLoadingZone(Pose from, boolean isRed) {
        return Paths.line(from, loadingPark(isRed)).constant(from.heading());
    }

    /** A curve from where the robot is, pulled toward the approach point, into our LOADING ZONE. */
    public static Path curveToLoadingZone(Pose from, boolean isRed) {
        Pose to = loadingPark(isRed);
        return Paths.curve(from, loadingApproach(isRed), to).linear(from, to);
    }

    /** Into the GARDEN. The curve ends driving straight the way the robot faces, so along the wall. */
    public static Path collectGarden(Pose from, boolean alongNearWall, boolean isRed) {
        Pose to = gardenStop(alongNearWall, isRed);
        double halfWayIn = distanceIn(from, to) / 2;
        Pose bend = new Pose(to.x() - halfWayIn * Math.cos(to.heading()),
                to.y() - halfWayIn * Math.sin(to.heading()), to.heading());   // straight behind the stop
        return Paths.curve(from, bend, to).constant(to.heading());
    }

    /** Out of the GARDEN to our launch spot. It bends away from the wall, to have room to turn. */
    public static Path gardenToLaunchSpot(Pose from, boolean alongNearWall, boolean isRed) {
        Pose to = launchSpotAimed(isRed);
        return Paths.curve(from, gardenLineup(alongNearWall, isRed), to).linear(from, to);
    }

    /** From the GARDEN straight to the park (time ran out): around the FLOWER, without turning. */
    public static Path gardenToLoadingZone(Pose from, boolean isRed) {
        Pose bend = place(FieldConfig.GARDEN_PARK_APPROACH_X_IN, FieldConfig.GARDEN_PARK_APPROACH_Y_IN,
                FieldConfig.LOADING_PARK_HEADING_DEG, isRed);
        return Paths.curve(from, bend, loadingPark(isRed)).constant(from.heading());
    }

    /** Routine 5's park: away from the far wall first (a FLOWER is there), without turning. */
    public static Path farWallToLoadingZone(Pose from, boolean isRed) {
        Pose bend = place(FieldConfig.LOADING_FAR_APPROACH_X_IN, FieldConfig.LOADING_FAR_APPROACH_Y_IN,
                FieldConfig.FAR_WALL_START_HEADING_DEG, isRed);
        return Paths.curve(from, bend, loadingParkFarEnd(isRed)).constant(from.heading());
    }

    // ==================== FIELD CHECK PATHS (fieldchecks/): they start wherever the robot is ====================

    /** Field Check 08: straight ahead (the way the robot faces) for distanceIn, same heading. */
    public static Path straightAhead(Pose from, double distanceIn) {
        Pose to = new Pose(from.x() + distanceIn * Math.cos(from.heading()),
                from.y() + distanceIn * Math.sin(from.heading()), from.heading());
        return Paths.line(from, to).constant(from.heading());
    }

    /** Field Check 09: a square (ahead, left, back, right) back to the start, same heading. */
    public static Path square(Pose from, double sideIn) {
        double cos = Math.cos(from.heading());
        double sin = Math.sin(from.heading());
        Pose ahead = new Pose(from.x() + sideIn * cos, from.y() + sideIn * sin, from.heading());
        Pose aheadLeft = new Pose(ahead.x() - sideIn * sin, ahead.y() + sideIn * cos, from.heading());
        Pose left = new Pose(from.x() - sideIn * sin, from.y() + sideIn * cos, from.heading());
        return Paths.path(
                Paths.line(from, ahead).constant(from.heading()),
                Paths.line(ahead, aheadLeft).constant(from.heading()),
                Paths.line(aheadLeft, left).constant(from.heading()),
                Paths.line(left, from).constant(from.heading()));
    }

    // ==================== CHECKS ====================

    /**
     * true if the robot's centre stays on our half of the field along the whole path
     * (rule G402: in AUTO, RED stays in columns A-C, the left half; BLUE in D-F, the right half).
     */
    public static boolean isOnOwnSide(Path path, boolean isRed) {
        double middle = FieldConfig.FIELD_CENTRE_IN;
        for (int i = 0; i <= CHECK_POINTS; i++) {
            Pose point = path.get((double) i / CHECK_POINTS);
            if (isRed && point.x() > middle - FieldConfig.OWN_SIDE_MARGIN_IN) {
                return false;
            }
            if (!isRed && point.x() < middle + FieldConfig.OWN_SIDE_MARGIN_IN) {
                return false;
            }
        }
        return true;
    }

    /** true if the robot's centre stays out of the HIVE keep-out box along the whole path. */
    public static boolean avoidsHive(Path path) {
        for (int i = 0; i <= CHECK_POINTS; i++) {
            Pose point = path.get((double) i / CHECK_POINTS);
            boolean insideX = point.x() > FieldConfig.HIVE_KEEP_OUT_MIN_X_IN
                    && point.x() < FieldConfig.HIVE_KEEP_OUT_MAX_X_IN;
            boolean insideY = point.y() > FieldConfig.HIVE_KEEP_OUT_MIN_Y_IN
                    && point.y() < FieldConfig.HIVE_KEEP_OUT_MAX_Y_IN;
            if (insideX && insideY) {
                return false;
            }
        }
        return true;
    }
}
