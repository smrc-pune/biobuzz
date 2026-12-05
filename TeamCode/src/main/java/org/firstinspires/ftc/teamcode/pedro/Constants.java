package org.firstinspires.ftc.teamcode.pedro;

import com.pedropathing.algorithm.ForesightConfig;
import com.pedropathing.controllers.Controller;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Matrix;
import com.pedropathing.math.Vector2D;
import com.pedropathing.revhub.drivetrains.MecanumConfig;
import com.pedropathing.revhub.localizers.PinpointConfig;
import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;

public class Constants {
    public static MecanumConfig drivetrainConfig;

    public class Constants {
        public static Follower create(HardwareMap h) {
            // return new Follower(Drivetrain, Localizer, Foresight);
            return null;
        }
        public static MecanumConfig drivetrainConfig = new MecanumConfig(c -> {
            c.frontLeftName.set("leftfront");
            c.frontRightName.set("rightfront");
            c.backLeftName.set("leftback");
            c.backRightName.set("rightback");
            c.frontLeftDirection.set(DcMotorSimple.Direction.REVERSE);
            c.frontRightDirection.set(DcMotorSimple.Direction.FORWARD);
            c.backLeftDirection.set(DcMotorSimple.Direction.REVERSE);
            c.backRightDirection.set(DcMotorSimple.Direction.FORWARD);
        });
        public static PinpointConfig localizerConfig = new PinpointConfig(c -> {
            c.name.set("pinpoint");
            c.podType.set(GoBildaPinpointDriver.GoBildaOdometryPods.goBILDA_4_BAR_POD);
            c.xPodOffset.set(-8.5);
            c.yPodOffset.set(-3.0);
            //c.xPodOffset.set(8.879104373961923);
            //c.yPodOffset.set(-3.198916818213275);
            c.xPodDirection.set(GoBildaPinpointDriver.EncoderDirection.FORWARD);
            c.yPodDirection.set(GoBildaPinpointDriver.EncoderDirection.FORWARD);
            c.globalDistanceUnit.set(DistanceUnit.INCH);
            c.offsetUnits.set(DistanceUnit.INCH);
        });

        public static ForesightConfig foresightConfig = new ForesightConfig(
                c -> {
                    Controller primaryTranslationalForward = Controller.proportional(0.2353984206408576);
                    Controller secondaryTranslationalForward = Controller.proportional(0.08697342646515346);
                    Controller primaryTranslationalLateral = Controller.proportional(0.36731370009877257);
                    Controller secondaryTranslationalLateral = Controller.proportional(0.135712597383668);

                    c.forwardTranslational.set(Controller.piecewise(secondaryTranslationalForward).put(2.5, primaryTranslationalForward));
                    c.strafeTranslational.set(Controller.piecewise(secondaryTranslationalLateral).put(2.5, primaryTranslationalLateral));

                    c.coast.set(Controller.proportionalFeedforward(0.01872276360791173));
                    c.brake.set(Controller.proportionalFeedforward(0.01591434906672497));

                    c.headingFeedback.set(Controller.proportional(4.214396629741766));
                    c.headingBrakeCoefficients.set(Vector2D.cartesian(0.0452541912051239, 0.009648043197641844));

                    c.linearBrakeCoefficients.set(Matrix.diag(0.052726485483926916, 0.042679117918409955));
                    c.quadraticBrakeCoefficients.set(Matrix.diag(0.002400076081488018, 0.0028882486248655932));

                    c.maxAchievableForwardVelocity.set(54.734983550144726);
                    c.maxAchievableStrafeVelocity.set(42.66606012377828);
                    c.naturalForwardDeceleration.set(46.910527068363095);
                    c.naturalStrafeDeceleration.set(57.71865732847594);
                }
        );
    }


}
}