package org.firstinspires.ftc.teamcode.biobuzz.configurations;

import com.acmerobotics.dashboard.config.Config;

/**
 * STUDENTS: you will change this file.
 *
 * DriveConfig.java  -  tunable numbers for driving.                            ROLE: config
 *
 * HOW THE DASHBOARD WORKS (same for every ...Config file):
 *  - Open http://192.168.43.1:8080/dash -> "Configuration" tab -> DriveConfig.
 *  - Edit a number; the robot uses it on its very next loop. No re-deploy!
 *  - Live edits are LOST when the app restarts. When you find a good value,
 *    type it in HERE so it becomes the new default.
 *  - Values MUST stay "public static" and NOT "final", or the Dashboard can't edit them.
 *
 * Speed limits for paths are Pedro's, in pedro/Constants.java (set at drive tuning).
 * The sticks always drive at full power.
 */
@Config
public class DriveConfig {
    public static double STICK_DEADZONE = 0.05;     // stick values smaller than this count as 0 (stops creeping)

    // FIELD-CENTRIC: the robot's heading (degrees) when it faces straight AWAY from that
    // alliance's drivers. Pressing Y sets the heading to this value.
    // RED drivers stand along the left wall, so "away" is toward +x (0 deg); BLUE is the opposite.
    public static double RED_DRIVER_HEADING_DEG = 0;
    public static double BLUE_DRIVER_HEADING_DEG = 180;

    // AIM (driver holds the right bumper): Pedro turns the robot to face the upward CELL.
    // Too slow to turn -> raise AIM_P. Wobbles around the target -> lower AIM_P or raise AIM_D.
    public static double AIM_P = 1.0;
    public static double AIM_D = 0.05;

    // ALREADY THERE (Drive.driveTo): Pedro stops with an error on a line of zero length. Closer
    // than MIN_PATH_IN to the target, the robot makes no path: it holds the target place and turns.
    // TODO(BioBuzz): both numbers are first guesses, tune them on the robot.
    public static double MIN_PATH_IN = 2;           // inches
    public static double TURN_DONE_DEG = 2;         // that turn is done when the heading is this close
}
