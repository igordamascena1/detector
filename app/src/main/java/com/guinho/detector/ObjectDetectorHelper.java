package com.guinho.detector;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.SystemClock;
import android.util.Log;
import java.util.List;
import org.tensorflow.lite.gpu.CompatibilityList;
import org.tensorflow.lite.support.image.ImageProcessor;
import org.tensorflow.lite.support.image.TensorImage;
import org.tensorflow.lite.support.image.ops.Rot90Op;
import org.tensorflow.lite.task.core.BaseOptions;
import org.tensorflow.lite.task.vision.detector.Detection;
import org.tensorflow.lite.task.vision.detector.ObjectDetector;

public class ObjectDetectorHelper {

    public static final int DELEGATE_CPU = 0;
    public static final int DELEGATE_GPU = 1;
    public static final int DELEGATE_NNAPI = 2;

    public static final int MODEL_MOBILENETV1 = 0;
    public static final int MODEL_EFFICIENTDETV0 = 1;
    public static final int MODEL_EFFICIENTDETV1 = 2;
    public static final int MODEL_EFFICIENTDETV2 = 3;

    private float threshold;
    private int numThreads;
    private int maxResults;
    private int currentDelegate;
    private int currentModel;
    private final Context context;
    private final DetectorListener objectDetectorListener;
    private ObjectDetector objectDetector;

    public interface DetectorListener {
        void onError(String error);
        void onResults(List<Detection> results, long inferenceTime, int imageHeight, int imageWidth);
    }

    public ObjectDetectorHelper(Context context, DetectorListener objectDetectorListener) {
        this(0.5f, 2, 3, DELEGATE_CPU, MODEL_MOBILENETV1, context, objectDetectorListener);
    }

    public ObjectDetectorHelper(
            float threshold,
            int numThreads,
            int maxResults,
            int currentDelegate,
            int currentModel,
            Context context,
            DetectorListener objectDetectorListener
    ) {
        this.threshold = threshold;
        this.numThreads = numThreads;
        this.maxResults = maxResults;
        this.currentDelegate = currentDelegate;
        this.currentModel = currentModel;
        this.context = context;
        this.objectDetectorListener = objectDetectorListener;

        setupObjectDetector();
    }

    public void clearObjectDetector() {
        objectDetector = null;
    }

    public void setupObjectDetector() {
        ObjectDetector.ObjectDetectorOptions.Builder optionsBuilder =
                ObjectDetector.ObjectDetectorOptions.builder()
                        .setScoreThreshold(threshold)
                        .setMaxResults(maxResults);

        BaseOptions.Builder baseOptionsBuilder = BaseOptions.builder().setNumThreads(numThreads);

        switch (currentDelegate) {
            case DELEGATE_GPU:
                if (new CompatibilityList().isDelegateSupportedOnThisDevice()) {
                    baseOptionsBuilder.useGpu();
                } else if (objectDetectorListener != null) {
                    objectDetectorListener.onError("A aceleração por GPU não é suportada neste dispositivo.");
                }
                break;
            case DELEGATE_NNAPI:
                baseOptionsBuilder.useNnapi();
                break;
            case DELEGATE_CPU:
            default:
                break;
        }

        optionsBuilder.setBaseOptions(baseOptionsBuilder.build());

        String modelName;
        switch (currentModel) {
            case MODEL_EFFICIENTDETV0:
                modelName = "efficientdet-lite0.tflite";
                break;
            case MODEL_EFFICIENTDETV1:
                modelName = "efficientdet-lite1.tflite";
                break;
            case MODEL_EFFICIENTDETV2:
                modelName = "efficientdet-lite2.tflite";
                break;
            case MODEL_MOBILENETV1:
            default:
                modelName = "mobilenetv1.tflite";
                break;
        }

        try {
            objectDetector = ObjectDetector.createFromFileAndOptions(context, modelName, optionsBuilder.build());
        } catch (IllegalStateException | java.io.IOException e) {
            if (objectDetectorListener != null) {
                objectDetectorListener.onError(
                        "Falha ao inicializar o detector de objetos."
                );
            }
            Log.e("ObjectDetectorHelper", "Falha no TFLite ao carregar o modelo: " + e.getMessage());
        }
    }

    public void detect(Bitmap image, int imageRotation) {
        if (objectDetector == null) {
            setupObjectDetector();
        }

        long inferenceTime = SystemClock.uptimeMillis();

        ImageProcessor imageProcessor = new ImageProcessor.Builder()
                .add(new Rot90Op(-imageRotation / 90))
                .build();

        TensorImage tensorImage = imageProcessor.process(TensorImage.fromBitmap(image));

        List<Detection> results = (objectDetector != null) ? objectDetector.detect(tensorImage) : null;

        inferenceTime = SystemClock.uptimeMillis() - inferenceTime;

        if (objectDetectorListener != null) {
            objectDetectorListener.onResults(
                    results,
                    inferenceTime,
                    tensorImage.getHeight(),
                    tensorImage.getWidth()
            );
        }
    }

    public float getThreshold() {
        return threshold;
    }

    public void setThreshold(float threshold) {
        this.threshold = threshold;
    }

    public int getNumThreads() {
        return numThreads;
    }

    public void setNumThreads(int numThreads) {
        this.numThreads = numThreads;
    }

    public int getMaxResults() {
        return maxResults;
    }

    public void setMaxResults(int maxResults) {
        this.maxResults = maxResults;
    }

    public int getCurrentDelegate() {
        return currentDelegate;
    }

    public void setCurrentDelegate(int currentDelegate) {
        this.currentDelegate = currentDelegate;
    }

    public int getCurrentModel() {
        return currentModel;
    }

    public void setCurrentModel(int currentModel) {
        this.currentModel = currentModel;
    }
}
