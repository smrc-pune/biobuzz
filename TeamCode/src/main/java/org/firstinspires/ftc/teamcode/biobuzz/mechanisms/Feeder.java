package org.firstinspires.ftc.teamcode.biobuzz.mechanisms;

import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.FeederConfig;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.HardwareNames;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.TelemetryConfig;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.MatchLogger;

/**
 * STUDENTS: you will change this file.
 *
 * Feeder.java  -  the WINDMILL that pushes balls from the hopper into the flywheel.  ROLE: mechanism
 * PATTERN: Adapter + Template Method.
 *
 * THE HARDWARE (goBILDA StarterBot): a 4-paddle windmill turned by a CONTINUOUS servo.
 * While it turns, each paddle pushes the next ball into the flywheel. When it stops, the
 * paddles usually keep the balls back, but it can stop at any angle and leave a gap.
 *
 *   feed()      turn the windmill: balls go into the flywheel, one after another
 *   hold()      stop the windmill: balls stay in the hopper (the safe state)
 *   holdBack()  turn slowly backwards: the paddles push balls away from the flywheel
 *               (FeederConfig.HOLD_BACK_ON = false makes this the same as hold())
 *   unjam()     turn it backwards a little, to free a stuck ball
 * WHEN to feed is not decided here: LaunchStateMachine feeds only while the flywheel is
 * fast enough, and for how long (LauncherConfig.FEED_TOTAL_MS).
 *
 * TRACING A BUG: the windmill turns the wrong way -> flip SERVO_FEEDER_REVERSED in
 * HardwareNames. Balls jam while the intake runs -> FeederConfig.HOLD_BACK_POWER closer to 0,
 * or HOLD_BACK_ON = false. Balls jam or fly weakly -> FeederConfig.FEED_POWER, with "Test: Feeder".
 */
public class Feeder extends Mechanism {

    private final CRServo windmill;
    // What we were asked to do. update() looks the power up in FeederConfig EVERY loop, so a
    // power changed in the Dashboard is used at once.
    private boolean feeding = false;
    private boolean unjamming = false;
    private boolean holdingBack = false;
    private double power = 0;    // what we asked for; kept so the log never reads hardware

    public Feeder(HardwareMap hardwareMap) {
        super("feeder");
        windmill = hardwareMap.get(CRServo.class, HardwareNames.SERVO_FEEDER);
        if (HardwareNames.SERVO_FEEDER_REVERSED) {
            windmill.setDirection(DcMotorSimple.Direction.REVERSE);
        } else {
            windmill.setDirection(DcMotorSimple.Direction.FORWARD);
        }
        // Nothing moves here: robots must stay still during INIT (rule G304.H).
    }

    // ---- What the feeder can do ----
    public void feed() {
        feeding = true;
        unjamming = false;
        holdingBack = false;
        applyPower();
    }

    public void hold() {
        feeding = false;
        unjamming = false;
        holdingBack = false;
        applyPower();
    }

    public void holdBack() {
        feeding = false;
        unjamming = false;
        holdingBack = true;
        applyPower();
    }

    public void unjam() {
        feeding = false;
        unjamming = true;
        holdingBack = false;
        applyPower();
    }

    // ---- What you can ask it ----
    public boolean isFeeding() {
        return feeding;
    }

    public boolean isHoldingBack() {
        return holdingBack;
    }

    public boolean isUnjamming() {
        return unjamming;
    }

    public double getPower() {
        return power;
    }

    /** Look up the power for what we were asked to do in FeederConfig, and send it. */
    private void applyPower() {
        if (feeding) {
            setPower(FeederConfig.FEED_POWER);
        } else if (unjamming) {
            setPower(FeederConfig.UNJAM_POWER);
        } else if (holdingBack && FeederConfig.HOLD_BACK_ON) {
            setPower(FeederConfig.HOLD_BACK_POWER);
        } else {
            setPower(0);
        }
    }

    private void setPower(double newPower) {
        if (isFaulted()) {
            return;
        }
        if (newPower == power) {
            return;   // a servo command is a hub write: only send changes
        }
        MatchLogger.event("FEEDER", String.format("power %.2f", newPower));
        power = newPower;
        windmill.setPower(power);
    }

    // ---- Filled in for Mechanism ----
    @Override
    protected void update() {
        applyPower();   // a power changed in the Dashboard is used at once
    }

    @Override
    protected void stop() {
        if (power != 0) {
            MatchLogger.event("FEEDER", "off");
        }
        feeding = false;
        unjamming = false;
        holdingBack = false;
        power = 0;
        windmill.setPower(0);
    }

    @Override
    protected void addDetails(Telemetry t) {
        String what = "HOLDING";
        if (feeding) {
            what = "FEEDING";
        }
        if (unjamming) {
            what = "UNJAMMING";
        }
        if (holdingBack && FeederConfig.HOLD_BACK_ON) {
            what = "HOLDING BACK";
        }
        t.addData("Feeder", what + String.format("  (windmill power %.2f)", power));
    }

    @Override
    protected void addLogValues() {
        MatchLogger.value("feeder_power", power);
    }

    @Override
    protected boolean isTelemetryOn() {
        return TelemetryConfig.FEEDER;
    }
}
