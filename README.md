# Detector de Objetos com Inteligência Artificial

## Descrição do projeto

Aplicativo Android desenvolvido em Java para detecção de objetos em tempo real, utilizando a câmera do dispositivo, CameraX e TensorFlow Lite. O processamento da inteligência artificial é realizado localmente, sem necessidade de conexão com a internet durante a detecção.

## Integrantes

- Ígor Damascena de Amorim
- Higor Nascimento Azevedo
- Deivison Corrêa Lima

## Informações acadêmicas

- Instituição: Universidade Federal de Rondônia (UNIR)
- Curso: Ciência da Computação
- Campus: Porto Velho
- Disciplina: Programação para Dispositivos Móveis
- Professor: Lucas Marques da Cunha

## Funcionalidades

- Detecção de objetos em tempo real.
- Identificação visual dos objetos e apresentação do nível de confiança.
- Captura de fotos com os objetos identificados.
- Visualização das fotos na galeria do dispositivo.
- Seleção entre quatro modelos de inteligência artificial.
- Ajuste do nível mínimo de confiança.
- Configuração da quantidade máxima de objetos detectados.
- Configuração do número de threads de processamento.
- Seleção entre CPU, GPU e NNAPI, conforme a compatibilidade do dispositivo.

## Modelos de inteligência artificial

- MobileNet V1
- EfficientDet Lite0
- EfficientDet Lite1
- EfficientDet Lite2

## Tecnologias utilizadas

- Java
- XML
- Android Studio
- TensorFlow Lite
- CameraX
- Gradle

## Requisitos para instalação

- Android Studio.
- JDK 17.
- Android SDK 34.
- Dispositivo com Android 7.0 ou superior.
- Câmera disponível no dispositivo.
- Conexão com a internet para o download inicial das dependências do projeto.

## Instalação e execução

1. Baixe ou clone o repositório.
2. Abra a pasta do projeto no Android Studio.
3. Aguarde a sincronização do Gradle e o download das dependências.
4. Ative as opções de desenvolvedor e a depuração USB no celular.
5. Conecte o dispositivo ao computador utilizando um cabo USB.
6. Selecione o dispositivo no Android Studio.
7. Clique no botão Run para compilar e instalar o aplicativo.
8. Abra o aplicativo e autorize o acesso à câmera.
9. Selecione a opção de detectar objetos para iniciar a utilização.

## Compatibilidade e limitações

O aplicativo foi testado em um Samsung Galaxy A07, no qual a aceleração por GPU apresentou incompatibilidade.

Nem todas as funcionalidades podem estar disponíveis em todos os dispositivos, pois a compatibilidade depende das características de hardware e software de cada aparelho.

Recomenda-se utilizar o processamento por CPU nos dispositivos que não possuem suporte à aceleração por GPU.

## Estrutura do projeto

- `app/src/main/java/`: código-fonte do aplicativo.
- `app/src/main/res/`: interfaces, imagens e demais recursos visuais.
- `app/src/main/assets/`: arquivos dos quatro modelos de inteligência artificial no formato TFLite.
- `app/src/main/AndroidManifest.xml`: configurações e permissões do aplicativo.
- `gradle/`: arquivos de configuração do Gradle.

## Recursos do projeto

O repositório disponibiliza o código-fonte, os modelos de inteligência artificial, as interfaces gráficas e os arquivos de configuração necessários para a instalação e execução do aplicativo.

## Finalidade acadêmica

Este projeto foi desenvolvido como atividade acadêmica da disciplina de Programação para Dispositivos Móveis, do curso de Ciência da Computação da Universidade Federal de Rondônia (UNIR), ministrada pelo professor Lucas Marques da Cunha.

O desenvolvimento do aplicativo aplica os conhecimentos adquiridos na disciplina, integrando recursos do sistema Android com tecnologias de inteligência artificial para detecção de objetos em tempo real.