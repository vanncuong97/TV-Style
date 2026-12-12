package vn.mivinhphuc.weather.studio;

import android.graphics.Bitmap;
import android.graphics.Color;
import io.nayuki.qrcodegen.QrCode;
import java.util.Arrays;

final class QrImage {
    private static final int QUIET_ZONE = 4;
    private static final int PIXELS_PER_MODULE = 10;

    private QrImage() {}

    static Bitmap draw(String link) {
        QrCode code = QrCode.encodeText(link, QrCode.Ecc.MEDIUM);
        int side = (code.size + 2 * QUIET_ZONE) * PIXELS_PER_MODULE;
        int[] pixels = new int[side * side];
        Arrays.fill(pixels, Color.WHITE);

        // Paint each module on whole pixels to keep its edges sharp.
        for (int y = 0; y < code.size; y++) {
            int top = (y + QUIET_ZONE) * PIXELS_PER_MODULE;
            for (int x = 0; x < code.size; x++) {
                if (!code.getModule(x, y)) continue;
                int left = (x + QUIET_ZONE) * PIXELS_PER_MODULE;
                for (int row = top; row < top + PIXELS_PER_MODULE; row++) {
                    int start = row * side + left;
                    Arrays.fill(pixels, start, start + PIXELS_PER_MODULE, Color.BLACK);
                }
            }
        }
        return Bitmap.createBitmap(pixels, side, side, Bitmap.Config.ARGB_8888);
    }
}
