# Minimal Cam

Câmera Android minimalista feita em Kotlin e Jetpack Compose: interface escura, sem anúncios, sem rede e sem rastreamento. Salva fotos e vídeos direto na galeria do sistema, na pasta `MinimalCam`.

## Recursos

- **Foto e vídeo** com troca por gesto: arraste na vertical para alternar entre câmera frontal e traseira; na horizontal, para alternar entre foto e vídeo.
- **Lentes reais do aparelho**: traseira, frontal e ultrawide (detectada automaticamente pela abertura da lente). O que o aparelho não suporta não aparece.
- **Resoluções reais** por lente, lidas da câmera: foto em Full (proporção da tela), 9:16, 3:4 e 1:1; vídeo em 9:16 e 3:4.
- **Controles de captura**: flash (traseiro ou flash de tela na frontal), temporizador de 3, 5 ou 10 s, exposição manual vertical, zoom por pinça, grade (desligada, 3×3, 4×4 e áurea) e foco/medição ao tocar no visor.
- **Modo noturno e HDR automático** quando a câmera do aparelho oferece suporte.
- **Foto durante o vídeo** quando a combinação de câmeras do aparelho permite; o botão some quando não é possível.
- **Qualidade JPEG** em 100%, 95%, 90% ou 85% e gravação em 1080p, 720p ou outras qualidades suportadas pelo aparelho, com 60 fps quando disponível para a resolução escolhida.
- **Galeria integrada** com grade, visualizador com zoom 1×–5× e duplo toque 1×↔2,5×, filmstrip de miniaturas, seleção múltipla, compartilhar, apagar e abrir vídeos no player externo do sistema.
- **Tela sempre em retrato**: ao girar o aparelho, apenas os ícones da câmera acompanham a gravidade.

## Privacidade e permissões

- Não usa internet, localização, analytics nem backup em nuvem.
- **Câmera**: pedida ao abrir o app.
- **Microfone**: pedida apenas ao entrar em modo vídeo; se negada, o vídeo é gravado sem áudio.
- **Fotos e vídeos**: pedida ao abrir a galeria para mostrar mídias antigas da pasta `MinimalCam`. Sem a permissão, só aparece o que o próprio app criou; o acesso parcial do Android 14 é aceito.

As mídias são gravadas com `MediaStore` em `Pictures/MinimalCam` e `Movies/MinimalCam`.

## Requisitos

- Android 10 ou superior (`minSdk 29`)
- JDK 17
- Android SDK com API 37 (`compileSdk 37`, `buildToolsVersion 37.0.0`)
- Windows, macOS ou Linux com o Gradle Wrapper incluído no projeto

## Como compilar e testar

No Windows (PowerShell):

```powershell
# Verificação completa: compilação, lint, ktlint e testes unitários
.\gradlew.bat check

# Testes instrumentados de UI (precisa de um aparelho ou emulador conectado)
.\gradlew.bat connectedDebugAndroidTest

# APK de desenvolvimento
.\gradlew.bat assembleDebug
```

No macOS ou Linux, use `./gradlew` no lugar de `.\gradlew.bat`.

Para instalar o APK de desenvolvimento em um aparelho conectado:

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

## Build de release

O build de release usa `keystore.properties` e o arquivo de chave indicado nele. Os dois ficam fora do Git (veja `.gitignore`) e precisam existir localmente:

```properties
storeFile=keystore/minimal-cam.jks
storePassword=...
keyAlias=...
keyPassword=...
```

```powershell
.\gradlew.bat bundleRelease assembleRelease
```

Saídas:

- `app/build/outputs/apk/release/app-release.apk`
- `app/build/outputs/bundle/release/app-release.aab`

Sem `keystore.properties`, o Gradle gera um build de release não assinado.

## Estrutura do projeto

```text
app/src/main/java/com/laion/minimalcam/
├── CameraViewModel.kt      Estado da câmera, bind do CameraX, captura, vídeo e ajustes
├── CameraSettings.kt       Modelo de ajustes, tamanhos reais e persistência
├── CaptureQuality.kt       Construção do ImageCapture com o tamanho/proporção escolhidos
├── CameraSounds.kt         Sons de captura e início de vídeo
├── FrontPhotoMirror.kt     Espelhamento da foto frontal via EXIF
├── Gallery*.kt             Consulta ao MediaStore e ações da galeria
├── MainActivity.kt         Permissão de câmera e entrada do Compose
└── ui/                     Telas e componentes Compose (câmera, ajustes, galeria, tema)
app/src/test/               Testes unitários (tamanhos, gestos, fps, permissões etc.)
app/src/androidTest/        Testes de UI com Compose
```

## Compatibilidade

O app foi desenvolvido e testado em um Galaxy A57 (SM-A576B). Recursos dependem do que cada câmera expõe via Camera2/CameraX: lentes, resoluções, HDR, modo noturno, Ultra HDR, estabilização, 60 fps e foto durante vídeo só aparecem quando detectados. Em outros aparelhos, o comportamento da qualidade de imagem e de alguns modos pode variar conforme o fabricante.

## Créditos e licenças

- Fonte **Archivo** — SIL Open Font License 1.1 (`licenses/Archivo-OFL.txt`).
- Sons de captura do AOSP (`camera_click.ogg` e `video_record.ogg`) — Apache License 2.0 (detalhes em `THIRD_PARTY_NOTICES.md`).
- Ícone da câmera baseado no SVG `photo-camera-svgrepo-com.svg` do SVG Repo.
- Bibliotecas: AndroidX, Jetpack Compose, CameraX, Coil e ExifInterface.

## Licença

O código deste projeto está sob a licença MIT (`LICENSE`). Os componentes de terceiros mantêm as licenças indicadas acima.
