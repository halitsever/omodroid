package dev.omodroid.wallpaper;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;

/** Runs the app's overlay rewrite and signing on the build machine, so apksigner can check the result. */
public final class SignCheck {
    private SignCheck() {
    }

    /** Arguments: template APK, picture, PKCS#8 key, DER certificate, output APK. */
    public static void main(String[] args) throws Exception {
        byte[] apk;
        try (InputStream template = Files.newInputStream(Paths.get(args[0]))) {
            apk = OverlayApk.withWallpaper(template, Files.readAllBytes(Paths.get(args[1])));
        }
        byte[] signed = V2Signer.sign(apk, V2Signer.key(Files.readAllBytes(Paths.get(args[2]))), V2Signer.certificate(Files.readAllBytes(Paths.get(args[3]))));
        Files.write(Paths.get(args[4]), signed);
    }
}
