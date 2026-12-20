package com.halitsever.exhaustsound;

/** Turns road speed into engine speed and load through a virtual seven-speed gearbox, since apps cannot read the real rpm or gear. */
final class EngineModel {
    /** The car's own engine rarely goes past 4,500 to 5,000 rpm on the road, so the sound stays in that range. */
    private static final float MAX_RPM = 4800;
    /** Engine rpm per km/h in each virtual gear. */
    private static final float[] RPM_PER_KMH = {0, 125, 75, 52, 40, 32, 26, 22};
    private static final float MIN_SHIFT_GAP_S = 0.8f;

    private int gear = 1;
    private float sinceShift = MIN_SHIFT_GAP_S;
    private final float idleRpm;
    private float rpm;
    private float load;

    EngineModel(float idleRpm) {
        this.idleRpm = idleRpm;
        rpm = idleRpm;
    }

    /** @param kmh road speed, @param accel forward acceleration in km/h per second, @param dt seconds since the last call */
    void update(float kmh, float accel, float dt) {
        sinceShift += dt;
        float target;
        if (kmh < 0.5f && accel < 0.5f) {
            gear = 1;
            target = idleRpm;
            load = 0.1f;
        } else {
            load = accel < -1.5f ? clamp(accel / 6f, -1f, 0f) : clamp(0.15f + accel / 12f, 0f, 1f);
            float upshift = 1800 + 2600 * Math.max(load, 0);
            float geared = kmh * RPM_PER_KMH[gear];
            if (sinceShift >= MIN_SHIFT_GAP_S) {
                if (geared > upshift && accel > -0.3f && gear < RPM_PER_KMH.length - 1) {
                    gear++;
                    sinceShift = 0;
                } else if (gear > 1 && kmh * RPM_PER_KMH[gear - 1] < upshift * 0.75f && geared < 1200) {
                    gear--;
                    sinceShift = 0;
                }
                geared = kmh * RPM_PER_KMH[gear];
            }
            // The clutch slips in first gear, so pulling away revs above road speed.
            float launch = gear == 1 ? idleRpm + 1200 * Math.max(load, 0) : 0;
            target = clamp(Math.max(geared, launch), idleRpm, MAX_RPM);
        }
        // A real engine takes a moment to drop or pick up revs across a shift.
        rpm += (target - rpm) * Math.min(1f, dt / 0.12f);
    }

    float rpm() {
        return rpm;
    }

    /** -1 is a closed throttle at speed, 0 coasting, 1 full throttle. */
    float load() {
        return load;
    }

    int gear() {
        return gear;
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
