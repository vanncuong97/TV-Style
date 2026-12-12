package vn.mivinhphuc.weather.studio;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static vn.mivinhphuc.weather.studio.PhotoDialogUi.dp;

final class ReceivePhotos implements Application.ActivityLifecycleCallbacks {
    private final Preview owner;
    private final Runnable onSaved;
    private final Dialog dialog;
    private final TextView title, message;
    private final ImageView image;
    private final LinearLayout panel, details, actions;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final CountDownLatch stopped = new CountDownLatch(1);
    private int index;
    private Button previous, next, save;
    private List<Bitmap> previews;
    private boolean waitingPermission;

    static void open(Preview activity, Runnable onSaved) {
        if (!activity.isFinishing() && !activity.isDestroyed()) {
            new ReceivePhotos(activity, onSaved).show();
        }
    }

    private ReceivePhotos(Preview activity, Runnable onSaved) {
        owner = activity;
        this.onSaved = onSaved;
        dialog = new Dialog(owner, android.R.style.Theme_Material_NoActionBar_Fullscreen);
        dialog.setOwnerActivity(owner);
        dialog.setCanceledOnTouchOutside(false);
        dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        DisplayMetrics screen = owner.getResources().getDisplayMetrics();
        int inset = dp(owner, screen.heightPixels < dp(owner, 460) ? 14 : 24);
        int width = Math.min(dp(owner, 880), screen.widthPixels - 2 * inset);
        int side = Math.min(Math.round(width * 0.39f), screen.heightPixels - 4 * inset);
        FrameLayout backdrop = new FrameLayout(owner);
        backdrop.setBackgroundColor(PhotoDialogUi.BACKDROP);
        backdrop.setPadding(0, inset, 0, inset);
        panel = new LinearLayout(owner);
        panel.setBackground(PhotoDialogUi.rounded(owner, PhotoDialogUi.PANEL));
        panel.setGravity(Gravity.CENTER_VERTICAL);
        panel.setPadding(inset, inset, inset, inset);
        backdrop.addView(panel, new FrameLayout.LayoutParams(width, -2, Gravity.CENTER));

        image = new ImageView(owner);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setBackground(PhotoDialogUi.rounded(owner, PhotoDialogUi.BACKDROP));
        image.setClipToOutline(true);
        panel.addView(image, new LinearLayout.LayoutParams(side, side));
        details = new LinearLayout(owner);
        details.setOrientation(LinearLayout.VERTICAL);
        details.setPadding(dp(owner, 32), 0, 0, 0);
        panel.addView(details, new LinearLayout.LayoutParams(0, -2, 1));
        title = PhotoDialogUi.heading(owner, "Nhận ảnh từ điện thoại");
        details.addView(title);
        message = new TextView(owner);
        message.setTextSize(17);
        message.setTextColor(PhotoDialogUi.SECONDARY);
        message.setLineSpacing(dp(owner, 4), 1);
        message.setPadding(0, dp(owner, 14), 0, inset);
        message.setText("Đang tạo mã QR dùng một lần…");
        details.addView(message);
        actions = new LinearLayout(owner);
        actions.setGravity(Gravity.CENTER);
        details.addView(actions, new LinearLayout.LayoutParams(-2, -2));
        dialog.setContentView(backdrop);
    }

    private Button action(String label, Runnable click) {
        Button button = new Button(owner);
        PhotoDialogUi.button(button);
        button.setText(label);
        button.setOnClickListener(view -> click.run());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, -2);
        if (actions.getChildCount() > 0) params.setMarginStart(dp(owner, 10));
        actions.addView(button, params);
        return button;
    }

    // Give landscape photos the full width. The same controls stay together below the preview.
    private void centerDetails(boolean preview) {
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.getLayoutParams().height = preview ? -1 : -2;
        details.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        details.setPadding(0, preview ? dp(owner, 10) : 0, 0, 0);
        details.setGravity(Gravity.CENTER_HORIZONTAL);
        title.setGravity(Gravity.CENTER);
        message.setGravity(Gravity.CENTER);
        message.setPadding(0, dp(owner, 6), 0, dp(owner, 16));
        if (preview) {
            image.setBackgroundColor(PhotoDialogUi.PANEL);
            image.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1));
        }
    }

    private void show() {
        Button cancel = action("Hủy", dialog::dismiss);
        dialog.setOnDismissListener(ignored -> {
            stopped.countDown();
            main.removeCallbacksAndMessages(null);
            owner.getApplication().unregisterActivityLifecycleCallbacks(this);
            image.setImageDrawable(null);
            previews = null;
        });
        dialog.show();
        owner.getApplication().registerActivityLifecycleCallbacks(this);
        cancel.requestFocus();
        new Thread(this::receive, "phone-wallpaper-receive").start();
    }

    private boolean active() {
        return dialog.isShowing() && !owner.isFinishing() && !owner.isDestroyed();
    }

    private void whileWaiting(Runnable update) {
        main.post(() -> {
            if (active() && stopped.getCount() != 0) update.run();
        });
    }

    private void receive() {
        try (PhotoRelay relay = PhotoRelay.start()) {
            if (stopped.getCount() == 0) return;
            Bitmap qr = relay.qr();
            long deadline = relay.deadline;
            whileWaiting(() -> {
                BitmapDrawable code = new BitmapDrawable(owner.getResources(), qr);
                code.setFilterBitmap(false);
                image.setBackground(PhotoDialogUi.rounded(owner, Color.WHITE));
                image.setImageDrawable(code);
                image.setContentDescription("Mã QR nhận ảnh");
                tick(deadline);
            });
            do {
                if (stopped.getCount() == 0) return;
                List<byte[]> photos = relay.receive();
                if (photos == null) continue;
                if (stopped.getCount() == 0) return;
                List<Bitmap> decoded = new ArrayList<>(photos.size());
                for (byte[] jpeg : photos) decoded.add(PhotoRelay.preview(jpeg));
                whileWaiting(() -> review(photos, decoded));
                return;
            } while (!stopped.await(3, TimeUnit.SECONDS));
        } catch (PhotoRelay.Expired expired) {
            whileWaiting(this::expired);
        } catch (PhotoRelay.BadPhoto | GeneralSecurityException invalid) {
            whileWaiting(() -> failed("Không xác minh được ảnh. Hãy mở mã mới rồi gửi lại."));
        } catch (Exception error) {
            whileWaiting(() -> failed("Không kết nối được. Kiểm tra mạng trên TV rồi mở mã mới."));
        }
    }

    private void tick(long deadline) {
        if (!active() || stopped.getCount() == 0) return;
        long remaining = deadline - SystemClock.elapsedRealtime();
        if (remaining <= 0) {
            expired();
            return;
        }
        long seconds = (remaining + 999) / 1000;
        String timer = String.format(Locale.ROOT, "Mã dùng một lần  ·  Còn %d:%02d",
                seconds / 60, seconds % 60);
        message.setText(new SpannableStringBuilder()
                .append("Quét mã bằng điện thoại. Chọn tối đa 6 ảnh rồi nhấn Gửi.\n")
                .append(timer, new ForegroundColorSpan(PhotoDialogUi.ACCENT), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE));
        main.postDelayed(() -> tick(deadline), Math.min(1000, remaining));
    }

    private void expired() {
        failed("Mã QR đã hết hạn. Mở lại mục nhận ảnh để lấy mã mới.");
    }

    private void failed(String reason) {
        stopped.countDown();
        image.setImageDrawable(null);
        image.setVisibility(View.GONE);
        centerDetails(false);
        title.setText("Chưa lưu ảnh");
        message.setText(reason);
        actions.removeAllViews();
        action("Đóng", dialog::dismiss).requestFocus();
    }

    private void review(List<byte[]> photos, List<Bitmap> decoded) {
        stopped.countDown();
        previews = decoded;
        centerDetails(true);
        message.setText("Xem từng ảnh rồi chọn Lưu vào thư mục công khai Download/TV Style.\n"
                + "Ảnh nền hiện tại sẽ được giữ nguyên.");
        actions.removeAllViews();
        if (photos.size() > 1) {
            previous = action("Ảnh trước", () -> showPhoto(index - 1));
            next = action("Ảnh sau", () -> showPhoto(index + 1));
        }
        save = action("Lưu " + photos.size() + " ảnh", () -> store(photos));
        save.setEnabled(false);
        action("Từ chối", dialog::dismiss);
        showPhoto(0);
    }

    private void showPhoto(int page) {
        index = page;
        String label = "Ảnh " + (page + 1) + " / " + previews.size();
        title.setText(label);
        image.setContentDescription(label);
        image.setImageBitmap(previews.get(page));
        boolean last = page == previews.size() - 1;
        if (previous != null) {
            previous.setEnabled(page > 0);
            next.setEnabled(!last);
        }
        if (last) {
            save.setEnabled(true);
            save.requestFocus();
        } else if (page == 0) {
            next.requestFocus();
        }
    }

    private void store(List<byte[]> photos) {
        if (!active() || !save.isEnabled()) return;
        save.setEnabled(false);
        if (DownloadPhotos.needsWritePermission(owner)) {
            waitingPermission = true;
            owner.requestDownloadPermission(() -> {
                waitingPermission = false;
                if (!active()) return;
                save.setEnabled(true);
                if (DownloadPhotos.needsWritePermission(owner)) {
                    message.setText("Chưa lưu ảnh. TV cần quyền ghi vào Download. Bấm Lưu để thử lại.");
                    save.requestFocus();
                } else {
                    store(photos);
                }
            });
            return;
        }
        dialog.setCancelable(false);
        actions.removeAllViews();
        message.setText("Đang lưu vào Download/TV Style…");
        Context app = owner.getApplicationContext();
        new Thread(() -> {
            boolean written;
            try {
                DownloadPhotos.save(app, photos);
                written = true;
            } catch (IOException | RuntimeException error) {
                written = false;
            }
            boolean success = written;
            main.post(() -> {
                if (!active()) return;
                if (success) {
                    dialog.dismiss();
                    onSaved.run();
                } else {
                    dialog.setCancelable(true);
                    failed("TV chưa lưu được ảnh. Kiểm tra dung lượng trống rồi thử lại.");
                }
            });
        }, "phone-wallpaper-save").start();
    }

    @Override public void onActivityStopped(Activity activity) {
        if (owner == activity && !waitingPermission) dialog.dismiss();
    }
    @Override public void onActivityDestroyed(Activity activity) {
        if (owner == activity) dialog.dismiss();
    }
    @Override public void onActivityCreated(Activity activity, Bundle state) {}
    @Override public void onActivityStarted(Activity activity) {}
    @Override public void onActivityResumed(Activity activity) {}
    @Override public void onActivityPaused(Activity activity) {}
    @Override public void onActivitySaveInstanceState(Activity activity, Bundle state) {}
}
