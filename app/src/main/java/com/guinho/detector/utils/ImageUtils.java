package com.guinho.detector.utils;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import java.io.IOException;
import java.io.OutputStream;
import java.util.List;
import com.guinho.detector.R;
import org.tensorflow.lite.task.vision.detector.Detection;

public class ImageUtils {

    private static final String TAG = "ImageUtils";

    @NonNull
    public static Bitmap drawDetectionsOnBitmap(@NonNull Bitmap sourceBitmap, @Nullable List<Detection> detections, @NonNull Context context) {
        Bitmap mutableBitmap = sourceBitmap.copy(Bitmap.Config.ARGB_8888, true);
        Canvas canvas = new Canvas(mutableBitmap);

        Paint boxPaint = new Paint();
        boxPaint.setColor(ContextCompat.getColor(context, R.color.bounding_box_color));
        boxPaint.setStrokeWidth(Math.max(4f, sourceBitmap.getWidth() / 100f));
        boxPaint.setStyle(Paint.Style.STROKE);

        float textSize = Math.max(28f, sourceBitmap.getWidth() / 25f);

        Paint textBackgroundPaint = new Paint();
        textBackgroundPaint.setColor(Color.BLACK);
        textBackgroundPaint.setStyle(Paint.Style.FILL);
        textBackgroundPaint.setTextSize(textSize);

        Paint textPaint = new Paint();
        textPaint.setColor(Color.WHITE);
        textPaint.setStyle(Paint.Style.FILL);
        textPaint.setTextSize(textSize);

        Rect bounds = new Rect();

        if (detections != null) {
            for (Detection detection : detections) {
                RectF box = detection.getBoundingBox();
                canvas.drawRect(box, boxPaint);

                String labelText = "";
                if (detection.getCategories() != null && !detection.getCategories().isEmpty()) {
                    labelText = detection.getCategories().get(0).getLabel() + " "
                            + String.format("%.2f", detection.getCategories().get(0).getScore());
                }

                textBackgroundPaint.getTextBounds(labelText, 0, labelText.length(), bounds);
                float textWidth = bounds.width();
                float textHeight = bounds.height();

                canvas.drawRect(
                        box.left,
                        box.top,
                        box.left + textWidth + 12,
                        box.top + textHeight + 12,
                        textBackgroundPaint
                );

                canvas.drawText(labelText, box.left, box.top + bounds.height(), textPaint);
            }
        }

        return mutableBitmap;
    }

    @Nullable
    public static Uri saveBitmapToGallery(@NonNull Context context, @NonNull Bitmap bitmap, @NonNull String title) {
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.TITLE, title);
        values.put(MediaStore.Images.Media.DISPLAY_NAME, title + "_" + System.currentTimeMillis() + ".jpg");
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/NeuroVision");
            values.put(MediaStore.Images.Media.IS_PENDING, 1);
        }

        ContentResolver resolver = context.getContentResolver();
        Uri uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);

        if (uri != null) {
            try (OutputStream out = resolver.openOutputStream(uri)) {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out);
            } catch (IOException e) {
                Log.e(TAG, "Erro ao salvar a imagem na galeria", e);
                return null;
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear();
                values.put(MediaStore.Images.Media.IS_PENDING, 0);
                resolver.update(uri, values, null, null);
            }
        }

        return uri;
    }
}
