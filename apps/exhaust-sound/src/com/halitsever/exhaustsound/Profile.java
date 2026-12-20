package com.halitsever.exhaustsound;

/** One recorded engine the app can play. */
final class Profile {
    static final String RS6 = "rs6";
    static final String M4 = "m4";

    final String id;
    /** Revs of the recording's idle, so the virtual engine idles where the recording does. */
    final float idleRpm;
    final float level;

    private Profile(String id, float idleRpm, float level) {
        this.id = id;
        this.idleRpm = idleRpm;
        this.level = level;
    }

    /** Anything else, such as a profile from an older version, plays the RS6. */
    static Profile of(String id) {
        return M4.equals(id) ? new Profile(M4, 840, 1.0f) : new Profile(RS6, 850, 1.0f);
    }
}
