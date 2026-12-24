package org.firstinspires.ftc.teamcode.biobuzz.subsystems;

import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.teamcode.biobuzz.drive.Drive;
import org.firstinspires.ftc.teamcode.biobuzz.drive.FieldPaths;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.MatchInfo;
import org.firstinspires.ftc.teamcode.biobuzz.mechanisms.Feeder;
import org.firstinspires.ftc.teamcode.biobuzz.mechanisms.Launcher;
import org.firstinspires.ftc.teamcode.biobuzz.statemachines.LaunchStateMachine;

/**
 * STUDENTS: you will change this file.
 *
 * ShooterSubsystem.java  -  launching balls into the upward CELL.             ROLE: subsystem
 *
 *   OpMode:  robot.shooter.launch()      robot.shooter.cancelLaunch()    robot.shooter.spinUp()
 *            robot.shooter.isLaunching() robot.shooter.isUpToSpeed()     robot.shooter.getAimHeadingDeg()
 *            robot.shooter.holdPreloads() (Auto INIT only)               robot.shooter.stop()
 *            robot.shooter.unjam()       robot.shooter.stopUnjam()
 *   Robot:   setIntakeOn(...) every loop
 *
 * Owns: Feeder + Launcher, and LaunchStateMachine (which uses both). Because the state
 * machine and the manual commands both live HERE, this is the one file that keeps them
 * from fighting: spinUp() does nothing while a launch is running.
 * Uses Drive only to ask where we are (for the aim).
 * ADD A MENU METHOD HERE when an OpMode needs something new from the shooter.
 */
public class ShooterSubsystem extends Subsystem {

    private final Feeder feeder;
    private final Launcher launcher;
    private final LaunchStateMachine launchStateMachine;
    private final Drive drive;

    public ShooterSubsystem(HardwareMap hardwareMap, Drive drive) {
        // super(...) runs the Subsystem constructor first and gives this subsystem its name.
        // The name labels telemetry, match logs and fault messages. It must be the first line.
        super("shooter");
        this.drive = drive;
        feeder = new Feeder(hardwareMap);
        launcher = new Launcher(hardwareMap);
        launchStateMachine = new LaunchStateMachine(feeder, launcher);   // given what it uses
        addMechanism(feeder);
        addMechanism(launcher);
        addStateMachine(launchStateMachine);
    }

    // ==================== THE MENU ====================

    /** Launch everything in the hopper (best from our launch spot). */
    public void launch() {
        if (feeder.isUnjamming()) {
            return;   // the operator is holding X: let go first, then launch
        }
        launchStateMachine.start();
    }

    /** Stop launching at once: balls held back, flywheel at idle (Auto's launch timeout). */
    public void cancelLaunch() {
        launchStateMachine.cancel();
    }

    /** Spin the flywheel up early, to the launch speed (operator's Y). */
    public void spinUp() {
        if (launchStateMachine.isBusy()) {
            return;   // the state machine already controls the speed
        }
        launcher.spinUp();
    }

    /** Free a stuck ball: windmill backwards while the operator holds X. Cancels a launch first. */
    public void unjam() {
        launchStateMachine.cancel();
        feeder.unjam();
    }

    /** X let go: windmill stopped (setIntakeOn() starts the slow hold back again if it is needed). */
    public void stopUnjam() {
        feeder.hold();
    }

    /** Auto INIT only: keep the 4 preloaded balls in (windmill stopped; it does not move, G304). */
    public void holdPreloads() {
        feeder.hold();
    }

    /**
     * Robot.update() calls this every loop. While the intake is on, or the flywheel is spun up
     * early (operator's Y), the windmill turns slowly backwards so no ball reaches the flywheel.
     * Switch: FeederConfig.HOLD_BACK_ON.
     */
    public void setIntakeOn(boolean intakeOn) {
        if (launchStateMachine.isBusy()) {
            return;   // the state machine already controls the windmill
        }
        if (feeder.isUnjamming()) {
            return;   // the operator is holding X
        }
        if (intakeOn || launcher.isLaunchSpeedWanted()) {
            feeder.holdBack();
        } else if (feeder.isHoldingBack()) {
            feeder.hold();
        }
    }

    // stop() comes from Subsystem: launch cancelled, feeder and flywheel stopped.

    // ==================== QUESTIONS ====================

    public boolean isLaunching() {
        return launchStateMachine.isBusy();
    }

    public boolean isUpToSpeed() {
        return launcher.isUpToSpeed();
    }

    public double getRpm() {
        return launcher.getRpm();
    }

    public double getTargetRpm() {
        return launcher.getTargetRpm();
    }

    /** The heading that points the launcher at the upward CELL from where we are (aim button). */
    public double getAimHeadingDeg() {
        return FieldPaths.aimHeadingDeg(drive.getPose(), MatchInfo.isRed());
    }

    @Override
    public String getStatusText() {
        if (launcher.isUpToSpeed()) {
            return "launcher READY";
        }
        if (launcher.getTargetRpm() > 0) {
            return "launcher spinning";
        }
        return "launcher -";
    }
}
