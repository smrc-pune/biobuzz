package org.firstinspires.ftc.teamcode.biobuzz.drive;

import com.pedropathing.math.Pose;
import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.CameraConfig;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.MatchInfo;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.MatchLogger;
import org.firstinspires.ftc.teamcode.biobuzz.subsystems.VisionSubsystem;

/**
 * MENTORS: you do not need to change this file. Its limits are in CameraConfig ("The position fix").
 *
 * CameraPoseFix.java  -  correct the robot's x and y from the HIVE camera.     ROLE: drive helper
 * Requirements GR14; docs/DESIGN-REVIEW.md, section 15.
 *
 * Robot calls update() once per loop, after the drive. It corrects x and y (NEVER the heading:
 * the Pinpoint's is better) only when EVERY one of these holds:
 *   the fix is on (CameraConfig.POSE_FIX_ON), the camera works and is calibrated,
 *   the Pinpoint is READY, our UPWARD CELL is in view with at least FIX_MIN_TAGS of its 4 tags,
 *   the picture is fresh, the CELL is near, the robot is nearly still,
 *   the camera's heading agrees with the Pinpoint's, and the jump is not too big
 *   (a jump under FIX_MIN_JUMP_IN is skipped: the pose is already right).
 * When the pose was NOT known (S1), a fix that passes makes it known: the S2 buttons work again.
 *
 * MATCH LOG: EVENT POSE_FIX (each fix and its size), POSE_FIX_REFUSED:<why> (when the reason
 * changes, not every loop), CELL_MISMATCH (the camera sees our other CELL: was a TIP missed?).
 * TRACING A BUG: no fixes -> telemetry "Camera fix" (HIVE_CAMERA on) says why. Fixes that move
 * the robot to the wrong place -> CameraConfig.POSE_FIX_ON = false, then docs/CAMERA_GUIDE.md step 7.
 */
public class CameraPoseFix {

    private final Drive drive;
    private final VisionSubsystem vision;
    private final ElapsedTime sinceFix = new ElapsedTime();
    private int fixCount = 0;
    private double lastJumpIn = 0;
    private String lastRefusal = "";
    private boolean sawOtherCell = false;

    public CameraPoseFix(Drive drive, VisionSubsystem vision) {
        this.drive = drive;
        this.vision = vision;
    }

    /** Once per loop, after drive.update(). */
    public void update() {
        if (!vision.isHiveCameraWorking()) {
            return;   // no webcam, or FAULTED: nothing to do
        }
        noteOtherCell();
        if (!CameraConfig.POSE_FIX_ON) {
            refuse("switched off (CameraConfig.POSE_FIX_ON)");
            return;
        }
        if (!CameraConfig.WEBCAM_CALIBRATED) {
            refuse("camera not calibrated");
            return;
        }
        if (!vision.seesUpCell() || sinceFix.milliseconds() < CameraConfig.FIX_EVERY_MS) {
            return;   // nothing to fix from, or fixed a moment ago
        }
        if (drive.getSpeedInPerS() > CameraConfig.FIX_MAX_SPEED_IN_PER_S) {
            return;   // moving: normal, not worth a log line
        }
        if (drive.getPinpointStatus() != GoBildaPinpointDriver.DeviceStatus.READY) {
            refuse("Pinpoint not READY");
            return;
        }
        if (vision.getTagsSeen() < CameraConfig.FIX_MIN_TAGS) {
            refuse("too few tags");
            return;
        }
        if (vision.getPictureAgeMs() > CameraConfig.FIX_MAX_AGE_MS) {
            refuse("picture too old");
            return;
        }
        if (vision.getCellRangeIn() > CameraConfig.FIX_MAX_RANGE_IN) {
            refuse("CELL too far");
            return;
        }
        Pose fromCamera = FieldPaths.fieldPoseFromUpCell(vision.getRobotXInCellIn(),
                vision.getRobotYInCellIn(), vision.getRobotForwardInCellDeg(), MatchInfo.isRed());
        double headingDiffDeg = AngleUnit.normalizeDegrees(
                Math.toDegrees(fromCamera.heading()) - drive.getHeadingDegrees());
        if (Math.abs(headingDiffDeg) > CameraConfig.FIX_MAX_HEADING_DIFF_DEG) {
            refuse(String.format("headings differ by %.0f deg", headingDiffDeg));
            return;
        }
        boolean wasKnown = drive.isPoseKnown();
        double jumpIn = FieldPaths.distanceIn(fromCamera, drive.getPose());
        if (wasKnown && jumpIn > CameraConfig.FIX_MAX_JUMP_IN) {
            if (refuse(String.format("jump too big (%.0f in)", jumpIn))) {
                drive.warn(String.format("camera fix refused: %.0f in from where we think we are", jumpIn));
            }
            return;
        }
        if (wasKnown && jumpIn < CameraConfig.FIX_MIN_JUMP_IN) {
            sinceFix.reset();   // already right: nothing to correct, look again later
            return;
        }
        applyFix(fromCamera, jumpIn, wasKnown);
    }

    private void applyFix(Pose fromCamera, double jumpIn, boolean wasKnown) {
        drive.correctPosition(fromCamera.x(), fromCamera.y(), "camera");
        fixCount++;
        lastJumpIn = jumpIn;
        lastRefusal = "";
        sinceFix.reset();
        String text = String.format("moved %.1f in to (%.1f, %.1f), %d tags", jumpIn,
                fromCamera.x(), fromCamera.y(), vision.getTagsSeen());
        if (!wasKnown) {
            text = "pose now known at (" + String.format("%.1f, %.1f", fromCamera.x(), fromCamera.y()) + ")";
        }
        MatchLogger.event("POSE_FIX", text);
    }

    /** Log WHY no fix, once each time the reason changes. @return true when it is a new reason. */
    private boolean refuse(String reason) {
        if (reason.equals(lastRefusal)) {
            return false;
        }
        lastRefusal = reason;
        MatchLogger.event("POSE_FIX_REFUSED", reason);
        return true;
    }

    /** Our other CELL in view: maybe the operator missed a TIP press. Logged, never used. */
    private void noteOtherCell() {
        boolean seesOther = vision.seesOurOtherCell();
        if (seesOther && !sawOtherCell) {
            MatchLogger.event("CELL_MISMATCH", "camera sees our CELL that should be down; up CELL is " + MatchInfo.getUpCellName());
        }
        sawOtherCell = seesOther;
    }

    // ---- Telemetry and the match log ----
    public void addTelemetry(Telemetry t) {
        if (!vision.isHiveCameraWorking()) {
            return;
        }
        String last = "none yet";
        if (fixCount > 0) {
            last = String.format("last %.1f in, %.0f s ago", lastJumpIn, sinceFix.seconds());
        }
        String why = "";
        if (!lastRefusal.isEmpty()) {
            why = "; refused: " + lastRefusal;
        }
        t.addData("Camera fix", "%d fixes, %s%s", fixCount, last, why);
    }

    public void addLogData() {
        MatchLogger.value("pose_fix_count", fixCount);
        MatchLogger.value("pose_fix_last_jump_in", lastJumpIn);
    }
}
