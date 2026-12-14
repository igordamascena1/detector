package com.guinho.detector;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import java.util.LinkedList;
import java.util.List;
import org.tensorflow.lite.task.vision.detector.Detection;

/**
 * View customizada (OverlayView) responsável por desenhar sobre a tela a sobreposição
 * visual das caixas delimitadoras (bounding boxes) e os rótulos de confiança dos objetos detectados pela IA.
 */
public class OverlayView extends View {

    // Lista contendo os resultados da detecção atual
    private List<Detection> results = new LinkedList<>();

    // Pincéis para desenhar a caixa, o fundo do texto e o texto
    private Paint boxPaint = new Paint();
    private Paint textBackgroundPaint = new Paint();
    private Paint textPaint = new Paint();

    // Fator de escala para redimensionar as coordenadas do modelo para o tamanho da tela
    private float scaleFactor = 1.0f;
    private Rect bounds = new Rect();
    private static final int BOUNDING_RECT_TEXT_PADDING = 8;

    public OverlayView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        initPaints();
    }

    /**
     * Limpa os desenhos e reinicializa os pincéis.
     */
    public void clear() {
        textPaint.reset();
        textBackgroundPaint.reset();
        boxPaint.reset();
        invalidate();
        initPaints();
    }

    /**
     * Inicializa as cores, estilos e tamanhos dos pincéis de desenho.
     */
    private void initPaints() {
        textBackgroundPaint.setColor(Color.BLACK);
        textBackgroundPaint.setStyle(Paint.Style.FILL);
        textBackgroundPaint.setTextSize(50f);

        textPaint.setColor(Color.WHITE);
        textPaint.setStyle(Paint.Style.FILL);
        textPaint.setTextSize(50f);

        boxPaint.setColor(ContextCompat.getColor(getContext(), R.color.bounding_box_color));
        boxPaint.setStrokeWidth(8f);
        boxPaint.setStyle(Paint.Style.STROKE);
    }

    /**
     * Método de desenho executado pelo Android sempre que a View precisa ser renderizada.
     * Desenha cada caixa delimitadora e seu respectivo rótulo de texto na tela.
     */
    @Override
    public void draw(Canvas canvas) {
        super.draw(canvas);

        for (Detection result : results) {
            RectF boundingBox = result.getBoundingBox();

            float top = boundingBox.top * scaleFactor;
            float bottom = boundingBox.bottom * scaleFactor;
            float left = boundingBox.left * scaleFactor;
            float right = boundingBox.right * scaleFactor;

            // Desenha o retângulo da caixa delimitadora
            RectF drawableRect = new RectF(left, top, right, bottom);
            canvas.drawRect(drawableRect, boxPaint);

            // Monta o texto descritivo (nome do objeto + porcentagem de confiança)
            String drawableText = result.getCategories().get(0).getLabel() + " "
                    + String.format("%.2f", result.getCategories().get(0).getScore());

            textBackgroundPaint.getTextBounds(drawableText, 0, drawableText.length(), bounds);
            int textWidth = bounds.width();
            int textHeight = bounds.height();

            // Desenha o fundo preto para o texto ficar legível
            canvas.drawRect(
                    left,
                    top,
                    left + textWidth + BOUNDING_RECT_TEXT_PADDING,
                    top + textHeight + BOUNDING_RECT_TEXT_PADDING,
                    textBackgroundPaint
            );

            // Desenha o texto do objeto detectado
            canvas.drawText(drawableText, left, top + bounds.height(), textPaint);
        }
    }

    /**
     * Atualiza os resultados da detecção e calcula o fator de escala proporcional ao tamanho da tela.
     */
    public void setResults(List<Detection> detectionResults, int imageHeight, int imageWidth) {
        this.results = (detectionResults != null) ? detectionResults : new LinkedList<Detection>();
        scaleFactor = Math.max(getWidth() * 1.0f / imageWidth, getHeight() * 1.0f / imageHeight);
    }
}
