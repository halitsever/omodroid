package com.halitsever.exhaustsound;

import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import android.util.Log;

/**
 * Road speed and forward acceleration. GPS alone arrives once a second and lags the pedal, so once the accelerometer
 * has learned which way the car faces, its readings carry the speed between fixes and each fix corrects it.
 */
final class Motion implements SensorEventListener, LocationListener {
    private static final String TAG = "exhaustsound";
    private static final long GPS_INTERVAL_MS = 500;
    /** GPS speed wanders by about 2 km/h at a standstill. */
    private static final float STANDSTILL_MS = 0.55f;
    /** Rides out a short tunnel at the last speed, but falls back to idle when the car is parked out of the sky's view. */
    private static final long FIX_TIMEOUT_NS = 10_000_000_000L;
    private static final long IMU_TIMEOUT_NS = 500_000_000L;
    /** Sum of squared GPS accelerations, in (m/s²)², before the learned direction is trusted: a few firm starts or stops. */
    private static final float CALIBRATED_WEIGHT = 8f;
    private static final float MIN_ALIGNMENT = 0.6f;
    private static final float MAX_WEIGHT = 400f;
    /** Filters out engine and road vibration but keeps the response under a fifth of a second. */
    private static final float ACCEL_TAU_S = 0.15f;
    private static final float GPS_GAIN = 0.5f;
    private static final float BIAS_GAIN = 0.05f;
    private static final float MAX_BIAS = 0.5f;
    private static final float GPS_SPEED_TAU_S = 0.9f;
    private static final float GPS_ACCEL_TAU_S = 0.8f;
    private static final int RING = 256;

    private final SensorManager sensors;
    private final LocationManager location;
    private final SharedPreferences prefs;
    private HandlerThread thread;
    private Handler handler;

    // Owned by the motion thread.
    private final float[] gravity = new float[3];
    private boolean gravitySensor;
    private boolean gravityReady;
    private long gravitySince;
    private final long[] ringTime = new long[RING];
    private final float[] ringX = new float[RING];
    private final float[] ringY = new float[RING];
    private final float[] ringZ = new float[RING];
    private final float[] ringSpeed = new float[RING];
    private int ringNext;
    private float sumX, sumY, sumZ, weight, sumH2;
    private float forwardX, forwardY, forwardZ;
    private float alignment;
    private boolean calibrated;
    private float fusedSpeed;
    private float filteredAccel;
    private float bias;
    private long lastSampleNs;
    private long lastFixNs;
    private float lastFixSpeed = -1;
    private int fixes;
    private float fitXX, fitXY, fitYY;

    // Read by the audio thread.
    private volatile float gpsKmh;
    private volatile long fixReceivedNs;
    private volatile long sampleReceivedNs;
    private volatile boolean calibratedOut;
    private volatile float fusedKmh;
    private volatile float fusedAccelKmhS;

    // Owned by the audio thread.
    private float smoothKmh;
    private float accelKmhS;
    private boolean fix;

    Motion(Context context) {
        sensors = context.getSystemService(SensorManager.class);
        location = context.getSystemService(LocationManager.class);
        prefs = context.getSharedPreferences("motion", Context.MODE_PRIVATE);
        sumX = prefs.getFloat("sum_x", 0);
        sumY = prefs.getFloat("sum_y", 0);
        sumZ = prefs.getFloat("sum_z", 0);
        weight = prefs.getFloat("weight", 0);
        sumH2 = prefs.getFloat("sum_h2", 0);
        updateDirection();
    }

    void start() {
        lastFixSpeed = -1;
        lastSampleNs = 0;
        fusedSpeed = 0;
        filteredAccel = 0;
        thread = new HandlerThread("motion");
        thread.start();
        handler = new Handler(thread.getLooper());
        Sensor accel = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        Sensor grav = sensors.getDefaultSensor(Sensor.TYPE_GRAVITY);
        gravitySensor = grav != null;
        if (grav != null) {
            sensors.registerListener(this, grav, SensorManager.SENSOR_DELAY_GAME, handler);
        }
        if (accel != null) {
            sensors.registerListener(this, accel, SensorManager.SENSOR_DELAY_GAME, handler);
        }
        try {
            location.requestLocationUpdates(LocationManager.GPS_PROVIDER, GPS_INTERVAL_MS, 0f, this, thread.getLooper());
        } catch (SecurityException | IllegalArgumentException e) {
            Log.w(TAG, "no GPS speed, the sound stays at idle", e);
        }
        Log.i(TAG, "motion started, calibrated " + calibrated + ", weight " + weight);
    }

    void stop() {
        sensors.unregisterListener(this);
        location.removeUpdates(this);
        if (thread != null) {
            handler.post(new Runnable() {
                @Override
                public void run() {
                    save();
                }
            });
            thread.quitSafely();
        }
        fixReceivedNs = 0;
    }

    /** Called by the audio thread once a block. */
    void step(float dt) {
        long now = SystemClock.elapsedRealtimeNanos();
        fix = fixReceivedNs != 0 && now - fixReceivedNs < FIX_TIMEOUT_NS;
        boolean imu = calibratedOut && now - sampleReceivedNs < IMU_TIMEOUT_NS;
        if (fix && imu) {
            smoothKmh = fusedKmh;
            accelKmhS = fusedAccelKmhS;
            return;
        }
        float target = fix ? gpsKmh : 0;
        float previous = smoothKmh;
        smoothKmh += (target - smoothKmh) * Math.min(1f, dt / GPS_SPEED_TAU_S);
        float raw = dt > 0 ? (smoothKmh - previous) / dt : 0;
        accelKmhS += (raw - accelKmhS) * Math.min(1f, dt / GPS_ACCEL_TAU_S);
    }

    float speedKmh() {
        return smoothKmh;
    }

    /** Forward acceleration in km/h per second. */
    float accelKmhS() {
        return accelKmhS;
    }

    boolean hasFix() {
        return fix;
    }

    boolean calibrated() {
        return calibratedOut;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        long now = SystemClock.elapsedRealtimeNanos();
        long t = Math.abs(event.timestamp - now) < 1_000_000_000L ? event.timestamp : now;
        float[] v = event.values;
        if (event.sensor.getType() == Sensor.TYPE_GRAVITY) {
            gravity[0] = v[0];
            gravity[1] = v[1];
            gravity[2] = v[2];
            gravityReady = true;
            return;
        }
        float dt = lastSampleNs == 0 ? 0 : Math.min(0.1f, (t - lastSampleNs) / 1e9f);
        lastSampleNs = t;
        if (!gravitySensor) {
            if (gravitySince == 0) {
                gravitySince = t;
            }
            float k = dt / (2f + dt);
            for (int i = 0; i < 3; i++) {
                gravity[i] += (v[i] - gravity[i]) * (gravitySince == t ? 1f : k);
            }
            gravityReady = t - gravitySince > 1_000_000_000L;
        }
        float norm = (float) Math.sqrt(gravity[0] * gravity[0] + gravity[1] * gravity[1] + gravity[2] * gravity[2]);
        if (!gravityReady || norm < 5f) {
            return;
        }
        float ux = gravity[0] / norm, uy = gravity[1] / norm, uz = gravity[2] / norm;
        float lx = v[0] - gravity[0], ly = v[1] - gravity[1], lz = v[2] - gravity[2];
        float up = lx * ux + ly * uy + lz * uz;
        float hx = lx - up * ux, hy = ly - up * uy, hz = lz - up * uz;

        if (calibrated) {
            float forward = hx * forwardX + hy * forwardY + hz * forwardZ - bias;
            filteredAccel += (forward - filteredAccel) * Math.min(1f, dt / ACCEL_TAU_S);
            fusedSpeed = Math.max(0, fusedSpeed + filteredAccel * dt);
            if (lastFixSpeed >= 0 && lastFixSpeed < STANDSTILL_MS && Math.abs(filteredAccel) < 0.4f) {
                fusedSpeed = 0;
            }
            fusedKmh = fusedSpeed < STANDSTILL_MS ? 0 : fusedSpeed * 3.6f;
            fusedAccelKmhS = filteredAccel * 3.6f;
        }
        int i = ringNext;
        ringTime[i] = t;
        ringX[i] = hx;
        ringY[i] = hy;
        ringZ[i] = hz;
        ringSpeed[i] = fusedSpeed;
        ringNext = (i + 1) % RING;
        sampleReceivedNs = now;
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    @Override
    public void onLocationChanged(Location fixLocation) {
        if (!fixLocation.hasSpeed()) {
            return;
        }
        long now = SystemClock.elapsedRealtimeNanos();
        long t = fixLocation.getElapsedRealtimeNanos();
        if (t <= 0 || Math.abs(now - t) > 3_000_000_000L) {
            t = now;
        }
        float speed = fixLocation.getSpeed();
        if (lastFixSpeed >= 0) {
            float interval = (t - lastFixNs) / 1e9f;
            if (interval > 0.5f && interval < 2.5f) {
                learn((speed - lastFixSpeed) / interval, lastFixNs, t);
            }
        }
        if (calibrated) {
            float error = speed - speedAt(t);
            fusedSpeed = Math.max(0, fusedSpeed + GPS_GAIN * error);
            float interval = Math.max(0.5f, (t - lastFixNs) / 1e9f);
            bias = Math.max(-MAX_BIAS, Math.min(MAX_BIAS, bias - BIAS_GAIN * error / interval));
        } else {
            fusedSpeed = speed;
        }
        lastFixNs = t;
        lastFixSpeed = speed;
        gpsKmh = speed < STANDSTILL_MS ? 0 : speed * 3.6f;
        fixReceivedNs = now;
        if (++fixes % 60 == 0) {
            save();
            float slope = fitXX > 0 ? fitXY / fitXX : 0;
            float r = fitXX > 0 && fitYY > 0 ? fitXY / (float) Math.sqrt(fitXX * fitYY) : 0;
            Log.i(TAG, "motion: calibrated " + calibrated + ", weight " + weight + ", alignment " + alignment + ", accel vs gps slope " + slope + ", r " + r + ", bias " + bias);
        }
    }

    /** Lines the car's forward axis up with the accelerations GPS saw. Sideways forces in bends average out. */
    private void learn(float gpsAccel, long from, long to) {
        float mx = 0, my = 0, mz = 0;
        int n = 0;
        for (int i = 0; i < RING; i++) {
            if (ringTime[i] > from && ringTime[i] <= to) {
                mx += ringX[i];
                my += ringY[i];
                mz += ringZ[i];
                n++;
            }
        }
        if (n < 10) {
            return;
        }
        mx /= n;
        my /= n;
        mz /= n;
        if (calibrated) {
            float x = mx * forwardX + my * forwardY + mz * forwardZ;
            fitXX += x * x;
            fitXY += x * gpsAccel;
            fitYY += gpsAccel * gpsAccel;
        }
        if (Math.abs(gpsAccel) < 0.3f) {
            return;
        }
        sumX += gpsAccel * mx;
        sumY += gpsAccel * my;
        sumZ += gpsAccel * mz;
        weight += gpsAccel * gpsAccel;
        sumH2 += mx * mx + my * my + mz * mz;
        if (weight > MAX_WEIGHT) {
            sumX /= 2;
            sumY /= 2;
            sumZ /= 2;
            weight /= 2;
            sumH2 /= 2;
        }
        boolean was = calibrated;
        updateDirection();
        if (calibrated && !was) {
            Log.i(TAG, "motion: learned the forward axis after weight " + weight);
            save();
        }
    }

    private void updateDirection() {
        float length = (float) Math.sqrt(sumX * sumX + sumY * sumY + sumZ * sumZ);
        alignment = weight > 0 && sumH2 > 0 ? length / (float) Math.sqrt(weight * sumH2) : 0;
        calibrated = weight >= CALIBRATED_WEIGHT && alignment >= MIN_ALIGNMENT;
        if (length > 0) {
            forwardX = sumX / length;
            forwardY = sumY / length;
            forwardZ = sumZ / length;
        }
        calibratedOut = calibrated;
    }

    private float speedAt(long t) {
        long best = Long.MAX_VALUE;
        float speed = fusedSpeed;
        for (int i = 0; i < RING; i++) {
            long d = Math.abs(ringTime[i] - t);
            if (ringTime[i] != 0 && d < best) {
                best = d;
                speed = ringSpeed[i];
            }
        }
        return speed;
    }

    private void save() {
        prefs.edit().putFloat("sum_x", sumX).putFloat("sum_y", sumY).putFloat("sum_z", sumZ).putFloat("weight", weight).putFloat("sum_h2", sumH2).apply();
    }

    @Override
    public void onStatusChanged(String provider, int status, Bundle extras) {
    }

    @Override
    public void onProviderEnabled(String provider) {
    }

    @Override
    public void onProviderDisabled(String provider) {
        fixReceivedNs = 0;
    }
}
