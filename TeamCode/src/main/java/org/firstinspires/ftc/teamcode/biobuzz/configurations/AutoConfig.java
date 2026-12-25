package org.firstinspires.ftc.teamcode.biobuzz.configurations;

import com.acmerobotics.dashboard.config.Config;

/**
 * STUDENTS: you will change this file.
 *
 * AutoConfig.java  -  the Autonomous plan for the next match, and its time limits.   ROLE: config
 *
 * A ROUTINE is one plan for the 30 seconds. Its steps are in auto/routines/ (one file each).
 * BEFORE THE MATCH, ask our partner: "Can we have the side with our GARDEN?"  Yes = routine 1,
 * no = 2 (or 5, once it is measured).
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
     * NAMES: <wall>_START, then EVERY action in order. The name is the whole plan.
     * THE WALLS are named from OUR side, so the names are true for RED and BLUE:
     *   NEAR_WALL      the wall our GARDEN runs along   RED: audience side    BLUE: opposite the audience
     *   FAR_WALL       the wall across from it          RED: opposite the audience    BLUE: audience side
     *   ALLIANCE_WALL  the wall our drivers stand behind
     * The INIT screen ("PLACE ROBOT") says which real wall that is for the alliance you picked.
     * LOCKED = the picker skips it until its places are measured (FieldConfig ..._MEASURED).
     * Adding one? It also needs a "case" in BioBuzzAuto.makeRoutine().
     */
    public enum Routine {
        NEAR_WALL_START_LAUNCH_LOADING_ZONE_PARK,       // 1 normal: launch 4, park
        ALLIANCE_WALL_START_LOADING_ZONE_PARK,          // 2 backup: no launch, only park
        NEAR_WALL_START_LAUNCH_NEAR_WALL_GARDEN_COLLECT_LAUNCH_LOADING_ZONE_PARK,       // 3 LOCKED: GARDEN along the near wall
        NEAR_WALL_START_LAUNCH_ALLIANCE_WALL_GARDEN_COLLECT_LAUNCH_LOADING_ZONE_PARK,   // 4 LOCKED: GARDEN down the alliance wall
        FAR_WALL_START_WAIT_HIVE_TIP_LAUNCH_LOADING_ZONE_PARK                           // 5 LOCKED: after our partner's TIP
    }

    // ---- The plan (decided before the match) ----
    public static Routine ROUTINE = Routine.NEAR_WALL_START_LAUNCH_LOADING_ZONE_PARK;
    public static double START_DELAY_S = 0;          // 0 to 10 s: wait this long after PLAY
    public static double HIVE_TIP_WAIT_S = 12;       // routine 5 only: launch this long after PLAY (partner's time + 3)

    // Routines 3 and 4, after the camera saw a TIP: launch the GARDEN POLLEN at the other CELL from
    // our park place. false = keep them for TeleOp. OFF until the shot is tested by hand
    // (docs/AUTO_GUIDE.md, "Launching from the park place").
    public static boolean LAUNCH_FROM_PARK_AFTER_TIP = false;

    // ---- Time limits, shared by every routine. Out of time = "TIMEOUT" in the log, and go on. ----
    public static double DRIVE_TIMEOUT_MS = 4000;    // GO_TO_LAUNCH_SPOT, GO_TO_GARDEN, BACK_TO_LAUNCH_SPOT, GO_TO_PARK_SPOT, AIM...
    public static double LAUNCH_TIMEOUT_MS = 6000;   // LAUNCH, LAUNCH_AGAIN, LAUNCH_FROM_PARK
    public static double COLLECT_TIMEOUT_MS = 4000;  // COLLECT
    public static double HIVE_CHECK_MS = 2000;       // CHECK_HIVE_TIP: let the HIVE settle this long, then look
    public static double PARK_TIMEOUT_MS = 4000;     // PARK

    // ---- Always PARK in time (rule 10.5, SWARM RP): whatever step is running, go to PARK at ----
    public static double PARK_BY_S = 26;             // seconds after PLAY (AUTO is 30 s)
}
