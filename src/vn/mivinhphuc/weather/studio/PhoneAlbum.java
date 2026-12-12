package vn.mivinhphuc.weather.studio;

import android.content.Context;
import android.net.Uri;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

/** Read-only compatibility for an active wallpaper or rotation saved by v1.6/v1.7. */
final class PhoneAlbum {
    private static final int MAX_PHOTOS = 6;
    private static final Pattern PHOTO = Pattern.compile("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}[.]jpg");
    private static final PhoneAlbum EMPTY = new PhoneAlbum("", Collections.emptyList(), 0, 0, 0);

    private final String revision;
    private final List<File> photos;
    private final int start;
    private final int minutes;
    private final long since;

    private PhoneAlbum(String revision, List<File> photos, int start, int minutes, long since) {
        this.revision = revision;
        this.photos = photos;
        this.start = start;
        this.minutes = minutes;
        this.since = since;
    }

    private int active() {
        if (minutes == 0 || photos.size() < 2) return start;
        long elapsed = Math.max(0L, System.currentTimeMillis() - since);
        return (int) ((start + elapsed / (minutes * 60000L)) % photos.size());
    }

    static File current(Context context) {
        PhoneAlbum album = read(context);
        return album.photos.isEmpty() ? null : album.photos.get(album.active());
    }

    static String key(Context context) {
        PhoneAlbum album = read(context);
        return album.revision + "-" + album.active();
    }

    static int count(Context context) { return read(context).photos.size(); }

    private static File directory(Context context) {
        return new File(context.getFilesDir(), "phone-album");
    }

    private static synchronized PhoneAlbum read(Context context) {
        File dir = directory(context);
        File index = new File(dir, "index");
        if (!index.isFile()) return EMPTY;
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(index)))) {
            String id = UUID.fromString(in.readUTF()).toString();
            int count = in.readUnsignedByte();
            int start = in.readUnsignedByte();
            int minutes = in.readUnsignedByte();
            long since = in.readLong();
            if (count > MAX_PHOTOS || start >= Math.max(count, 1)) return EMPTY;
            List<File> files = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                String name = in.readUTF();
                if (!PHOTO.matcher(name).matches()) return EMPTY;
                File photo = new File(dir, name);
                if (!photo.isFile()) return EMPTY;
                files.add(photo);
            }
            return new PhoneAlbum(id, files, start, minutes, since);
        } catch (IOException | IllegalArgumentException error) {
            return EMPTY;
        }
    }

    static List<Uri> legacyPhotos(Context context) {
        List<Uri> photos = new ArrayList<>();
        for (File file : read(context).photos) photos.add(Uri.fromFile(file));
        return photos;
    }
}
