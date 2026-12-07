package org.firstinspires.ftc.teamcode.biobuzz.mechanisms;

import com.qualcomm.hardware.dfrobot.HuskyLens;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.CameraConfig;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.HardwareNames;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.TelemetryConfig;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.MatchInfo;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.MatchLogger;

/**
 * MENTORS: you do not need to change this file. Its numbers are in CameraConfig.
 *
 * ObjectCamera.java  -  the HuskyLens that recognises NECTAR and POLLEN by colour.   ROLE: mechanism
 * PATTERN: Adapter (the HuskyLens's boxes become plain answers) + Template Method.
 *
 * It only ANSWERS QUESTIONS; it never moves anything. Nothing acts on its answers yet: they
 * go to telemetry and the match log, so we can see how well it works first.
 *   seesRedNectar(), seesBlueNectar(), seesPollen()
 *   seesOurNectar(), seesOpponentNectar()    "ours" from MatchInfo's alliance
 *   getOffsetPx(id)    how far right (+) or left (-) of the picture's middle, in pixels
 *   getWidthPx(id)     how wide it looks (bigger = closer)
 *   getAgeMs()         how old these answers are
 * The HuskyLens learns its own ids (1, 2, 3) for the colours you teach it; which id is which
 * colour is in CameraConfig. It is read every CameraConfig.OBJECT_SAMPLE_MS, because each
 * read is a slow I2C command.
 *
 * TRACING A BUG: "OFF" -> HardwareNames.USE_OBJECT_HUSKYLENS is false. FAULTED "not found" ->
 * not in the robot configuration as a HuskyLens named "objectCamera"; "not answering" ->
 * its I2C cable. Wrong colours -> the HuskyLens screen, its training, the ids in CameraConfig,
 * and the lighting (docs/CAMERA_GUIDE.md).
 */
public class ObjectCamera extends Mechanism {

    private final HuskyLens huskyLens;
    private final ElapsedTime sinceRead = new ElapsedTime();
    private HuskyLens.Block[] blocks = new HuskyLens.Block[0];   // what it saw at the last read

    public ObjectCamera(HardwareMap hardwareMap) {
        super("objectCamera");
        if (!HardwareNames.USE_OBJECT_HUSKYLENS) {
            huskyLens = null;   // switched off in HardwareNames: never looked for, so it can't stop INIT
            return;
        }
        // tryGet, not get: a missing camera must not stop the whole OpMode. It is marked
        // FAULTED instead (urgent ALERT, telemetry line), and the rest of the robot runs.
        huskyLens = hardwareMap.tryGet(HuskyLens.class, HardwareNames.HUSKYLENS_OBJECT);
        if (huskyLens == null) {
            markFaulted("not found: add \"" + HardwareNames.HUSKYLENS_OBJECT
                    + "\" (type HuskyLens) to the robot configuration");
            return;
        }
        if (!huskyLens.knock()) {
            markFaulted("not answering: check its I2C cable (just powered on? wait 5 s, INIT again)");
            return;
        }
        huskyLens.selectAlgorithm(HuskyLens.Algorithm.COLOR_RECOGNITION);   // a camera setting, not a movement
    }

    // ---- What you can ask it ----
    /** False when the camera is switched off (HardwareNames.USE_OBJECT_HUSKYLENS). */
    public boolean isOn() {
        return HardwareNames.USE_OBJECT_HUSKYLENS;
    }

    public boolean seesRedNectar() {
        return findBlock(CameraConfig.RED_NECTAR_ID) != null;
    }

    public boolean seesBlueNectar() {
        return findBlock(CameraConfig.BLUE_NECTAR_ID) != null;
    }

    public boolean seesPollen() {
        return findBlock(CameraConfig.POLLEN_ID) != null;
    }

    /** NECTAR of our alliance's colour (MatchInfo). */
    public boolean seesOurNectar() {
        if (MatchInfo.isRed()) {
            return seesRedNectar();
        }
        return seesBlueNectar();
    }

    /** NECTAR of the other alliance's colour: we must not control it (G408). */
    public boolean seesOpponentNectar() {
        if (MatchInfo.isRed()) {
            return seesBlueNectar();
        }
        return seesRedNectar();
    }

    /** Pixels right (+) or left (-) of the picture's middle; 0 if that colour is not seen. */
    public double getOffsetPx(int learnedId) {
        HuskyLens.Block block = findBlock(learnedId);
        if (block == null) {
            return 0;
        }
        return block.x - CameraConfig.OBJECT_IMAGE_WIDTH_PX / 2.0;
    }

    /** How wide it looks, in pixels (0 if not seen). Bigger = closer. */
    public double getWidthPx(int learnedId) {
        HuskyLens.Block block = findBlock(learnedId);
        if (block == null) {
            return 0;
        }
        return block.width;
    }

    public double getAgeMs() {
        return sinceRead.milliseconds();
    }

    private HuskyLens.Block findBlock(int learnedId) {
        for (HuskyLens.Block block : blocks) {
            if (block.id == learnedId) {
                return block;
            }
        }
        return null;
    }

    // ---- Filled in for Mechanism ----
    @Override
    protected void update() {
        if (huskyLens == null) {
            return;   // switched off: nothing to read, nothing seen
        }
        if (sinceRead.milliseconds() < CameraConfig.OBJECT_SAMPLE_MS) {
            return;
        }
        HuskyLens.Block[] newBlocks = huskyLens.blocks();
        if (newBlocks == null) {
            newBlocks = new HuskyLens.Block[0];
        }
        blocks = newBlocks;
        sinceRead.reset();
    }

    @Override
    protected void addDetails(Telemetry t) {
        if (huskyLens == null) {
            t.addData("Object camera", "OFF (HardwareNames.USE_OBJECT_HUSKYLENS)");
            return;
        }
        String seen = "";
        if (seesRedNectar()) {
            seen += " red-NECTAR";
        }
        if (seesBlueNectar()) {
            seen += " blue-NECTAR";
        }
        if (seesPollen()) {
            seen += " POLLEN";
        }
        if (seen.isEmpty()) {
            seen = " nothing";
        }
        t.addData("Object camera", "sees" + seen);
    }

    @Override
    protected void addLogValues() {
        MatchLogger.value("obj_cam_red_nectar", seesRedNectar());
        MatchLogger.value("obj_cam_blue_nectar", seesBlueNectar());
        MatchLogger.value("obj_cam_pollen", seesPollen());
        MatchLogger.value("obj_cam_age_ms", getAgeMs());
    }

    @Override
    protected boolean isTelemetryOn() {
        return TelemetryConfig.OBJECT_CAMERA;
    }
}
