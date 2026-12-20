package com.halitsever.exhaustsound;

import java.io.DataOutputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;

/** Renders a simulated drive to a WAV file, to hear the sound without the car. Usage: out.wav rs6|m4 audio.pcm index.txt */
public final class Preview {
    public static void main(String[] args) throws IOException {
        int rate = 44100;
        int block = 441;
        float dt = block / (float) rate;
        float seconds = 36;
        int blocks = (int) (seconds / dt);
        Profile profile = Profile.of(args[1]);
        EngineModel engine = new EngineModel(profile.idleRpm);
        RecordedEngine synth = new RecordedEngine(rate, 7, profile, RecordedEngine.Data.read(new FileInputStream(args[2]), new FileInputStream(args[3])));
        int gear = engine.gear();
        synth.setOn(true);
        short[] pcm = new short[blocks * block];
        float[] buf = new float[block];
        float sensor = 0;
        float accel = 0;
        double peak = 0;
        double sum = 0;
        double[] segment = new double[(int) seconds + 1];
        for (int b = 0; b < blocks; b++) {
            float t = b * dt;
            // The accelerometer gives the acceleration with a short filter; GPS keeps the speed honest.
            sensor = speedAt(t);
            float rawAccel = (speedAt(t + dt) - sensor) / dt;
            accel += (rawAccel - accel) * Math.min(1f, dt / 0.15f);
            engine.update(sensor < 2 ? 0 : sensor, accel, dt);
            if (engine.gear() > gear) {
                synth.upshift();
            }
            gear = engine.gear();
            synth.set(engine.rpm(), engine.load());
            synth.render(buf, block);
            for (int i = 0; i < block; i++) {
                float v = buf[i];
                peak = Math.max(peak, Math.abs(v));
                sum += v * v;
                segment[(int) t] += v * v;
                pcm[b * block + i] = (short) Math.max(-32768, Math.min(32767, Math.round(v * 32767)));
            }
            if (b % 100 == 0) {
                System.out.printf("t=%4.1fs speed=%5.1f gear=%d rpm=%5.0f load=%5.2f%n", t, sensor, engine.gear(), engine.rpm(), engine.load());
            }
        }
        System.out.printf("peak=%.3f rms=%.3f%n", peak, Math.sqrt(sum / pcm.length));
        StringBuilder line = new StringBuilder("rms per second:");
        for (double e : segment) {
            line.append(String.format(" %.2f", Math.sqrt(e / rate)));
        }
        System.out.println(line);
        write(args[0], pcm, rate);
    }

    private static float speedAt(float t) {
        if (t < 5) return 0;
        if (t < 17) return (t - 5) * 8.5f;
        if (t < 21) return 102;
        if (t < 27) return 102 - (t - 21) * 10;
        if (t < 31) return Math.max(0, 42 - (t - 27) * 10.5f);
        return 0;
    }

    private static void write(String path, short[] pcm, int rate) throws IOException {
        try (DataOutputStream out = new DataOutputStream(new FileOutputStream(path))) {
            int bytes = pcm.length * 2;
            out.writeBytes("RIFF");
            out.writeInt(Integer.reverseBytes(36 + bytes));
            out.writeBytes("WAVEfmt ");
            out.writeInt(Integer.reverseBytes(16));
            out.writeShort(Short.reverseBytes((short) 1));
            out.writeShort(Short.reverseBytes((short) 1));
            out.writeInt(Integer.reverseBytes(rate));
            out.writeInt(Integer.reverseBytes(rate * 2));
            out.writeShort(Short.reverseBytes((short) 2));
            out.writeShort(Short.reverseBytes((short) 16));
            out.writeBytes("data");
            out.writeInt(Integer.reverseBytes(bytes));
            for (short s : pcm) {
                out.writeShort(Short.reverseBytes(s));
            }
        }
    }
}
