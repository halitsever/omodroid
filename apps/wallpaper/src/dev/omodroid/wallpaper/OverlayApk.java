package dev.omodroid.wallpaper;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Rewrites the overlay template from the app's assets into an unsigned APK. No Android classes, so the build can test it. */
final class OverlayApk {
    private static final String[] WALLPAPERS = {"/bg_1.png", "/bg_2.png"};

    private OverlayApk() {
    }

    /** Puts the picture in place of both launcher backgrounds, so either choice in Chery's settings shows it. */
    static byte[] withWallpaper(InputStream template, byte[] png) throws IOException {
        List<Entry> entries = read(template);
        int replaced = 0;
        for (Entry entry : entries) {
            for (String wallpaper : WALLPAPERS) {
                if (entry.name.endsWith(wallpaper)) {
                    entry.data = png;
                    replaced++;
                }
            }
        }
        if (replaced != WALLPAPERS.length) {
            throw new IOException("template holds " + replaced + " wallpapers");
        }
        return write(entries);
    }

    static byte[] unchanged(InputStream template) throws IOException {
        return write(read(template));
    }

    private static List<Entry> read(InputStream in) throws IOException {
        List<Entry> entries = new ArrayList<>();
        ZipInputStream zip = new ZipInputStream(in);
        byte[] buffer = new byte[64 * 1024];
        for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
            if (entry.isDirectory()) {
                continue;
            }
            ByteArrayOutputStream data = new ByteArrayOutputStream();
            for (int n = zip.read(buffer); n > 0; n = zip.read(buffer)) {
                data.write(buffer, 0, n);
            }
            entries.add(new Entry(entry.getName(), data.toByteArray()));
        }
        return entries;
    }

    /** Stores every entry uncompressed with its data on a 4-byte boundary, as zipalign would, so the framework can map it. */
    private static byte[] write(List<Entry> entries) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream central = new ByteArrayOutputStream();
        for (Entry entry : entries) {
            byte[] name = entry.name.getBytes(StandardCharsets.UTF_8);
            CRC32 crc = new CRC32();
            crc.update(entry.data);
            int offset = out.size();
            int padding = (4 - (offset + 30 + name.length) % 4) % 4;
            ByteBuffer local = header(30 + name.length + padding);
            local.putInt(0x04034b50).putShort((short) 10).putShort((short) 0).putShort((short) 0);
            local.putShort((short) 0).putShort((short) 0x21);
            local.putInt((int) crc.getValue()).putInt(entry.data.length).putInt(entry.data.length);
            local.putShort((short) name.length).putShort((short) padding).put(name);
            out.write(local.array());
            out.write(entry.data);

            ByteBuffer record = header(46 + name.length);
            record.putInt(0x02014b50).putShort((short) 20).putShort((short) 10).putShort((short) 0).putShort((short) 0);
            record.putShort((short) 0).putShort((short) 0x21);
            record.putInt((int) crc.getValue()).putInt(entry.data.length).putInt(entry.data.length);
            record.putShort((short) name.length).putShort((short) 0).putShort((short) 0).putShort((short) 0).putShort((short) 0);
            record.putInt(0).putInt(offset).put(name);
            central.write(record.array());
        }
        int centralOffset = out.size();
        out.write(central.toByteArray());
        ByteBuffer end = header(22);
        end.putInt(0x06054b50).putShort((short) 0).putShort((short) 0);
        end.putShort((short) entries.size()).putShort((short) entries.size());
        end.putInt(central.size()).putInt(centralOffset).putShort((short) 0);
        out.write(end.array());
        return out.toByteArray();
    }

    private static ByteBuffer header(int size) {
        return ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN);
    }

    private static final class Entry {
        final String name;
        byte[] data;

        Entry(String name, byte[] data) {
            this.name = name;
            this.data = data;
        }
    }
}
