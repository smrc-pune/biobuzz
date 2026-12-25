package org.firstinspires.ftc.teamcode.biobuzz.configurations;

import com.acmerobotics.dashboard.config.Config;

/**
 * STUDENTS: you will change this file.
 *
 * FieldConfig.java  -  every place on the field we drive to.                  ROLE: config
 *
 * EVERY PLACE IS WRITTEN FOR THE RED ALLIANCE (the default). For BLUE, drive/FieldPaths
 * turns it half a turn around the middle of the field (72, 72): the BIOBUZZ field looks
 * the same from both sides after a half turn. You never write BLUE numbers.
 *
 * THE FIELD (seen from the audience, like field-biobuzz.png):
 *
 *   y = 144 +--------------------------------------+
 *           | RESET                                |
 *           | CORNER                               |
 *           |LOADING                               |   RED drivers stand along
 *           | ZONE        +----------+             |   the LEFT wall (x = 0)
 *           |             |   HIVE   |             |
 *           |   LAUNCH    |          |             |   BLUE drivers along the
 *           |   SPOT      +----------+             |   RIGHT wall (x = 144)
 *           |                                      |
 *           |RED GARDEN                            |
 *   y = 0   +--------------------------------------+
 *          x = 0                                 x = 144      (inches; heading 0 = toward +x)
 *
 * Each place is the robot's CENTRE and the way it faces. Positions are in inches,
 * headings in degrees (0 = facing the BLUE wall, 90 = facing the far wall).
 *
 * WHERE THE NUMBERS COME FROM: worked out for our 18 x 18 in robot from the Competition Manual
 * (section 9; its sizes are +/- 1 in) and field-biobuzz.png. The launch spot was tuned on the field.
 * 9 in = half our robot: a robot that touches a wall has its centre 9 in from it.
 * TODO(BioBuzz): check each place on a real field against the tile seams (every 24 in).
 *
 * Live edits in FTC Dashboard are LOST when the app restarts; type good values back in here.
 */
@Config
public class FieldConfig {

    // THE WALLS are named from OUR side, so the names are true for RED and BLUE:
    //   NEAR_WALL      the wall our GARDEN runs along   RED: audience side    BLUE: opposite the audience
    //   FAR_WALL       the wall across from it          RED: opposite the audience    BLUE: audience side
    //   ALLIANCE_WALL  the wall our drivers stand behind

    // ==================== 1. WHERE AUTONOMOUS STARTS ====================
    // Each routine (auto/routines/) uses one of these. Rule G304: touching the wall, on our
    // side, not in the LOADING ZONE, not touching a FLOWER, touching the 4 preloaded POLLEN.
    public static double NEAR_WALL_START_X_IN = 58;      // back on the near wall (y = 0)
    public static double NEAR_WALL_START_Y_IN = 9;
    public static double NEAR_WALL_START_HEADING_DEG = 90;
    public static double ALLIANCE_WALL_START_X_IN = 9;         // back on the alliance wall (x = 0)
    public static double ALLIANCE_WALL_START_Y_IN = 84;
    public static double ALLIANCE_WALL_START_HEADING_DEG = 0;

    // Routine 4 starts here, then launches 2 in off the wall (room to turn). LAUNCH_Y is as far from
    // the middle (72) as our launch spot, so LAUNCH_RPM fits. A FLOWER is on this wall at x = 48
    // (45 to 51) and our side ends at x = 72 (G304): only x = 61 to 62 leaves a gap on both sides.
    // MEASURED = false takes routine 4 out of the picker.
    public static boolean FAR_WALL_MEASURED = true;
    public static double FAR_WALL_START_X_IN = 62;           // back on the far wall (y = 144)
    public static double FAR_WALL_START_Y_IN = 135;
    public static double FAR_WALL_LAUNCH_Y_IN = 133;
    public static double FAR_WALL_START_HEADING_DEG = 270;

    // ==================== 2. LAUNCH SPOT ====================
    // ---- Our launch spot (driver's A button, and Auto). LauncherConfig.LAUNCH_RPM is tuned
    //      from HERE, so launches land best from this spot. Move it? Retune LAUNCH_RPM. ----
    public static double LAUNCH_SPOT_X_IN = 58;
    public static double LAUNCH_SPOT_Y_IN = 11;
    public static double LAUNCH_SPOT_HEADING_DEG = 90;

    // ==================== 3. LOADING ZONE PARK ====================
    // ---- Our LOADING ZONE (Auto's PARK, driver's B button). APPROACH is the bend of the curve:
    //      the path is pulled toward it. APPROACH the same as PARK = a straight line. ----
    //      PARK counts when the robot is partly in the zone (x 0-11, y 96-120). LEAVE counts only
    //      if the robot does NOT touch the wall at the end of AUTO: keep a gap (PARK_X = half the
    //      robot's width + about 5). Y = 96 leaves the far end of the zone free for our partner.
    public static double LOADING_APPROACH_X_IN = 10;
    public static double LOADING_APPROACH_Y_IN = 48;
    public static double LOADING_PARK_X_IN = 14;
    public static double LOADING_PARK_Y_IN = 96;
    public static double LOADING_PARK_HEADING_DEG = 90;

    // ---- Routine 4 parks at the far end of the zone (same X). It first drives away from the far
    //      wall, toward this approach point, because of the FLOWER on that wall. ----
    public static double LOADING_PARK_FAR_END_Y_IN = 120;
    public static double LOADING_FAR_APPROACH_X_IN = 62;
    public static double LOADING_FAR_APPROACH_Y_IN = 110;

    // ==================== 4. OUR GARDEN (routine 3) ====================
    // We have ONE GARDEN. Its 4 POLLEN (2.8 in balls) lie in a row against the near wall, from the
    // corner with the alliance wall: they cover x 0 to 11, y 0 to 3. The robot faces the near wall
    // (270) and drives straight at the row, so all 4 meet the intake together.
    // LINEUP: where it stops first, facing the POLLEN, with room to turn, below the FLOWER on the
    // alliance wall (y 45 to 51). STOP: its centre when it has the POLLEN (9.5 = half the robot + 0.5).
    // MEASURED = false takes routine 3 out of the picker.
    public static boolean GARDEN_MEASURED = true;
    public static double GARDEN_LINEUP_X_IN = 22;
    public static double GARDEN_LINEUP_Y_IN = 30;
    public static double GARDEN_STOP_X_IN = 9.5;
    public static double GARDEN_STOP_Y_IN = 9.5;
    public static double GARDEN_HEADING_DEG = 270;

    // ---- Time ran out in the GARDEN: the park path bends toward here, around that FLOWER ----
    public static double GARDEN_PARK_APPROACH_X_IN = 37;
    public static double GARDEN_PARK_APPROACH_Y_IN = 40;

    // ==================== 5. RARELY CHANGED ====================
    // The middle of the field. RED places are turned around this point for BLUE.
    public static double FIELD_CENTRE_IN = 72;

    // ---- Our side of the field for Autonomous (rule G402: columns A-C are RED). The robot's
    //      CENTRE must stay this far from the middle line, so no part of it crosses. ----
    public static double OWN_SIDE_MARGIN_IN = 9;

    // ---- "Set pose here" (driver holds D-pad left): the robot's centre when its back
    //      touches the left wall and its side touches the far wall (top-left corner) ----
    public static double RESET_CORNER_X_IN = 9;
    public static double RESET_CORNER_Y_IN = 135;
    public static double RESET_CORNER_HEADING_DEG = 0;

    // ---- Our two CELLS on the HIVE (the middle of each, where the launcher aims). The HIVE
    //      tips over, so one CELL faces up at a time; MatchInfo knows which (operator's TIP button).
    //      Each number is the CELL's middle WHILE IT IS UP (manual, Figures 9-9 and 9-10): CELL A is the one nearer the audience (lower y).
    //      For BLUE (turned half a turn) CELL A is the blue CELL OPPOSITE the audience.
    //      The AprilTag numbers under each CELL are in CameraConfig. The HIVE camera's position
    //      fix depends on these numbers: measure them on a real field. ----
    public static double CELL_A_X_IN = 59.25;
    public static double CELL_A_Y_IN = 61.5;
    public static double CELL_B_X_IN = 59.25;
    public static double CELL_B_Y_IN = 82.5;
    // Which way each CELL's tag strip runs on the field (RED; BLUE is turned). The HIVE camera
    // uses it to turn "where am I from the CELL" into a field position. 0 = the strip's first
    // tag (34 for CELL A) to its last (37) points along +x. TODO(BioBuzz): check on a real field
    // with Test: HIVE Camera (docs/CAMERA_GUIDE.md, "Check the CELL directions").
    public static double CELL_A_FACING_DEG = 0;
    public static double CELL_B_FACING_DEG = 0;
    public static boolean START_CELL_A_UP = true;   // which CELL faces up when the match starts (field setup)

    // ---- The HIVE in the middle, made bigger by half a robot, so the robot's CENTRE must stay
    //      outside this box (rules G409, G417). It is the same for both alliances. ----
    public static double HIVE_KEEP_OUT_MIN_X_IN = 38;
    public static double HIVE_KEEP_OUT_MAX_X_IN = 106;
    public static double HIVE_KEEP_OUT_MIN_Y_IN = 43;
    public static double HIVE_KEEP_OUT_MAX_Y_IN = 101;
}
