package com.halitsever.exhaustsound;

import android.content.Context;
import android.content.res.Resources;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioPlaybackConfiguration;
import android.media.AudioTrack;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.util.Log;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Plays the synthesized exhaust on the media bus. Speed comes from GPS and the accelerometer: the vehicle HAL on this
 * unit never updates the standard speed and gear properties, and the live vendor ones need a platform permission.
 */
final class ExhaustSound {
    private static final String TAG = "exhaustsound";
    private static final int RATE = 44100;
    private static final int BLOCK = 441;

    /** The content type tells this app's own player apart from other media players. Routing goes by usage only. */
    private static final AudioAttributes ATTRIBUTES = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build();

    static volatile float statusKmh;
    static volatile float statusRpm;
    static volatile int statusGear;
    static volatile boolean statusGpsFix;
    static volatile boolean statusCalibrated;
    /** The profile the player should use; a change while playing crossfades to it. */
    static volatile String profileId = Profile.RS6;
    private static final Map<String, RecordedEngine.Data> recordings = new HashMap<>();

    private final Context context;
    private final AudioManager audio;
    private final Motion motion;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final AudioFocusRequest focusRequest;
    private boolean hasFocus;
    private volatile boolean running;
    private Thread thread;

    private final AudioManager.OnAudioFocusChangeListener focusListener = new AudioManager.OnAudioFocusChangeListener() {
        @Override
        public void onAudioFocusChange(int change) {
            hasFocus = change == AudioManager.AUDIOFOCUS_GAIN;
            Log.i(TAG, "audio focus " + change);
        }
    };

    private final AudioManager.AudioPlaybackCallback playbackCallback = new AudioManager.AudioPlaybackCallback() {
        @Override
        public void onPlaybackConfigChanged(List<AudioPlaybackConfiguration> configs) {
            updateFocus(configs);
        }
    };

    ExhaustSound(Context context) {
        this.context = context.getApplicationContext();
        audio = this.context.getSystemService(AudioManager.class);
        motion = new Motion(this.context);
        focusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(ATTRIBUTES)
                .setWillPauseWhenDucked(false)
                .setOnAudioFocusChangeListener(focusListener, main)
                .build();
    }

    void start() {
        if (running) {
            return;
        }
        running = true;
        profileId = ExhaustService.profile(context);
        motion.start();
        audio.registerAudioPlaybackCallback(playbackCallback, main);
        updateFocus(audio.getActivePlaybackConfigurations());
        // A thread still fading out from the last stop picks the sound up again.
        if (thread != null && thread.isAlive()) {
            return;
        }
        thread = new Thread(new Runnable() {
            @Override
            public void run() {
                play();
            }
        }, "exhaust");
        thread.start();
    }

    void stop() {
        running = false;
        motion.stop();
        audio.unregisterAudioPlaybackCallback(playbackCallback);
        if (hasFocus) {
            audio.abandonAudioFocusRequest(focusRequest);
            hasFocus = false;
        }
    }

    /**
     * The head unit's DSP opens the media channel only for the app holding audio focus. When other media plays, the
     * channel is already open and the sound mixes in, so focus is taken only when nothing else plays, to keep music running.
     */
    private void updateFocus(List<AudioPlaybackConfiguration> configs) {
        if (!running || hasFocus) {
            return;
        }
        for (AudioPlaybackConfiguration config : configs) {
            AudioAttributes attributes = config.getAudioAttributes();
            // Android 10 has no public player state, but toString() carries it.
            boolean playing = config.toString().contains("state:started");
            if (playing && attributes.getUsage() == AudioAttributes.USAGE_MEDIA && attributes.getContentType() != AudioAttributes.CONTENT_TYPE_SONIFICATION) {
                return;
            }
        }
        hasFocus = audio.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
        Log.i(TAG, "requested audio focus, granted " + hasFocus);
    }

    private RecordedEngine create(Profile profile) throws IOException {
        RecordedEngine.Data data = recordings.get(profile.id);
        if (data == null) {
            // Looked up by name because the recordings are not in the public repo, so a build without them still compiles.
            Resources res = context.getResources();
            int audio = res.getIdentifier(profile.id + "_audio", "raw", context.getPackageName());
            int index = res.getIdentifier(profile.id + "_index", "raw", context.getPackageName());
            if (audio == 0 || index == 0) {
                throw new IOException("no recording for " + profile.id);
            }
            data = RecordedEngine.Data.read(res.openRawResource(audio), res.openRawResource(index));
            recordings.put(profile.id, data);
        }
        return new RecordedEngine(RATE, System.nanoTime(), profile, data);
    }

    private void play() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO);
        int min = AudioTrack.getMinBufferSize(RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_FLOAT);
        AudioTrack track = new AudioTrack.Builder()
                .setAudioAttributes(ATTRIBUTES)
                .setAudioFormat(new AudioFormat.Builder().setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_FLOAT).build())
                .setBufferSizeInBytes(Math.max(min, BLOCK * 4 * 4))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                .build();
        Profile profile = Profile.of(profileId);
        EngineModel engine = new EngineModel(profile.idleRpm);
        RecordedEngine synth;
        try {
            synth = create(profile);
        } catch (IOException e) {
            Log.e(TAG, "cannot read the recording", e);
            track.release();
            return;
        }
        RecordedEngine leaving = null;
        float[] buf = new float[BLOCK];
        float[] leavingBuf = new float[BLOCK];
        float dt = BLOCK / (float) RATE;
        int gear = engine.gear();
        track.play();
        try {
            while (running || !synth.isSilent()) {
                Profile next = Profile.of(profileId);
                if (!next.id.equals(synth.profile().id)) {
                    try {
                        RecordedEngine created = create(next);
                        leaving = synth;
                        leaving.setOn(false);
                        synth = created;
                        engine = new EngineModel(next.idleRpm);
                    } catch (IOException e) {
                        Log.e(TAG, "cannot read the recording", e);
                        profileId = synth.profile().id;
                    }
                }
                synth.setOn(running);
                motion.step(dt);
                engine.update(motion.speedKmh(), motion.accelKmhS(), dt);
                if (engine.gear() > gear) {
                    synth.upshift();
                }
                gear = engine.gear();
                synth.set(engine.rpm(), engine.load());
                synth.render(buf, BLOCK);
                if (leaving != null) {
                    leaving.set(engine.rpm(), engine.load());
                    leaving.render(leavingBuf, BLOCK);
                    for (int i = 0; i < BLOCK; i++) {
                        buf[i] += leavingBuf[i];
                    }
                    if (leaving.isSilent()) {
                        leaving = null;
                    }
                }
                track.write(buf, 0, BLOCK, AudioTrack.WRITE_BLOCKING);
                statusKmh = motion.speedKmh();
                statusGpsFix = motion.hasFix();
                statusCalibrated = motion.calibrated();
                statusRpm = engine.rpm();
                statusGear = engine.gear();
            }
        } finally {
            track.stop();
            track.release();
        }
    }
}
