package org.firstinspires.ftc.teamcode.biobuzz.subsystems;

import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.teamcode.biobuzz.mechanisms.HiveCamera;
import org.firstinspires.ftc.teamcode.biobuzz.mechanisms.ObjectCamera;

/**
 * STUDENTS: you will change this file.
 *
 * VisionSubsystem.java  -  our cameras.                                       ROLE: subsystem
 *
 * Owns up to two cameras. Each is OPTIONAL: switched on or off in HardwareNames, and a missing
 * one is FAULTED without stopping the robot (docs/CAMERA_GUIDE.md).
 *   HiveCamera    a USB webcam looking UP at the AprilTags under the CELLS: where the robot is
 *   ObjectCamera  the HuskyLens: red NECTAR, blue NECTAR, POLLEN, by colour
 * They only answer questions and never move anything. Robot updates them, shows their
 * telemetry and logs them.
 * ADD A QUESTION HERE when an OpMode or Robot needs one, for example
 *     public boolean seesPollen() { return objectCamera.seesPollen(); }
 */
public class VisionSubsystem extends Subsystem {

    private final HiveCamera hiveCamera;
    private final ObjectCamera objectCamera;

    public VisionSubsystem(HardwareMap hardwareMap) {
        // super(...) runs the Subsystem constructor first and gives this subsystem its name.
        // The name labels telemetry, match logs and fault messages. It must be the first line.
        super("vision");
        hiveCamera = new HiveCamera(hardwareMap);
        addMechanism(hiveCamera);
        objectCamera = new ObjectCamera(hardwareMap);
        addMechanism(objectCamera);
    }

    // ---- HIVE camera (drive/CameraPoseFix uses these) ----
    /** Switched on and not FAULTED. */
    public boolean isHiveCameraWorking() {
        return hiveCamera.isOn() && !hiveCamera.isFaulted();
    }

    /** Is our upward CELL in view of the HIVE camera? */
    public boolean seesUpCell() {
        return hiveCamera.seesUpCell();
    }

    public int getTagsSeen() {
        return hiveCamera.getTagsSeen();
    }

    public double getCellRangeIn() {
        return hiveCamera.getRangeIn();
    }

    public double getPictureAgeMs() {
        return hiveCamera.getAgeMs();
    }

    public double getRobotXInCellIn() {
        return hiveCamera.getRobotXInCellIn();
    }

    public double getRobotYInCellIn() {
        return hiveCamera.getRobotYInCellIn();
    }

    public double getRobotForwardInCellDeg() {
        return hiveCamera.getRobotForwardInCellDeg();
    }

    /** Does the HIVE camera see our OTHER CELL (not the one MatchInfo says is up)? */
    public boolean seesOurOtherCell() {
        return hiveCamera.getOtherCellSeen().equals(HiveCamera.ourOtherCellSdkName());
    }

    // ---- Object camera ----
    public boolean seesOurNectar() {
        return objectCamera.seesOurNectar();
    }

    public boolean seesOpponentNectar() {
        return objectCamera.seesOpponentNectar();
    }

    public boolean seesPollen() {
        return objectCamera.seesPollen();
    }
}
