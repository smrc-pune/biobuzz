package org.firstinspires.ftc.teamcode.biobuzz.mechanisms;

import android.util.Size;

import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
import org.firstinspires.ftc.robotcore.external.hardware.camera.controls.ExposureControl;
import org.firstinspires.ftc.robotcore.external.hardware.camera.controls.GainControl;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Position;
import org.firstinspires.ftc.robotcore.external.navigation.YawPitchRollAngles;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.CameraConfig;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.HardwareNames;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.TelemetryConfig;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.Alerts;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.MatchInfo;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.MatchLogger;
import org.firstinspires.ftc.vision.VisionPortal;
import org.firstinspires.ftc.vision.apriltag.AprilTagClusterDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagGameDatabase;
import org.firstinspires.ftc.vision.apriltag.AprilTagProcessor;

import java.util.ArrayList;
import java.util.concurrent.TimeUnit;

/**
 * MENTORS: you do not need to change this file. Its numbers are in CameraConfig.
 *
 * HiveCamera.java  -  the USB webcam that looks UP at the AprilTags under the CELLS.   ROLE: mechanism
 * PATTERN: Adapter (the SDK's VisionPortal becomes plain answers) + Template Method.
 *
 * Any USB webcam works (ours: Arducam OV9281). The SDK's VisionPortal reads every picture on
 * its OWN thread, not in our loop; update() only copies the newest answers, which is quick.
 * The SDK knows the BIOBUZZ tags: each CELL's four tags are one group (a "cluster"), seen
 * as one thing with one position. It only ANSWERS QUESTIONS about OUR UPWARD CELL
 * (MatchInfo says which); it never moves anything and never changes the pose itself:
 *   seesUpCell()                is our upward CELL in view?
 *   getTagsSeen()               how many of its 4 tags (more = a steadier answer)
 *   getRangeIn(), getBearingDeg()  how far, and which way, from the camera
 *   getRobotXInCellIn(), getRobotYInCellIn(), getRobotForwardInCellDeg()
 *                               where the robot is under that CELL; FieldPaths.fieldPoseFromUpCell(...)
 *                               turns these into a field position
 *   getOtherCellSeen()          the name of another CELL it sees ("" if none)
 *   getAgeMs()                  how old the picture behind these answers is
 *
 * TRACING A BUG: "OFF" -> HardwareNames.USE_HIVE_WEBCAM is false. FAULTED "not found" -> not
 * in the robot configuration as a Webcam named "hiveCamera". FAULTED "camera ERROR" -> USB
 * cable, or a picture size it does not offer (CameraConfig.WEBCAM_WIDTH_PX). Sees nothing ->
 * exposure, gain and the lights (docs/CAMERA_GUIDE.md). Position wrong -> the mount numbers
 * in CameraConfig, its calibration, CameraConfig.CELL_FRAME_MIRRORED and the FieldConfig CELLS.
 */
public class HiveCamera extends Mechanism {

    private final VisionPortal portal;
    private final AprilTagProcessor tagFinder;
    private boolean exposureDone = false;

    // The newest answers about our upward CELL, copied in update().
    private boolean seesUpCell = false;
    private int tagsSeen = 0;
    private double rangeIn = 0;
    private double bearingDeg = 0;
    private double robotXInCellIn = 0;
    private double robotYInCellIn = 0;
    private double robotForwardInCellDeg = 0;
    private String otherCellSeen = "";
    private long pictureNanoTime = System.nanoTime();   // when the picture behind the answers was taken
    private final ElapsedTime sinceNewPicture = new ElapsedTime();   // any picture, with or without tags

    public HiveCamera(HardwareMap hardwareMap) {
        super("hiveCamera");
        if (!HardwareNames.USE_HIVE_WEBCAM) {
            portal = null;      // switched off in HardwareNames: never looked for, so it can't stop INIT
            tagFinder = null;
            return;
        }
        // tryGet, not get: a missing camera must not stop the whole OpMode. It is marked
        // FAULTED instead (urgent ALERT, telemetry line), and the rest of the robot runs.
        WebcamName webcam = hardwareMap.tryGet(WebcamName.class, HardwareNames.WEBCAM_HIVE);
        if (webcam == null) {
            portal = null;
            tagFinder = null;
            markFaulted("not found: add \"" + HardwareNames.WEBCAM_HIVE + "\" (type Webcam) to the robot configuration");
            return;
        }
        // Where the camera sits on the robot, so the SDK answers for the robot's CENTRE.
        // The lens numbers: if one of them is 0, the SDK looks for the camera in its own list.
        tagFinder = new AprilTagProcessor.Builder()
                .setLensIntrinsics(CameraConfig.WEBCAM_FOCAL_X_PX, CameraConfig.WEBCAM_FOCAL_Y_PX,
                        CameraConfig.WEBCAM_CENTRE_X_PX, CameraConfig.WEBCAM_CENTRE_Y_PX)
                .setTagLibrary(AprilTagGameDatabase.getBioBuzzTagLibrary())
                .setOutputUnits(DistanceUnit.INCH, AngleUnit.DEGREES)
                .setCameraPose(
                        new Position(DistanceUnit.INCH, CameraConfig.WEBCAM_RIGHT_IN,
                                CameraConfig.WEBCAM_FORWARD_IN, CameraConfig.WEBCAM_UP_IN, 0),
                        new YawPitchRollAngles(AngleUnit.DEGREES, CameraConfig.WEBCAM_YAW_DEG,
                                CameraConfig.WEBCAM_PITCH_DEG, CameraConfig.WEBCAM_ROLL_DEG, 0))
                .build();
        tagFinder.setDecimation((float) CameraConfig.WEBCAM_DECIMATION);
        portal = new VisionPortal.Builder()
                .setCamera(webcam)
                .setCameraResolution(new Size(CameraConfig.WEBCAM_WIDTH_PX, CameraConfig.WEBCAM_HEIGHT_PX))
                // MJPEG = compressed pictures. The Arducam sends 640 x 480 only this way.
                .setStreamFormat(VisionPortal.StreamFormat.MJPEG)
                .enableLiveView(false)   // saves the Control Hub's CPU; FTC Dashboard can show it
                .addProcessor(tagFinder)
                .build();
        // A camera is not an actuator: streaming during INIT is allowed.
    }

    // ---- What you can ask it ----
    /** False when the camera is switched off (HardwareNames.USE_HIVE_WEBCAM). */
    public boolean isOn() {
        return HardwareNames.USE_HIVE_WEBCAM;
    }

    public boolean seesUpCell() {
        return seesUpCell;
    }

    /** How many of the upward CELL's 4 tags are in view (0 to 4). */
    public int getTagsSeen() {
        return tagsSeen;
    }

    /** From the camera to the CELL, in inches (0 if not seen). */
    public double getRangeIn() {
        return rangeIn;
    }

    /** Which way the CELL is from the middle of the picture, in degrees (0 if not seen). */
    public double getBearingDeg() {
        return bearingDeg;
    }

    /** Where the robot's centre is under the upward CELL, along its tag strip (inches). */
    public double getRobotXInCellIn() {
        return robotXInCellIn;
    }

    /** ... and across its tag strip (inches). */
    public double getRobotYInCellIn() {
        return robotYInCellIn;
    }

    /** Which way the robot's front points, measured from the tag strip (degrees). */
    public double getRobotForwardInCellDeg() {
        return robotForwardInCellDeg;
    }

    /** The SDK name of another CELL in view, for example "RED SCORING", or "". */
    public String getOtherCellSeen() {
        return otherCellSeen;
    }

    /** How old the picture behind these answers is, in ms. */
    public double getAgeMs() {
        return (System.nanoTime() - pictureNanoTime) / 1e6;
    }

    /** OPENING_CAMERA_DEVICE, STREAMING, ERROR, ... or "OFF". */
    public String getCameraState() {
        if (portal == null) {
            return "OFF";
        }
        return portal.getCameraState().toString();
    }

    public double getFps() {
        if (portal == null) {
            return 0;
        }
        return portal.getFps();
    }

    /** The SDK name of our upward CELL's cluster (CameraConfig lists them). */
    public static String upCellSdkName() {
        if (MatchInfo.isRed()) {
            if (MatchInfo.isCellAUp()) {
                return CameraConfig.RED_CELL_A_SDK_NAME;
            }
            return CameraConfig.RED_CELL_B_SDK_NAME;
        }
        if (MatchInfo.isCellAUp()) {
            return CameraConfig.BLUE_CELL_A_SDK_NAME;
        }
        return CameraConfig.BLUE_CELL_B_SDK_NAME;
    }

    /** The SDK name of our OTHER CELL (the one not up now): seeing it may mean a TIP was missed. */
    public static String ourOtherCellSdkName() {
        if (MatchInfo.isRed()) {
            if (MatchInfo.isCellAUp()) {
                return CameraConfig.RED_CELL_B_SDK_NAME;
            }
            return CameraConfig.RED_CELL_A_SDK_NAME;
        }
        if (MatchInfo.isCellAUp()) {
            return CameraConfig.BLUE_CELL_B_SDK_NAME;
        }
        return CameraConfig.BLUE_CELL_A_SDK_NAME;
    }

    // ---- Filled in for Mechanism ----
    @Override
    protected void update() {
        if (portal == null) {
            return;   // switched off: nothing to read, no CELL seen
        }
        if (portal.getCameraState() == VisionPortal.CameraState.ERROR) {
            markFaulted("camera ERROR: check the USB cable, and that it offers "
                    + CameraConfig.WEBCAM_WIDTH_PX + " x " + CameraConfig.WEBCAM_HEIGHT_PX);
            return;
        }
        if (portal.getCameraState() != VisionPortal.CameraState.STREAMING) {
            sinceNewPicture.reset();   // still starting: answers stay "not seen"
            return;
        }
        setExposureOnce();
        // getFreshDetections() is null when no NEW picture came since the last loop: keep the last answers.
        ArrayList<AprilTagDetection> detections = tagFinder.getFreshDetections();
        if (detections == null) {
            if (sinceNewPicture.milliseconds() > CameraConfig.WEBCAM_NO_PICTURE_MS) {
                markFaulted("no pictures for " + (int) CameraConfig.WEBCAM_NO_PICTURE_MS + " ms: check the USB cable");
            }
            return;
        }
        sinceNewPicture.reset();
        copyAnswers(detections);
    }

    /** Keep the answers about our upward CELL from this picture; note any other CELL. */
    private void copyAnswers(ArrayList<AprilTagDetection> detections) {
        seesUpCell = false;
        tagsSeen = 0;
        otherCellSeen = "";
        String upName = upCellSdkName();
        for (AprilTagDetection detection : detections) {
            if (!(detection instanceof AprilTagClusterDetection)) {
                continue;   // a tag outside the BIOBUZZ CELLS
            }
            AprilTagClusterDetection cell = (AprilTagClusterDetection) detection;
            if (!cell.metadata.name.equals(upName)) {
                otherCellSeen = cell.metadata.name;
                continue;
            }
            if (cell.ftcPose == null || cell.robotPose == null) {
                continue;
            }
            seesUpCell = true;
            tagsSeen = Math.round(cell.percentClusterFound * 4 / 100f);
            rangeIn = cell.ftcPose.range;
            bearingDeg = cell.ftcPose.bearing;
            double x = cell.robotPose.getPosition().x;
            double y = cell.robotPose.getPosition().y;
            // The SDK's robot faces its own +y, so its "forward" is 90 degrees past its yaw.
            double forward = cell.robotPose.getOrientation().getYaw(AngleUnit.DEGREES) + 90;
            if (CameraConfig.CELL_FRAME_MIRRORED) {
                y = -y;
                forward = -forward;
            }
            robotXInCellIn = x;
            robotYInCellIn = y;
            robotForwardInCellDeg = forward;
            pictureNanoTime = cell.frameAcquisitionNanoTime;
        }
    }

    /** Exposure and gain can only be set once the camera is streaming. Manual only if it can. */
    private void setExposureOnce() {
        if (exposureDone) {
            return;
        }
        exposureDone = true;
        if (CameraConfig.WEBCAM_EXPOSURE_MS <= 0) {
            return;   // automatic, the camera's own choice
        }
        ExposureControl exposure = portal.getCameraControl(ExposureControl.class);
        if (exposure == null || !exposure.isExposureSupported()
                || !exposure.isModeSupported(ExposureControl.Mode.Manual)) {
            Alerts.raise("hiveCamera: this webcam has no manual exposure; using automatic", false);
            return;
        }
        exposure.setMode(ExposureControl.Mode.Manual);
        exposure.setExposure((long) CameraConfig.WEBCAM_EXPOSURE_MS, TimeUnit.MILLISECONDS);
        GainControl gain = portal.getCameraControl(GainControl.class);
        if (gain != null) {
            int value = Math.max(gain.getMinGain(), Math.min(gain.getMaxGain(), CameraConfig.WEBCAM_GAIN));
            gain.setGain(value);
        }
    }

    @Override
    protected void close() {
        if (portal != null) {
            portal.close();   // hand the webcam back, so the next OpMode can open it
        }
    }

    @Override
    protected void addDetails(Telemetry t) {
        if (portal == null) {
            t.addData("HIVE camera", "OFF (HardwareNames.USE_HIVE_WEBCAM)");
            return;
        }
        if (!seesUpCell) {
            t.addData("HIVE camera", "%s CELL not seen (%s)", upCellSdkName(), getCameraState());
        } else {
            t.addData("HIVE camera", "%d of 4 tags, %.0f in; robot at x %+.1f y %+.1f in, %.0f deg from the CELL",
                    tagsSeen, rangeIn, robotXInCellIn, robotYInCellIn, robotForwardInCellDeg);
        }
        if (!CameraConfig.WEBCAM_CALIBRATED) {
            t.addData("HIVE camera", "not calibrated: distances are rough (CameraConfig.WEBCAM_CALIBRATED)");
        }
        if (TelemetryConfig.DETAILS) {
            t.addData("HIVE camera state", "%s, %.0f fps, other CELL: %s", getCameraState(), getFps(), otherCellSeen);
        }
    }

    @Override
    protected void addLogValues() {
        MatchLogger.value("hive_cam_up_cell_seen", seesUpCell);
        MatchLogger.value("hive_cam_tags", tagsSeen);
        MatchLogger.value("hive_cam_range_in", rangeIn);
        MatchLogger.value("hive_cam_x_in_cell", robotXInCellIn);
        MatchLogger.value("hive_cam_y_in_cell", robotYInCellIn);
        MatchLogger.value("hive_cam_forward_in_cell_deg", robotForwardInCellDeg);
        MatchLogger.value("hive_cam_age_ms", getAgeMs());
        MatchLogger.value("hive_cam_other_cell_seen", !otherCellSeen.isEmpty());
    }

    @Override
    protected boolean isTelemetryOn() {
        return TelemetryConfig.HIVE_CAMERA;
    }
}
