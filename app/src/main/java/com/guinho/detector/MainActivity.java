package com.guinho.detector;

import android.content.Intent;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Tela principal (MainActivity) do aplicativo.
 * Responsável por exibir o menu inicial com os botões para iniciar a detecção e abrir a galeria.
 */
public class MainActivity extends AppCompatActivity {

    // Declaração dos botões da interface principal
    private Button btn_detectar, bnt_galeria;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Habilita o modo de tela cheia edge-to-edge
        EdgeToEdge.enable(this);
        // Define o layout XML associado a esta Activity
        setContentView(R.layout.activity_main);

        // Ajusta as margens da tela considerando as barras do sistema (status bar e navigation bar)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Vinculação dos componentes de botão do XML com o código Java
        btn_detectar = findViewById(R.id.btn_detectar);
        bnt_galeria = findViewById(R.id.bnt_galeria);

        // Configura o clique do botão "detectar objetos"
        btn_detectar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Inicia a CameraActivity para abrir a câmera e iniciar a detecção de objetos em tempo real
                Intent intent = new Intent(MainActivity.this, CameraActivity.class);
                startActivity(intent);
            }
        });

        // Configura o clique do botão "galeria"
        bnt_galeria.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Abre a galeria de imagens do dispositivo para visualizar as fotos salvas
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*");
                try {
                    startActivity(intent);
                } catch (Exception e) {
                    // Fallback caso ACTION_VIEW não seja suportada diretamente
                    Intent pickIntent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
                    startActivity(pickIntent);
                }
            }
        });
    }
}
