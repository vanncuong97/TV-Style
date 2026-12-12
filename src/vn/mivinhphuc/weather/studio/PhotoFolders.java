package vn.mivinhphuc.weather.studio;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

final class PhotoFolders {
    static boolean isImage(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        return lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png")
                || lower.endsWith(".webp");
    }
    static List<File> scan(List<File> roots) {
        List<File> result = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        for (File root : roots) {
            try {
                File dir = root.getCanonicalFile();
                walk(dir, dir.getPath() + File.separator, 0, visited, result);
            } catch (IOException | SecurityException ignored) { }
        }
        Collections.sort(result, (a,b) -> Long.compare(b.lastModified(), a.lastModified()));
        return result;
    }
    private static void walk(File dir, String prefix, int depth, Set<String> seen, List<File> out) {
        if (depth > 4 || seen.size() >= 5000 || out.size() >= 1500 || !seen.add(dir.getPath())) return;
        try {
            File[] children = dir.listFiles();
            if (children == null) return;
            for (File item : children) {
                if (item.getName().startsWith(".") || out.size() >= 1500) continue;
                File f = item.getCanonicalFile();
                if (!f.getPath().startsWith(prefix)) continue;
                if (f.isDirectory()) walk(f, prefix, depth + 1, seen, out);
                else if (f.isFile() && f.canRead() && isImage(item.getName()) && seen.add(f.getPath())) out.add(f);
            }
        } catch (IOException | SecurityException ignored) { }
    }
}
