package com.guinho.detector;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.AspectRatio;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.common.util.concurrent.ListenableFuture;

import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.guinho.detector.utils.ImageUtils;
import org.tensorflow.lite.task.vision.detector.Detection;

/**
 * Activity responsável por gerenciar a câmera (via CameraX), processar frames de vídeo em tempo real
 * com o TensorFlow Lite (ObjectDetectorHelper) e exibir caixas delimitadoras na tela (OverlayView).
 */
public class CameraActivity extends AppCompatActivity implements ObjectDetectorHelper.DetectorListener {

    private static final String TAG = "CameraActivity";
    
    // Componentes de interface (Botões, Preview da câmera, Overlay de desenhos e Texto de tempo de inferência)
    private Button btn_configurar, btn_capturar;
    private PreviewView viewFinder;
    private OverlayView overlay;
    private TextView tvInferenceTimeOverlay;

    // Auxiliar do TensorFlow Lite para detecção de objetos
    private ObjectDetectorHelper objectDetectorHelper;
    
    // Executor em segundo plano para análise de imagem da câmera
    private ExecutorService cameraExecutor;
    private int lensFacing = CameraSelector.LENS_FACING_BACK;

    // Armazenamento das últimas detecções e tempo de inferência
    private List<Detection> latestDetections = new LinkedList<>();
    private long lastInferenceTime = 0;

    // Buffer de imagem bruto da câmera e rotação atual para captura correta de fotos
    private Bitmap bitmapBuffer;
    private int currentImageRotation = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_camera);

        // Tratamento de margens para telas com entalhes e barras do sistema
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Vinculação dos componentes visuais do XML
        btn_configurar = findViewById(R.id.btn_configurar);
        btn_capturar = findViewById(R.id.btn_capturar);
        viewFinder = findViewById(R.id.view_finder);
        overlay = findViewById(R.id.overlay);
        tvInferenceTimeOverlay = findViewById(R.id.tv_inference_time);

        // Inicializa o executor de thread única para processamento de IA
        cameraExecutor = Executors.newSingleThreadExecutor();

        // Inicializa o helper de detecção de objetos do TensorFlow Lite
        objectDetectorHelper = new ObjectDetectorHelper(this, this);

        // Configura o botão de opções/configurações (abre o painel inferior - Bottom Sheet)
        btn_configurar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showSettingsBottomSheet();
            }
        });

        // Configura o botão de captura de foto com os objetos marcados
        btn_capturar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (bitmapBuffer == null) {
                    Toast.makeText(CameraActivity.this, "Aguardando câmera...", Toast.LENGTH_SHORT).show();
                    return;
                }
                try {
                    // Copia o buffer atual do frame da câmera e aplica a rotação correta
                    Bitmap frameCopy = bitmapBuffer.copy(Bitmap.Config.ARGB_8888, true);
                    if (currentImageRotation != 0) {
                        Matrix matrix = new Matrix();
                        matrix.postRotate(currentImageRotation);
                        frameCopy = Bitmap.createBitmap(frameCopy, 0, 0, frameCopy.getWidth(), frameCopy.getHeight(), matrix, true);
                    }
                    // Desenha as caixas dos objetos detectados sobre a foto
                    Bitmap markedBitmap = ImageUtils.drawDetectionsOnBitmap(frameCopy, latestDetections, CameraActivity.this);
                    // Salva a imagem resultante na galeria do dispositivo
                    Uri uri = ImageUtils.saveBitmapToGallery(CameraActivity.this, markedBitmap, "ObjectDetection");
                    if (uri != null) {
                        Toast.makeText(CameraActivity.this, "Foto com objetos detectados salva na galeria!", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(CameraActivity.this, "Erro ao salvar foto.", Toast.LENGTH_SHORT).show();
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Erro ao capturar foto", e);
                    Toast.makeText(CameraActivity.this, "Erro ao capturar foto.", Toast.LENGTH_SHORT).show();
                }
            }
        });

        // Verifica permissão de câmera antes de iniciar
        if (allPermissionsGranted()) {
            startCamera();
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, 10);
        }
    }

    /**
     * Verifica se a permissão da câmera foi concedida.
     */
    private boolean allPermissionsGranted() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 10) {
            if (allPermissionsGranted()) {
                startCamera();
            } else {
                Toast.makeText(this, "Permissão de câmera negada.", Toast.LENGTH_SHORT).show();
                finish();
            }
        }
    }

    /**
     * Configura e inicia a câmera utilizando o CameraX (Preview + ImageAnalysis).
     */
    @SuppressLint("UnsafeOptInUsageError")
    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                int rotation = viewFinder.getDisplay().getRotation();

                // Caso de uso: Pré-visualização da câmera em tempo real
                Preview preview = new Preview.Builder()
                        .setTargetAspectRatio(AspectRatio.RATIO_4_3)
                        .setTargetRotation(rotation)
                        .build();
                preview.setSurfaceProvider(viewFinder.getSurfaceProvider());

                // Caso de uso: Análise de imagem frame a frame para a IA de detecção
                ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                        .setTargetAspectRatio(AspectRatio.RATIO_4_3)
                        .setTargetRotation(rotation)
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                        .build();

                imageAnalysis.setAnalyzer(cameraExecutor, image -> {
                    if (bitmapBuffer == null) {
                        bitmapBuffer = Bitmap.createBitmap(
                                image.getWidth(),
                                image.getHeight(),
                                Bitmap.Config.ARGB_8888
                        );
                    }
                    // Copia os pixels do frame para o buffer e armazena a rotação
                    bitmapBuffer.copyPixelsFromBuffer(image.getPlanes()[0].getBuffer());
                    currentImageRotation = image.getImageInfo().getRotationDegrees();

                    Bitmap detectBitmap = bitmapBuffer.copy(Bitmap.Config.ARGB_8888, false);
                    image.close();

                    // Executa a detecção de objetos no frame atual
                    objectDetectorHelper.detect(detectBitmap, currentImageRotation);
                });

                CameraSelector cameraSelector = new CameraSelector.Builder()
                        .requireLensFacing(lensFacing)
                        .build();

                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageAnalysis);

            } catch (ExecutionException | InterruptedException e) {
                Log.e(TAG, "Erro ao iniciar a câmera", e);
            }
        }, ContextCompat.getMainExecutor(this));
    }

    /**
     * Exibe o painel inferior (Bottom Sheet) com as configurações do modelo, delegate, threshold, max results e threads.
     */
    private void showSettingsBottomSheet() {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this);
        View bottomSheetView = getLayoutInflater().inflate(R.layout.info_bottom_sheet, null);
        bottomSheetDialog.setContentView(bottomSheetView);

        // Vinculação dos componentes do Bottom Sheet
        TextView tvInferenceTimeVal = bottomSheetView.findViewById(R.id.inference_time_val);
        TextView tvThresholdValue = bottomSheetView.findViewById(R.id.threshold_value);
        ImageButton btnThresholdMinus = bottomSheetView.findViewById(R.id.threshold_minus);
        ImageButton btnThresholdPlus = bottomSheetView.findViewById(R.id.threshold_plus);

        TextView tvMaxResultsValue = bottomSheetView.findViewById(R.id.max_results_value);
        ImageButton btnMaxResultsMinus = bottomSheetView.findViewById(R.id.max_results_minus);
        ImageButton btnMaxResultsPlus = bottomSheetView.findViewById(R.id.max_results_plus);

        TextView tvThreadsValue = bottomSheetView.findViewById(R.id.threads_value);
        ImageButton btnThreadsMinus = bottomSheetView.findViewById(R.id.threads_minus);
        ImageButton btnThreadsPlus = bottomSheetView.findViewById(R.id.threads_plus);

        Spinner spinnerDelegate = bottomSheetView.findViewById(R.id.spinner_delegate);
        Spinner spinnerModel = bottomSheetView.findViewById(R.id.spinner_model);

        // Atribui os valores atuais aos controles
        tvInferenceTimeVal.setText(lastInferenceTime + " ms");
        tvThresholdValue.setText(String.format("%.2f", objectDetectorHelper.getThreshold()));
        tvMaxResultsValue.setText(String.valueOf(objectDetectorHelper.getMaxResults()));
        tvThreadsValue.setText(String.valueOf(objectDetectorHelper.getNumThreads()));
        spinnerDelegate.setSelection(objectDetectorHelper.getCurrentDelegate());
        spinnerModel.setSelection(objectDetectorHelper.getCurrentModel());

        // Botões para ajustar o Threshold (de 5% em 5%)
        btnThresholdMinus.setOnClickListener(v -> {
            float val = Math.max(0.05f, objectDetectorHelper.getThreshold() - 0.05f);
            objectDetectorHelper.setThreshold(val);
            objectDetectorHelper.setupObjectDetector();
            tvThresholdValue.setText(String.format("%.2f", val));
        });
        btnThresholdPlus.setOnClickListener(v -> {
            float val = Math.min(1.0f, objectDetectorHelper.getThreshold() + 0.05f);
            objectDetectorHelper.setThreshold(val);
            objectDetectorHelper.setupObjectDetector();
            tvThresholdValue.setText(String.format("%.2f", val));
        });

        // Botões para ajustar o Max Results
        btnMaxResultsMinus.setOnClickListener(v -> {
            int val = Math.max(1, objectDetectorHelper.getMaxResults() - 1);
            objectDetectorHelper.setMaxResults(val);
            objectDetectorHelper.setupObjectDetector();
            tvMaxResultsValue.setText(String.valueOf(val));
        });
        btnMaxResultsPlus.setOnClickListener(v -> {
            int val = Math.min(10, objectDetectorHelper.getMaxResults() + 1);
            objectDetectorHelper.setMaxResults(val);
            objectDetectorHelper.setupObjectDetector();
            tvMaxResultsValue.setText(String.valueOf(val));
        });

        // Botões para ajustar o Número de Threads
        btnThreadsMinus.setOnClickListener(v -> {
            int val = Math.max(1, objectDetectorHelper.getNumThreads() - 1);
            objectDetectorHelper.setNumThreads(val);
            objectDetectorHelper.setupObjectDetector();
            tvThreadsValue.setText(String.valueOf(val));
        });
        btnThreadsPlus.setOnClickListener(v -> {
            int val = Math.min(8, objectDetectorHelper.getNumThreads() + 1);
            objectDetectorHelper.setNumThreads(val);
            objectDetectorHelper.setupObjectDetector();
            tvThreadsValue.setText(String.valueOf(val));
        });

        // Seleção do Delegate (CPU, GPU, NNAPI)
        spinnerDelegate.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (objectDetectorHelper.getCurrentDelegate() != position) {
                    objectDetectorHelper.setCurrentDelegate(position);
                    objectDetectorHelper.setupObjectDetector();
                }
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Seleção do Modelo de IA
        spinnerModel.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (objectDetectorHelper.getCurrentModel() != position) {
                    objectDetectorHelper.setCurrentModel(position);
                    objectDetectorHelper.setupObjectDetector();
                }
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        bottomSheetDialog.show();
    }

    @Override
    public void onError(String error) {
        runOnUiThread(() -> Toast.makeText(CameraActivity.this, error, Toast.LENGTH_SHORT).show());
    }

    /**
     * Callback chamado pelo ObjectDetectorHelper sempre que um frame é processado pela IA.
     * Atualiza em tempo real as caixas na tela e o tempo de inferência.
     */
    @Override
    public void onResults(List<Detection> results, long inferenceTime, int imageHeight, int imageWidth) {
        latestDetections = (results != null) ? results : new LinkedList<>();
        lastInferenceTime = inferenceTime;
        runOnUiThread(() -> {
            if (overlay != null) {
                overlay.setResults(latestDetections, imageHeight, imageWidth);
                overlay.invalidate();
            }
            if (tvInferenceTimeOverlay != null) {
                tvInferenceTimeOverlay.setText(inferenceTime + " ms");
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cameraExecutor != null) {
            cameraExecutor.shutdown();
        }
    }
}
