package org.firstinspires.ftc.teamcode.biobuzz.testing;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;

import org.firstinspires.ftc.teamcode.biobuzz.configurations.HardwareNames;
import org.firstinspires.ftc.teamcode.biobuzz.configurations.LauncherConfig;

/**
 * FlywheelPidfTuning.java  -  measure the flywheel's top speed, get its PIDF. ROLE: OpMode (tuning)
 * A one-time job on a new robot (or a changed flywheel). Step by step: docs/PIDF_TUNING.md.
 *
 * CONTROLS (gamepad 1):   X = run at full power and measure    B = stop
 * Wait until "Top speed" stops rising (about 3 s), then press B.
 *
 * It drives the motor directly (not through Launcher): full power, no speed control, and it
 * keeps the highest speed it sees. From it, REV's formulas give the PIDF numbers
 * (docs.revrobotics.com/first-global/fgc-pid):
 *   F = 32767 / top speed in ticks per second,  P = 0.1 x F,  I = 0.1 x P,  D = 0.
 * Type them into LauncherConfig (SPEED_F, SPEED_P, SPEED_I, SPEED_D), then check the
 * speed with "Test: Flywheel".
 *
 * Use a charged battery: the top speed, and so F, depends on it.
 */
@TeleOp(name = "Tuning: Flywheel PIDF", group = "Tuning")
public class FlywheelPidfTuning extends OpMode {

    private DcMotorEx flywheel;
    private boolean running = false;
    private double topTicksPerSecond = 0;

    @Override
    public void init() {
        flywheel = hardwareMap.get(DcMotorEx.class, HardwareNames.MOTOR_LAUNCHER);
        if (HardwareNames.MOTOR_LAUNCHER_REVERSED) {
            flywheel.setDirection(DcMotor.Direction.REVERSE);
        } else {
            flywheel.setDirection(DcMotor.Direction.FORWARD);
        }
        flywheel.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);   // the encoder is still read
        flywheel.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
    }

    @Override
    public void loop() {
        if (gamepad1.x && !running) {
            running = true;
            topTicksPerSecond = 0;   // a new measurement
            flywheel.setPower(1.0);
        }
        if (gamepad1.b && running) {
            running = false;
            flywheel.setPower(0);
        }

        double ticksPerSecond = Math.abs(flywheel.getVelocity());
        if (running) {
            topTicksPerSecond = Math.max(topTicksPerSecond, ticksPerSecond);
        }

        telemetry.addLine("X = full power and measure    B = stop");
        telemetry.addData("Running", running);
        telemetry.addData("Speed now", "%.0f ticks/s = %.0f RPM",
                ticksPerSecond, toRpm(ticksPerSecond));
        if (topTicksPerSecond > 0) {
            double f = 32767.0 / topTicksPerSecond;
            double p = 0.1 * f;
            double i = 0.1 * p;
            telemetry.addData("Top speed", "%.0f ticks/s = %.0f RPM",
                    topTicksPerSecond, toRpm(topTicksPerSecond));
            telemetry.addLine("Type into LauncherConfig:");
            telemetry.addData("SPEED_F", "%.2f", f);
            telemetry.addData("SPEED_P", "%.2f", p);
            telemetry.addData("SPEED_I", "%.2f", i);
            telemetry.addData("SPEED_D", "0");
        } else {
            telemetry.addData("Top speed", "not measured yet: press X");
        }
        telemetry.update();
    }

    @Override
    public void stop() {
        flywheel.setPower(0);
    }

    private double toRpm(double ticksPerSecond) {
        return ticksPerSecond * 60.0 / LauncherConfig.TICKS_PER_REV;
    }
}
