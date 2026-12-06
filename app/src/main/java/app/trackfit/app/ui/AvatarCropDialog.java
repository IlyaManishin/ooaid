package app.trackfit.app.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.net.Uri;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.core.view.ViewCompat;
import app.trackfit.app.R;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.function.Consumer;

final class AvatarCropDialog {
    private AvatarCropDialog() {}

    static void show(Context context, Bitmap source, Consumer<Uri> onCropped, Runnable onError) {
        LinearLayout body = Ui.column(context);
        Ui.pad(body, 16, 16);

        TextView title = Ui.text(context, context.getString(R.string.profile_crop_photo), 18, R.color.ui_text, true);
        title.setGravity(Gravity.CENTER_HORIZONTAL);
        ViewCompat.setAccessibilityHeading(title, true);
        Ui.block(body, title, 12);

        CropView cropView = new CropView(context, source);
        var cropParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(context, 300));
        cropParams.bottomMargin = Ui.dp(context, 14);
        body.addView(cropView, cropParams);

        AlertDialog dialog = Ui.formDialog(body);
        LinearLayout actions = Ui.row(context);
        Ui.weight(actions, Ui.outlinedButton(context, R.string.cancel, 0,
                R.color.ui_card, R.color.ui_text, R.color.ui_border, dialog::dismiss), 8);
        Ui.weight(actions, Ui.outlinedButton(context, R.string.done, 0,
                R.color.ui_text, R.color.ui_card, 0, () -> {
                    Bitmap cropped = cropView.crop(512);
                    try {
                        File out = File.createTempFile("avatar-crop-", ".png", context.getCacheDir());
                        try (FileOutputStream stream = new FileOutputStream(out)) {
                            cropped.compress(Bitmap.CompressFormat.PNG, 100, stream);
                        }
                        dialog.dismiss();
                        onCropped.accept(Uri.fromFile(out));
                    } catch (IOException ignored) {
                        dialog.dismiss();
                        onError.run();
                    }
                }), 0);
        Ui.block(body, actions, 0);
        Ui.showFormDialog(dialog);
    }

    @SuppressLint("ViewConstructor")
    private static final class CropView extends View {
        private final Bitmap bitmap;
        private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint scrimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clipPath = new Path();
        private final RectF frame = new RectF();
        private final Matrix matrix = new Matrix();
        private final ScaleGestureDetector scaleDetector;
        private float minScale = 1f;
        private float scale = 1f;
        private float offsetX;
        private float offsetY;
        private float lastX;
        private float lastY;
        private boolean dragging;
        private boolean initialized;

        CropView(Context context, Bitmap bitmap) {
            super(context);
            this.bitmap = bitmap;
            scrimPaint.setColor(0x88182338);
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(Ui.dp(context, 2));
            borderPaint.setColor(0xFFFFFFFF);
            scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                @Override
                public boolean onScale(ScaleGestureDetector detector) {
                    float next = Math.max(minScale, Math.min(minScale * 5f, scale * detector.getScaleFactor()));
                    float factor = next / scale;
                    offsetX = detector.getFocusX() - (detector.getFocusX() - offsetX) * factor;
                    offsetY = detector.getFocusY() - (detector.getFocusY() - offsetY) * factor;
                    scale = next;
                    clamp();
                    invalidate();
                    return true;
                }
            });
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldW, int oldH) {
            super.onSizeChanged(w, h, oldW, oldH);
            float side = Math.min(w, h) - Ui.dp(getContext(), 24);
            float left = (w - side) / 2f;
            float top = (h - side) / 2f;
            frame.set(left, top, left + side, top + side);
            minScale = Math.max(frame.width() / bitmap.getWidth(), frame.height() / bitmap.getHeight());
            if (!initialized) {
                scale = minScale;
                offsetX = frame.centerX() - (bitmap.getWidth() * scale) / 2f;
                offsetY = frame.centerY() - (bitmap.getHeight() * scale) / 2f;
                initialized = true;
            }
            clamp();
        }

        private void clamp() {
            float drawnW = bitmap.getWidth() * scale;
            float drawnH = bitmap.getHeight() * scale;
            offsetX = Math.min(frame.left, Math.max(frame.right - drawnW, offsetX));
            offsetY = Math.min(frame.top, Math.max(frame.bottom - drawnH, offsetY));
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            scaleDetector.onTouchEvent(event);
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN -> {
                    lastX = event.getX();
                    lastY = event.getY();
                    dragging = true;
                }
                case MotionEvent.ACTION_MOVE -> {
                    if (dragging && !scaleDetector.isInProgress() && event.getPointerCount() == 1) {
                        offsetX += event.getX() - lastX;
                        offsetY += event.getY() - lastY;
                        lastX = event.getX();
                        lastY = event.getY();
                        clamp();
                        invalidate();
                    }
                }
                case MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> dragging = false;
                default -> {}
            }
            return true;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            matrix.reset();
            matrix.postScale(scale, scale);
            matrix.postTranslate(offsetX, offsetY);
            canvas.drawBitmap(bitmap, matrix, bitmapPaint);

            float corner = frame.width() * 0.18f;
            clipPath.reset();
            clipPath.addRoundRect(frame, corner, corner, Path.Direction.CW);
            canvas.save();
            canvas.clipOutPath(clipPath);
            canvas.drawRect(0, 0, getWidth(), getHeight(), scrimPaint);
            canvas.restore();
            canvas.drawRoundRect(frame, corner, corner, borderPaint);
        }

        Bitmap crop(int size) {
            Bitmap output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(output);
            float factor = size / frame.width();
            Matrix cropMatrix = new Matrix();
            cropMatrix.postScale(scale * factor, scale * factor);
            cropMatrix.postTranslate((offsetX - frame.left) * factor, (offsetY - frame.top) * factor);
            canvas.drawBitmap(bitmap, cropMatrix, bitmapPaint);
            return output;
        }
    }
}
