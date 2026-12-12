package vn.mivinhphuc.weather.studio;
import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
class FolderSmoke {
    public static void main(String[] args) throws Exception {
        File root = Files.createTempDirectory("weather-folders-").toFile();
        File sub = new File(root, "nested"); sub.mkdir();
        File pic = new File(sub, "wallpaper.JPG"); if (!pic.createNewFile()) throw new AssertionError();
        File extra = new File(root, "notes.txt"); extra.createNewFile();
        File hidden = new File(root, ".secret.png"); hidden.createNewFile();
        File outside = Files.createTempFile("outside-", ".png").toFile();
        File link = new File(root, "external.png");
        Files.createSymbolicLink(link.toPath(), outside.toPath());
        try {
            List<File> listed = PhotoFolders.scan(Arrays.asList(root, root));
            if (listed.size() != 1 || !listed.get(0).equals(pic.getCanonicalFile())) throw new AssertionError(listed);
            System.out.println("PASS: nested image, suffix filtering, duplicate roots and symlink confinement");
        } finally { link.delete(); outside.delete(); hidden.delete(); extra.delete(); pic.delete(); sub.delete(); root.delete(); }
    }
}
