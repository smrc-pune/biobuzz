package org.firstinspires.ftc.teamcode.biobuzz.configurations;

import com.acmerobotics.dashboard.config.Config;

/**
 * STUDENTS: you will change this file.
 *
 * AutoConfig.java  -  the Autonomous plan for the next match, and its time limits.   ROLE: config
 *
 * A ROUTINE is one plan for the 30 seconds. Its steps are in auto/routines/ (one file each).
 * BEFORE THE MATCH, ask our partner: "Can we have the side with our GARDEN?"  Yes = routine 1,
 * no = 2. (That is the audience side for RED, the opposite side for BLUE.)
 * Agree on START_DELAY_S too (to stay out of the partner's way) and set it here, or in the
 * Dashboard (http://192.168.43.1:8080/dash -> AutoConfig), in the pits.
 * AT THE FIELD, in INIT, gamepad 1 picks the alliance (D-pad left/right) and the routine
 * (D-pad up/down). THE CHOICE STAYS for the next match until somebody changes it or the app
 * restarts, so read the INIT screen every time.
 *
 * Live edits in FTC Dashboard are LOST when the app restarts; type values meant to last
 * back in here and deploy.
 */
@Config
public class AutoConfig {

    /**
     * NAMES: <wall>_START, then EVERY action in order. The name is the whole plan. Walls are
     * RED's, like every place in FieldConfig: for BLUE, AUDIENCE_WALL is the opposite wall.
     * The INIT screen ("PLACE ROBOT") says the real wall for the alliance you picked.
     * Adding one? It also needs a "case" in BioBuzzAuto.makeRoutine().
     */
    public enum Routine {
        AUDIENCE_WALL_START_LAUNCH_LOADING_ZONE_PARK,   // normal: launch 4, park
        DRIVER_WALL_START_LOADING_ZONE_PARK             // backup: no launch, only park
    }

    // ---- The plan (decided before the match) ----
    public static Routine ROUTINE = Routine.AUDIENCE_WALL_START_LAUNCH_LOADING_ZONE_PARK;
    public static double START_DELAY_S = 0;          // 0 to 10 s: wait this long after PLAY

    // ---- Time limits, shared by every routine. Out of time = "TIMEOUT" in the log, and go on. ----
    public static double DRIVE_TIMEOUT_MS = 4000;    // GO_TO_LAUNCH_SPOT
    public static double LAUNCH_TIMEOUT_MS = 6000;   // LAUNCH
    public static double PARK_TIMEOUT_MS = 4000;     // PARK

    // ---- Always PARK in time (rule 10.5, SWARM RP): whatever step is running, go to PARK at ----
    public static double PARK_BY_S = 26;             // seconds after PLAY (AUTO is 30 s)
}
