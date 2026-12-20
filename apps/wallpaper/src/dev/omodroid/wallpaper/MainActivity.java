package dev.omodroid.wallpaper;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.GeneralSecurityException;

public class MainActivity extends Activity implements OverlayInstaller.Listener {
    private static final int PICK = 1;
    private static final int WIDTH = 1920;
    private static final int HEIGHT = 720;
    private static final String LAUNCHER = "com.chery.launcher";
    private static final String LAUNCHER_SETTING = "com.chery.launcher.wallpaper";
    /** Dimming keeps the launcher's white labels readable on a bright photo. */
    private static final int[] DIMS = {0, 0x40, 0x73};
    private static final long HOME_DELAY_MS = 600;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private LeftBar leftBar;
    private OverlayInstaller installer;
    private CropView crop;
    private View panel;
    private TextView hint;
    private View busy;
    private TextView busyText;
    private Button apply;
    private Button[] dims;
    private int doneText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        leftBar = new LeftBar(this);
        installer = new OverlayInstaller(this, this);
        crop = findViewById(R.id.crop);
        panel = findViewById(R.id.panel);
        hint = findViewById(R.id.hint);
        busy = findViewById(R.id.busy);
        busyText = findViewById(R.id.busy_text);
        apply = findViewById(R.id.apply);
        dims = new Button[] {findViewById(R.id.dim_none), findViewById(R.id.dim_low), findViewById(R.id.dim_high)};

        crop.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                panel.setVisibility(panel.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
            }
        });
        for (int i = 0; i < dims.length; i++) {
            final int level = i;
            dims[i].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    setDim(level);
                }
            });
        }
        findViewById(R.id.pick).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pick();
            }
        });
        findViewById(R.id.reset).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                reset();
            }
        });
        apply.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                applyPicture();
            }
        });

        setDim(0);
        showCurrent();
        if (savedInstanceState == null) {
            pick();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        leftBar.hide();
    }

    @Override
    protected void onPause() {
        leftBar.release();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        installer.release();
        super.onDestroy();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK && resultCode == RESULT_OK && data != null && data.getData() != null) {
            load(data.getData());
        }
    }

    private void pick() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
        try {
            startActivityForResult(intent, PICK);
        } catch (ActivityNotFoundException e) {
            hint.setText(R.string.no_picker);
        }
    }

    private void setDim(int level) {
        for (int i = 0; i < dims.length; i++) {
            dims[i].setSelected(i == level);
        }
        crop.setDim(DIMS[level]);
    }

    /** Reads the launcher's picture through its resources, so a wallpaper set earlier by this app shows too. */
    private void showCurrent() {
        hint.setText(R.string.hint_current);
        int choice = Settings.System.getInt(getContentResolver(), LAUNCHER_SETTING, 1);
        try {
            Resources launcher = getPackageManager().getResourcesForApplication(LAUNCHER);
            int id = launcher.getIdentifier(choice == 2 ? "bg_2" : "bg_1", "mipmap", LAUNCHER);
            Drawable picture = id != 0 ? launcher.getDrawable(id, null) : null;
            if (picture instanceof BitmapDrawable) {
                crop.setBitmap(((BitmapDrawable) picture).getBitmap(), false);
            }
        } catch (PackageManager.NameNotFoundException | Resources.NotFoundException e) {
            // The preview stays on the plain launcher colour.
        }
    }

    private void load(final Uri uri) {
        showBusy(R.string.busy_load);
        new Thread(new Runnable() {
            @Override
            public void run() {
                Bitmap bitmap = null;
                try {
                    bitmap = decode(uri);
                } catch (IOException | RuntimeException | OutOfMemoryError e) {
                    // Reported below.
                }
                final Bitmap loaded = bitmap;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        hideBusy();
                        if (loaded == null) {
                            hint.setText(R.string.load_failed);
                            return;
                        }
                        crop.setBitmap(loaded, true);
                        hint.setText(R.string.hint_drag);
                        apply.setEnabled(true);
                    }
                });
            }
        }).start();
    }

    /** Decodes no larger than needed to cover the screen; photos from a phone are many times that. */
    private Bitmap decode(Uri uri) throws IOException {
        ImageDecoder.Source source = ImageDecoder.createSource(getContentResolver(), uri);
        return ImageDecoder.decodeBitmap(source, new ImageDecoder.OnHeaderDecodedListener() {
            @Override
            public void onHeaderDecoded(ImageDecoder decoder, ImageDecoder.ImageInfo info, ImageDecoder.Source source) {
                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                int width = info.getSize().getWidth();
                int height = info.getSize().getHeight();
                float scale = Math.min(1f, Math.max(WIDTH / (float) width, HEIGHT / (float) height));
                if (scale < 1f) {
                    decoder.setTargetSize(Math.max(1, Math.round(width * scale)), Math.max(1, Math.round(height * scale)));
                }
            }
        });
    }

    private void applyPicture() {
        if (!installer.isSetUp()) {
            hint.setText(R.string.setup_missing);
            return;
        }
        final Bitmap picture = crop.render(WIDTH, HEIGHT);
        build(new Overlay() {
            @Override
            public byte[] make() throws IOException {
                ByteArrayOutputStream png = new ByteArrayOutputStream();
                picture.compress(Bitmap.CompressFormat.PNG, 100, png);
                picture.recycle();
                try (InputStream template = getAssets().open("overlay-image.apk")) {
                    return OverlayApk.withWallpaper(template, png.toByteArray());
                }
            }
        }, R.string.done);
    }

    /** The plain overlay changes nothing, which leaves the launcher on its own pictures and on Chery's themes. */
    private void reset() {
        if (!installer.isSetUp()) {
            hint.setText(R.string.setup_missing);
            return;
        }
        build(new Overlay() {
            @Override
            public byte[] make() throws IOException {
                try (InputStream template = getAssets().open("overlay-none.apk")) {
                    return OverlayApk.unchanged(template);
                }
            }
        }, R.string.reset_done);
    }

    private interface Overlay {
        byte[] make() throws IOException;
    }

    private void build(final Overlay overlay, int done) {
        doneText = done;
        showBusy(R.string.busy_prepare);
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    byte[] signed = V2Signer.sign(overlay.make(), V2Signer.key(asset("overlay.pk8")), V2Signer.certificate(asset("overlay.der")));
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            busyText.setText(R.string.busy_install);
                        }
                    });
                    installer.install(signed);
                } catch (final IOException | GeneralSecurityException | RuntimeException | OutOfMemoryError e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            onFailed(String.valueOf(e.getMessage()));
                        }
                    });
                }
            }
        }).start();
    }

    private byte[] asset(String name) throws IOException {
        try (InputStream in = getAssets().open(name)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            for (int n = in.read(buffer); n > 0; n = in.read(buffer)) {
                out.write(buffer, 0, n);
            }
            return out.toByteArray();
        }
    }

    @Override
    public void onInstalled() {
        hideBusy();
        Toast.makeText(this, doneText, Toast.LENGTH_LONG).show();
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            }
        }, HOME_DELAY_MS);
    }

    @Override
    public void onCancelled() {
        hideBusy();
        hint.setText(R.string.cancelled);
    }

    @Override
    public void onFailed(String message) {
        hideBusy();
        hint.setText(getString(R.string.failed, message));
    }

    private void showBusy(int text) {
        busyText.setText(text);
        busy.setVisibility(View.VISIBLE);
    }

    private void hideBusy() {
        busy.setVisibility(View.GONE);
    }
}
