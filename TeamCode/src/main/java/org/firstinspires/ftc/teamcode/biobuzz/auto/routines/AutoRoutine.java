package org.firstinspires.ftc.teamcode.biobuzz.auto.routines;

import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.teamcode.biobuzz.Robot;
import org.firstinspires.ftc.teamcode.biobuzz.drive.FieldPaths;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.FieldDrawing;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.MatchLogger;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.StateLog;
import org.firstinspires.ftc.teamcode.biobuzz.helpers.StateTimer;

/**
 * MENTORS: you do not need to change this file.
 *
 * AutoRoutine.java  -  what every Autonomous routine has in common.          ROLE: base class
 * PATTERN: Template Method, the same idea as StateMachine: your routine "extends AutoRoutine"
 * and fills in the methods under "FILL THESE IN" with @Override.
 *
 * WHO DOES WHAT:
 *   auto/BioBuzzAuto (the OpMode)   waits START_DELAY_S, runs ONE routine, then ALWAYS parks
 *   a routine                       everything between the delay and the park: its own steps
 * So a routine can not forget to park: when it calls finish(...), or at AutoConfig.PARK_BY_S,
 * the OpMode takes over and drives the routine's parkPath().
 *
 * TO MAKE A ROUTINE: copy TemplateRoutine.java (docs/AUTO_GUIDE.md, "Adding a routine").
 */
public class AutoRoutine {

    protected final Robot robot;
    private final StateLog log = new StateLog("Auto");
    private final StateTimer stepTimer = new StateTimer();
    private boolean stepStarted = false;     // false until a step's first loop has run
    private boolean finished = false;
    private String finishReason = "";
    private String pathWarnings = "";        // INIT: paths that leave our side or hit the HIVE
    private String pathNotes = "";           // INIT: drives that need no path (already there)

    public AutoRoutine(Robot robot) {
        this.robot = robot;
    }

    // ==================== FILL THESE IN: your routine overrides them with @Override ====================

    /** false = its places in FieldConfig are not measured yet: the picker skips this routine. */
    public boolean isMeasured() {
        return true;
    }

    /** INIT screen: where to put the robot. Return nearWallText(isRed), farWallText(isRed) or allianceWallText(). */
    public String getPlaceText(boolean isRed) {
        return "";
    }

    /** INIT screen: what it does, for example "launch 4 > park". */
    public String getPlanText() {
        return "";
    }

    /** Where the robot starts (a place from FieldPaths). */
    public Pose startPose(boolean isRed) {
        return FieldPaths.nearWallStart(isRed);
    }

    /** Where this routine parks. */
    public Pose parkPlace(boolean isRed) {
        return FieldPaths.loadingPark(isRed);
    }

    /** The path from the end of the routine to its parkPlace(). The OpMode drives it. */
    public Path parkPath(Pose from, boolean isRed) {
        return FieldPaths.curveToLoadingZone(from, isRed);
    }

    /** INIT: call checkDriveTo(...) or checkPath(...) for every path of this routine, PARK too. */
    protected void checkMyPaths(boolean isRed) {
        // empty here: your routine fills it in with @Override
    }

    /** One small step. The OpMode calls it once per loop until finish(...) has been called. */
    public void update() {
        finish("no steps");
    }

    /** The step that is running now, for telemetry and the match log. */
    public String getStepName() {
        return "";
    }

    // ==================== FOR YOUR ROUTINE TO USE ====================

    // The walls are named from OUR side, so a name is true for RED and BLUE. BLUE is RED turned
    // half a turn, so the drive team also needs to read which real wall that is.

    /** NEAR WALL: the wall our GARDEN runs along. */
    protected final String nearWallText(boolean isRed) {
        if (isRed) {
            return "back on the NEAR WALL = AUDIENCE side";
        }
        return "back on the NEAR WALL = OPPOSITE the audience";
    }

    /** FAR WALL: the wall across from the near wall. */
    protected final String farWallText(boolean isRed) {
        if (isRed) {
            return "back on the FAR WALL = OPPOSITE the audience";
        }
        return "back on the FAR WALL = AUDIENCE side";
    }

    /** ALLIANCE WALL: the wall our drivers stand behind. */
    protected final String allianceWallText() {
        return "back on the ALLIANCE WALL = where our DRIVERS stand";
    }

    /** true only on the first loop of a step. Ask ONCE, at the top of update(). */
    protected final boolean isFirstLoop() {
        boolean isFirst = !stepStarted;
        stepStarted = true;
        return isFirst;
    }

    /** Your goToStep(...) calls this: it logs the change and starts the step's timer again. */
    protected final void stepChanged(Object from, Object to, String reason) {
        log.record(from, to, reason);
        stepStarted = false;
        stepTimer.reset();
    }

    protected final double secondsInStep() {
        return stepTimer.seconds();
    }

    protected final boolean isTimedOut(double timeoutMs) {
        return stepTimer.isTimeUp(timeoutMs);
    }

    /** A drive step ran out of time: stop where we are and write it down. Then go to the next step. */
    protected final void stopDriveOnTimeout() {
        robot.drive.holdHere();
        MatchLogger.event("TIMEOUT", getStepName());
    }

    /** A launch ran out of time: stop launching and write it down. Then go to the next step. */
    protected final void stopLaunchOnTimeout() {
        robot.shooter.cancelLaunch();
        MatchLogger.event("TIMEOUT", getStepName());
    }

    /** The routine is done: the OpMode parks now. */
    protected final void finish(String reason) {
        finished = true;
        finishReason = reason;
    }

    /** INIT: check a drive.driveTo(...). Already there = no path, only a note on the screen. */
    protected final void checkDriveTo(String name, Pose from, Pose to, boolean isRed) {
        if (FieldPaths.isAlreadyAt(from, to)) {
            pathNotes += name + ": already there, only turns. ";
        } else {
            checkPath(name, FieldPaths.lineTo(from, to), isRed);
        }
    }

    /** INIT: draw a path and check it (rules G402, G409, G417). */
    protected final void checkPath(String name, Path path, boolean isRed) {
        FieldDrawing.drawPath(path);
        if (!FieldPaths.isOnOwnSide(path, isRed)) {
            pathWarnings += name + " leaves our side. ";
        }
        if (!FieldPaths.avoidsHive(path)) {
            pathWarnings += name + " hits the HIVE. ";
        }
    }

    // ==================== FIXED: the OpMode calls these ====================

    /** INIT: check and draw every path from the planned places, and the robot at its start. */
    public final void checkPaths(boolean isRed) {
        pathWarnings = "";
        pathNotes = "";
        checkMyPaths(isRed);
        Pose start = startPose(isRed);
        FieldDrawing.drawRobot(start.x(), start.y(), Math.toDegrees(start.heading()));
    }

    /** The delay is over: the first step starts now. */
    public final void begin() {
        stepStarted = false;
        stepTimer.reset();
    }

    public final boolean isFinished() {
        return finished;
    }

    public final String getFinishReason() {
        return finishReason;
    }

    public final String getPathWarnings() {
        return pathWarnings;
    }

    public final String getPathNotes() {
        return pathNotes;
    }

    public final void addTelemetry(Telemetry t) {
        t.addData("Routine step", getStepName() + String.format("  (%.1f s)", stepTimer.seconds()));
        if (!log.getLastChange().isEmpty()) {
            t.addData("Routine last change", log.getLastChange());
        }
    }
}
