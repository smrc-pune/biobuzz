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
 * TODO(BioBuzz): every number below is a first guess from the field drawing. Measure them
 * on a real field against the tile seams (every 24 in), then type them in here.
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
    public static double NEAR_WALL_START_Y_IN = 10;
    public static double NEAR_WALL_START_HEADING_DEG = 90;
    public static double ALLIANCE_WALL_START_X_IN = 9;         // back on the alliance wall (x = 0)
    public static double ALLIANCE_WALL_START_Y_IN = 84;
    public static double ALLIANCE_WALL_START_HEADING_DEG = 0;

    // Routine 5 starts AND launches here. GUESSES from the field picture: measure them, test the
    // launch, then set MEASURED = true (that unlocks the routine). A FLOWER is on this wall at
    // x = 48 (about 45 to 51): the robot must not touch it (G304), and must stay on our side (x < 72).
    public static boolean FAR_WALL_MEASURED = false;
    public static double FAR_WALL_START_X_IN = 62;           // back on the far wall (y = 144)
    public static double FAR_WALL_START_Y_IN = 134;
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
    //      PARK counts when the robot is partly in the zone (x 0-12, y 96-120). LEAVE counts only
    //      if the robot does NOT touch the wall at the end of AUTO: keep a gap (PARK_X = half the
    //      robot's width + about 5). Y = 96 leaves the far end of the zone free for our partner.
    public static double LOADING_APPROACH_X_IN = 10;
    public static double LOADING_APPROACH_Y_IN = 48;
    public static double LOADING_PARK_X_IN = 14;
    public static double LOADING_PARK_Y_IN = 96;
    public static double LOADING_PARK_HEADING_DEG = 90;

    // ---- Routine 5 parks at the far end of the zone (same X). It first drives away from the far
    //      wall, toward this approach point, because of the FLOWER on that wall. GUESSES. ----
    public static double LOADING_PARK_FAR_END_Y_IN = 120;
    public static double LOADING_FAR_APPROACH_X_IN = 62;
    public static double LOADING_FAR_APPROACH_Y_IN = 110;

    // ==================== 4. OUR GARDEN (routines 3 and 4) ====================
    // The 4 POLLEN lie in a row against the near wall, in the corner with the alliance wall.
    // LINEUP: where the robot stops first, facing the POLLEN. STOP: its centre when it has the last one.
    // GUESSES from the field picture: measure them, then set MEASURED = true (that unlocks the routine).

    // ---- Routine 3: along the near wall ----
    public static boolean GARDEN_NEAR_WALL_MEASURED = false;
    public static double GARDEN_NEAR_WALL_LINEUP_X_IN = 36;
    public static double GARDEN_NEAR_WALL_LINEUP_Y_IN = 18;
    public static double GARDEN_NEAR_WALL_STOP_X_IN = 12;
    public static double GARDEN_NEAR_WALL_STOP_Y_IN = 10.5;
    public static double GARDEN_NEAR_WALL_HEADING_DEG = 180;

    // ---- Routine 4: down the alliance wall. The LINEUP must be below the FLOWER (y about 45 to 51). ----
    public static boolean GARDEN_ALLIANCE_WALL_MEASURED = false;
    public static double GARDEN_ALLIANCE_WALL_LINEUP_X_IN = 13;
    public static double GARDEN_ALLIANCE_WALL_LINEUP_Y_IN = 33;
    public static double GARDEN_ALLIANCE_WALL_STOP_X_IN = 12;
    public static double GARDEN_ALLIANCE_WALL_STOP_Y_IN = 11;
    public static double GARDEN_ALLIANCE_WALL_HEADING_DEG = 270;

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
    //      Measured from field-biobuzz.png: CELL A is the one nearer the audience (lower y).
    //      For BLUE (turned half a turn) CELL A is the blue CELL OPPOSITE the audience.
    //      The AprilTag numbers under each CELL are in CameraConfig. The HIVE camera's position
    //      fix depends on these numbers: measure them on a real field. ----
    public static double CELL_A_X_IN = 59;
    public static double CELL_A_Y_IN = 61;
    public static double CELL_B_X_IN = 59;
    public static double CELL_B_Y_IN = 88;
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
