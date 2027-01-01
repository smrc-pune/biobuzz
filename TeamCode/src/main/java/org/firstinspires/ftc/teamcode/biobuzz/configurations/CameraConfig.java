package org.firstinspires.ftc.teamcode.biobuzz.configurations;

import com.acmerobotics.dashboard.config.Config;

/**
 * STUDENTS: you will change this file.
 *
 * CameraConfig.java  -  numbers for our two cameras.                           ROLE: config
 * Used by mechanisms/HiveCamera.java (the webcam) and mechanisms/ObjectCamera.java (the HuskyLens).
 * Each camera is switched on or off in HardwareNames (USE_HIVE_WEBCAM, USE_OBJECT_HUSKYLENS).
 * How to set them: docs/CAMERA_GUIDE.md. Check them with "Test: HIVE Camera", "Test: Object Camera" and Field Check 12.
 *
 * Live edits in FTC Dashboard are LOST when the app restarts; type good values back in here.
 * The webcam's size, lens numbers, mount position and decimation are read once, when it starts: after a
 * change, press INIT again.
 */
@Config
public class CameraConfig {
    // ==================== HIVE camera (USB webcam, looks UP at the CELL tags) ====================
    // Picture size. It MUST be a size the camera offers, or the camera stops with ERROR.
    // Smaller = faster (less work for the Control Hub), but tags must be closer to be read.
    // The Arducam OV9281 offers 320 x 240, 640 x 480, 800 x 600, 1280 x 720 and 1280 x 800.
    // Another size needs its own lens numbers (below).
    public static int WEBCAM_WIDTH_PX = 640;
    public static int WEBCAM_HEIGHT_PX = 480;
    // Exposure: how long each picture collects light. Short = sharp tags while the robot moves
    // (the OV9281 has a global shutter, made for this) but darker, so add gain.
    // 0 = let the camera choose (automatic). Set on the robot under the field lights.
    public static double WEBCAM_EXPOSURE_MS = 0;
    public static int WEBCAM_GAIN = 0;            // used only with a manual exposure; kept inside the camera's limits
    public static double WEBCAM_DECIMATION = 2;   // higher = faster tag finding, shorter range (1, 2 or 3)

    // Where the webcam sits on the robot, from the robot's centre, at floor level. In inches
    // and degrees. Pointing straight UP = yaw 0, pitch 0, roll 0 (the SDK's way of saying it).
    // Looking up with yaw 0, the BOTTOM of its picture points to the robot's front (worked
    // out from the SDK's axes; Test: HIVE Camera confirms it). Measure it: docs/CAMERA_GUIDE.md.
    // TODO(BioBuzz): measure on the robot once the webcam is mounted.
    public static double WEBCAM_RIGHT_IN = 6.5;     // + = right of the centre, - = left
    public static double WEBCAM_FORWARD_IN = -4.0;   // + = in front of the centre, - = behind
    public static double WEBCAM_UP_IN = 11.0;       // height of the lens above the floor
    public static double WEBCAM_YAW_DEG = 0;
    public static double WEBCAM_PITCH_DEG = -45;
    public static double WEBCAM_ROLL_DEG = 0;

    // The LENS NUMBERS, in pixels: they turn the size of a tag in the picture into a distance.
    // They belong to ONE camera at ONE picture size: another camera or size needs new numbers.
    // Distances too long or too short? Change both FOCAL numbers (docs/CAMERA_GUIDE.md, step 5).
    // Now: calibration numbers for the Arducam OV9281 at 640 x 480 (from the team, 2026-12-26).
    // A Logitech C270, C310 or C920: set all four to 0, and the SDK uses its own numbers.
    // TODO(BioBuzz): check them on OUR camera with a tape measure (docs/CAMERA_GUIDE.md, step 5).
    public static double WEBCAM_FOCAL_X_PX = 321.28; //539.02394;
    public static double WEBCAM_FOCAL_Y_PX = 321.28; //539.02394;
    public static double WEBCAM_CENTRE_X_PX = 320.00; //316.45028;   // the middle of the picture
    public static double WEBCAM_CENTRE_Y_PX = 240.00; //236.36479;

    // Are the lens numbers above CHECKED on this webcam? Until then distances may be only
    // rough, so the position fix is never used (docs/CAMERA_GUIDE.md, "Calibrate the lens").
    // A Logitech C270, C310 or C920 with all four at 0: true is fine.
    public static boolean WEBCAM_CALIBRATED = false;

    // The CELL frame may come out mirrored (left and right swapped) from the way the tags face
    // down. Test: HIVE Camera shows it: walk the robot to the right, and its x across the field
    // must go the same way as on the field. TODO(BioBuzz): check on a real field.
    public static boolean CELL_FRAME_MIRRORED = false;

    // A webcam that sends no picture for this long (while it should be streaming) is FAULTED:
    // usually a loose USB cable. Then the position fix stops, which is safe.
    public static double WEBCAM_NO_PICTURE_MS = 2000;

    // ---- The position fix (Requirements GR14, drive/CameraPoseFix.java) ----
    // When the HIVE camera sees our upward CELL clearly and the robot is nearly still, the
    // robot's x and y are corrected from the camera (never its heading). EVERY limit must hold.
    // A wrong fix is worse than none, so these are strict. TODO(BioBuzz): set from match logs.
    public static boolean POSE_FIX_ON = true;          // false = never correct (the camera still answers)
    public static int FIX_MIN_TAGS = 2;                // of the CELL's 4 tags
    public static double FIX_MAX_AGE_MS = 150;         // the picture must be newer than this
    public static double FIX_MAX_RANGE_IN = 72;        // the CELL must be nearer than this
    public static double FIX_MAX_SPEED_IN_PER_S = 2;   // the robot must be slower than this
    public static double FIX_MAX_HEADING_DIFF_DEG = 10;   // camera and Pinpoint headings must agree
    public static double FIX_MAX_JUMP_IN = 12;         // a bigger correction is refused (WARNING)
    public static double FIX_EVERY_MS = 500;           // at most one fix this often
    public static double FIX_MIN_JUMP_IN = 0.5;        // a smaller correction is skipped (already right)

    // ---- The AprilTags under the CELLS (Competition Manual TU06, section 9.9) ----
    // Each CELL has one sticker with FOUR AprilTags (36h11 family, 3.25 in), facing down. The
    // SDK knows each four as one group (a "cluster") and gives it one name:
    //   RED  CELL on the audience side:        34, 35, 36, 37   = our RED CELL A   "RED AUDIENCE"
    //   RED  CELL opposite the audience:       30, 31, 32, 33   = our RED CELL B   "RED SCORING"
    //   BLUE CELL opposite the audience:       42, 43, 44, 45   = our BLUE CELL A  "BLUE SCORING"
    //   BLUE CELL on the audience side:        38, 39, 40, 41   = our BLUE CELL B  "BLUE AUDIENCE"
    // BLUE CELL A is the one OPPOSITE the audience because BLUE places are RED places turned
    // half a turn around the field centre (FieldConfig). These numbers and names come from
    // the manual and the SDK: do not change them, unless a Team Update or a new SDK does.
    public static final int RED_CELL_A_FIRST_APRILTAG = 34;
    public static final int RED_CELL_B_FIRST_APRILTAG = 30;
    public static final int BLUE_CELL_A_FIRST_APRILTAG = 42;
    public static final int BLUE_CELL_B_FIRST_APRILTAG = 38;
    public static final String RED_CELL_A_SDK_NAME = "RED AUDIENCE";
    public static final String RED_CELL_B_SDK_NAME = "RED SCORING";
    public static final String BLUE_CELL_A_SDK_NAME = "BLUE SCORING";
    public static final String BLUE_CELL_B_SDK_NAME = "BLUE AUDIENCE";

    // ==================== Object camera (HuskyLens, colour recognition) ====================
    public static double OBJECT_SAMPLE_MS = 100;    // read the HuskyLens at most this often (each read takes a few ms)
    public static int OBJECT_IMAGE_WIDTH_PX = 320;  // HuskyLens picture width; the middle is at half of it

    // The HuskyLens gives each colour it LEARNED its own ID (1, 2, 3), in the order you teach
    // them (docs/CAMERA_GUIDE.md). Taught them in another order? Change these to match.
    // TODO(BioBuzz): train the HuskyLens, then check each colour with "Test: Object Camera".
    public static int RED_NECTAR_ID = 1;
    public static int BLUE_NECTAR_ID = 2;
    public static int POLLEN_ID = 3;                // yellow
}
