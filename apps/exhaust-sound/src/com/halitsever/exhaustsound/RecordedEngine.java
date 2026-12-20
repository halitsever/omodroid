package com.halitsever.exhaustsound;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Plays a recorded engine. Every 23 ms each voice reads a short grain from the stretch of the recording whose revs
 * match, resampled to the exact revs, and grains overlap by half under a Hann window so the joins stay smooth. The
 * full-throttle, overrun and idle parts each have a voice, mixed by load. Plain Java, so tools/Preview runs it too.
 */
final class RecordedEngine {
    private static final int HOP = 1024;
    private static final float MIN_RATE = 0.55f;
    private static final float MAX_RATE = 1.8f;
    /** How much worse than the best spot the current one may get, as a share of the revs, before the voice jumps. */
    private static final float DRIFT = 0.06f;

    /** The recording and where each of its parts sits. */
    static final class Data {
        final float[] audio;
        final int rate;
        final Table load;
        final Table overrun;
        final Table idle;

        private Data(float[] audio, int rate, Table load, Table overrun, Table idle) {
            this.audio = audio;
            this.rate = rate;
            this.load = load;
            this.overrun = overrun;
            this.idle = idle;
        }

        /** Reads 16-bit little-endian mono PCM and its index: "rate N", then "table KIND COUNT" and "POSITION RPM" rows. */
        static Data read(InputStream pcm, InputStream index) throws IOException {
            byte[] bytes = readAll(pcm);
            float[] audio = new float[bytes.length / 2];
            for (int i = 0; i < audio.length; i++) {
                audio[i] = (short) ((bytes[2 * i] & 0xff) | (bytes[2 * i + 1] << 8)) / 32768f;
            }
            List<int[]> load = new ArrayList<>();
            List<int[]> overrun = new ArrayList<>();
            List<int[]> idle = new ArrayList<>();
            List<int[]> current = null;
            int rate = 44100;
            int segment = 0;
            BufferedReader reader = new BufferedReader(new InputStreamReader(index, "UTF-8"));
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.trim().split(" ");
                if (parts[0].equals("rate")) {
                    rate = Integer.parseInt(parts[1]);
                } else if (parts[0].equals("table")) {
                    current = parts[1].equals("load") ? load : parts[1].equals("overrun") ? overrun : idle;
                    segment++;
                } else if (current != null && parts.length == 2) {
                    current.add(new int[] {Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), segment});
                }
            }
            return new Data(audio, rate, new Table(load), new Table(overrun), new Table(idle));
        }

        private static byte[] readAll(InputStream in) throws IOException {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            return out.toByteArray();
        }
    }

    /** Sample positions with the revs measured there, every 10 ms, and where each continuous stretch ends. */
    static final class Table {
        final int[] pos;
        final float[] rpm;
        final int[] end;

        Table(List<int[]> rows) {
            int n = rows.size();
            pos = new int[n];
            rpm = new float[n];
            end = new int[n];
            for (int i = 0; i < n; i++) {
                pos[i] = rows.get(i)[0];
                rpm[i] = rows.get(i)[1];
            }
            for (int i = n - 1; i >= 0; i--) {
                boolean last = i == n - 1 || rows.get(i + 1)[2] != rows.get(i)[2];
                end[i] = last ? pos[i] : end[i + 1];
            }
        }

        int indexAt(float p) {
            int lo = 0;
            int hi = pos.length - 1;
            while (lo < hi) {
                int mid = (lo + hi + 1) >>> 1;
                if (pos[mid] <= p) {
                    lo = mid;
                } else {
                    hi = mid - 1;
                }
            }
            return lo;
        }
    }

    private final class Voice {
        private final Table table;
        private final boolean[] usable;
        private final float[] ola = new float[2 * HOP];
        private int at = HOP;
        private float lastPos = -1;
        private float lastStep;

        Voice(Table table) {
            this.table = table;
            usable = new boolean[table.pos.length];
            for (int k = 0; k < usable.length; k++) {
                usable[k] = table.pos[k] + 2 * HOP * MAX_RATE * sourceStep < table.end[k];
            }
        }

        float next(float wantedRpm) {
            if (at == HOP) {
                System.arraycopy(ola, HOP, ola, 0, HOP);
                Arrays.fill(ola, HOP, 2 * HOP, 0f);
                grain(wantedRpm);
                at = 0;
            }
            return ola[at++];
        }

        private void grain(float wanted) {
            float best = Float.MAX_VALUE;
            for (int k = 0; k < usable.length; k++) {
                if (usable[k]) {
                    best = Math.min(best, Math.abs(table.rpm[k] - wanted));
                }
            }
            float p = -1;
            if (lastPos >= 0) {
                p = lastPos + HOP * lastStep;
                int k = table.indexAt(p);
                boolean nearEnd = p + 2 * HOP * MAX_RATE * sourceStep >= table.end[k];
                if (nearEnd || Math.abs(table.rpm[k] - wanted) > best + wanted * DRIFT) {
                    p = -1;
                }
            }
            if (p < 0) {
                p = jump(wanted, best);
            }
            int k = table.indexAt(p);
            float step = Math.max(MIN_RATE, Math.min(MAX_RATE, wanted / table.rpm[k])) * sourceStep;
            float[] audio = data.audio;
            for (int j = 0; j < 2 * HOP; j++) {
                float s = p + j * step;
                int i = (int) s;
                if (i + 1 >= audio.length) {
                    break;
                }
                float f = s - i;
                ola[j] += (audio[i] + (audio[i + 1] - audio[i]) * f) * window[j];
            }
            lastPos = p;
            lastStep = step;
        }

        /** Picks one of the close matches at random, so a steady speed does not loop the same few milliseconds. */
        private float jump(float wanted, float best) {
            float limit = best + wanted * 0.02f;
            int count = 0;
            int pick = 0;
            for (int k = 0; k < usable.length; k++) {
                if (usable[k] && Math.abs(table.rpm[k] - wanted) <= limit && random.nextInt(++count) == 0) {
                    pick = k;
                }
            }
            return table.pos[pick];
        }
    }

    private final Profile profile;
    private final Data data;
    private final Random random;
    private final float sourceStep;
    private final float[] window = new float[2 * HOP];
    private final Voice loadVoice;
    private final Voice overrunVoice;
    private final Voice idleVoice;
    /** Below this, coasting plays the idle part pitched up, since the overrun part cannot be pitched that far down. */
    private final float overrunFloor;

    private float targetRpm;
    private float targetLoad = 0.1f;
    private float targetGain;
    private float rpm;
    private float load = 0.1f;
    private float gain;
    private float wIdle = 1;
    private float wLoad;
    private float wOverrun;
    private int cutLeft;
    private float cut = 1;

    private final float rpmSmooth;
    private final float loadSmooth;
    private final float gainSmooth;
    private final float mixSmooth;
    private final int cutSamples;

    RecordedEngine(float sampleRate, long seed, Profile profile, Data data) {
        this.profile = profile;
        this.data = data;
        this.random = new Random(seed);
        this.sourceStep = data.rate / sampleRate;
        for (int j = 0; j < window.length; j++) {
            window[j] = (float) (0.5 - 0.5 * Math.cos(2 * Math.PI * j / window.length));
        }
        loadVoice = new Voice(data.load);
        overrunVoice = new Voice(data.overrun);
        idleVoice = new Voice(data.idle);
        float lowest = Float.MAX_VALUE;
        for (float r : data.overrun.rpm) {
            lowest = Math.min(lowest, r);
        }
        overrunFloor = lowest * MIN_RATE * 1.05f;
        targetRpm = rpm = profile.idleRpm;
        rpmSmooth = 1 - decay(sampleRate, 0.12f);
        loadSmooth = 1 - decay(sampleRate, 0.15f);
        gainSmooth = 1 - decay(sampleRate, 0.6f);
        mixSmooth = 1 - decay(sampleRate, 0.08f);
        cutSamples = (int) (0.06f * sampleRate);
    }

    Profile profile() {
        return profile;
    }

    void set(float rpm, float load) {
        targetRpm = rpm;
        targetLoad = load;
    }

    void setOn(boolean on) {
        targetGain = on ? 1 : 0;
    }

    boolean isSilent() {
        return targetGain == 0 && gain < 1e-4f;
    }

    void upshift() {
        if (load > 0.35f) {
            cutLeft = cutSamples;
        }
    }

    void render(float[] out, int frames) {
        for (int i = 0; i < frames; i++) {
            rpm += (targetRpm - rpm) * rpmSmooth;
            load += (targetLoad - load) * loadSmooth;
            gain += (targetGain - gain) * gainSmooth;
            float throttle = Math.max(load, 0);

            float idle = clamp((1300 - rpm) / 300f, 0, 1);
            float onLoad = clamp((load + 0.1f) / 0.2f, 0, 1);
            float highOverrun = clamp((rpm - overrunFloor) / 400f, 0, 1);
            float coasting = (1 - idle) * (1 - onLoad);
            wIdle += (idle + coasting * (1 - highOverrun) - wIdle) * mixSmooth;
            wLoad += ((1 - idle) * onLoad - wLoad) * mixSmooth;
            wOverrun += (coasting * highOverrun - wOverrun) * mixSmooth;
            // A dual-clutch box cuts the ignition for a moment on a hard upshift.
            cut += ((cutLeft > 0 ? 0.15f : 1f) - cut) * mixSmooth * 4;
            if (cutLeft > 0) {
                cutLeft--;
            }

            float s = 0;
            if (wIdle > 0.001f) {
                s += wIdle * idleVoice.next(rpm);
            }
            if (wLoad > 0.001f) {
                s += wLoad * (0.45f + 0.55f * throttle) * cut * loadVoice.next(rpm);
            }
            if (wOverrun > 0.001f) {
                s += wOverrun * overrunVoice.next(rpm);
            }
            out[i] = s * gain * profile.level;
        }
    }

    private static float decay(float sampleRate, float seconds) {
        return (float) Math.exp(-1 / (seconds * sampleRate));
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
