package com.halitsever.exhaustsound;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final long STATUS_MS = 300;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private LeftBar leftBar;
    private View toggle;
    private TextView label;
    private TextView speed;
    private TextView engine;
    private View rs6;
    private View m4;

    private final Runnable refresh = new Runnable() {
        @Override
        public void run() {
            showStatus();
            handler.postDelayed(this, STATUS_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        leftBar = new LeftBar(this);
        toggle = findViewById(R.id.toggle);
        label = findViewById(R.id.label);
        speed = findViewById(R.id.speed);
        engine = findViewById(R.id.engine);
        rs6 = findViewById(R.id.profile_rs6);
        m4 = findViewById(R.id.profile_m4);
        View.OnClickListener pick = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ExhaustService.setProfile(MainActivity.this, v == m4 ? Profile.M4 : Profile.RS6);
                showToggle();
            }
        };
        rs6.setOnClickListener(pick);
        m4.setOnClickListener(pick);
        toggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ExhaustService.setOn(MainActivity.this, !ExhaustService.isOn(MainActivity.this));
                showToggle();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        LauncherBackground.apply(getWindow().getDecorView());
        leftBar.hide();
        showToggle();
        handler.post(refresh);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(refresh);
        leftBar.release();
        super.onPause();
    }

    private void showToggle() {
        boolean on = ExhaustService.isOn(this);
        label.setText(on ? R.string.on : R.string.off);
        toggle.setActivated(on);
        String profile = ExhaustService.profile(this);
        rs6.setSelected(Profile.RS6.equals(profile));
        m4.setSelected(Profile.M4.equals(profile));
    }

    private void showStatus() {
        speed.setText(getString(R.string.speed, Math.round(ExhaustSound.statusKmh)));
        if (!ExhaustService.running) {
            engine.setText(R.string.engine_off);
        } else if (!ExhaustSound.statusGpsFix) {
            engine.setText(R.string.waiting_gps);
        } else {
            String line = getString(R.string.engine, Math.round(ExhaustSound.statusRpm), ExhaustSound.statusGear);
            engine.setText(ExhaustSound.statusCalibrated ? line : getString(R.string.learning, line));
        }
    }
}
