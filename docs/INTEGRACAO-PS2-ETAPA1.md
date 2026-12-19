# Integração Android do núcleo Play! — etapa 1

## Resultado confirmado no CI

No run **50540937114**, o GitHub Actions concluiu com sucesso a compilação Android e publicou o artefato `Play-emulador-Android-debug` (20.832.350 bytes).

As verificações registradas nos logs confirmam que o APK contém:
- `libPlay.so` para ARM64, ARMv7, x86 e x86_64;
- classes Android compiladas em DEX;
- a interface `assets/ultimate.html`.

O workflow também cria uma `UltimateLauncherActivity` que carrega a interface e oferece a ponte JavaScript `AndroidBridge.openNativeLibrary()`, que abre a `MainActivity` original do Play!. O botão “Adicionar jogo” no HTML chama essa ponte quando executado dentro do WebView.

## O que isso comprova — e o que ainda não comprova

**Comprovado:** compilação do APK, empacotamento da biblioteca nativa e da interface, e presença dos componentes Android do Play! no pacote.

**Ainda não comprovado:** instalação e abertura no aparelho do usuário, acionamento real do botão no WebView, inicialização bem-sucedida do núcleo JNI em dispositivo, carregamento de imagem de jogo e execução estável de um jogo. As verificações de CI são estáticas/estruturais; não substituem teste em aparelho.

## Componentes upstream preservados

- `MainActivity.java`: Activity Android principal do Play! e entrada para a biblioteca.
- `EmulatorActivity.java`: tela de emulação e superfície gráfica.
- `NativeInterop.java`: ponte JNI que carrega `libPlay`.
- `VirtualPadView.java`, `VirtualPadButton.java` e `VirtualPadStick.java`: controles virtuais.
- `build_android/build.gradle`: configuração de compilação Android e CMake.

## Próximas tarefas — somente motor PS2

1. Fazer a nova compilação executar também a verificação estática da ligação entre botão Ultimate, launcher, Activities e JNI.
2. Instalar o APK de teste em um aparelho Android compatível.
3. Confirmar que o botão abre a biblioteca nativa e que o núcleo inicializa sem falhas.
4. Testar seleção e carregamento de um jogo de propriedade do usuário, além de vídeo, áudio e controles.
5. Corrigir problemas encontrados e repetir os testes.

## Situação atual

- [x] Inspecionar o app Android e a ponte JNI upstream.
- [x] Compilar o APK com a interface Ultimate e o núcleo nativo Play!.
- [x] Verificar a presença de bibliotecas nativas para quatro arquiteturas.
- [x] Implementar a ponte do botão Ultimate para a MainActivity original.
- [ ] Confirmar a verificação estática de ligação no CI mais recente.
- [ ] Testar a instalação e execução em aparelho Android real.
- [ ] Confirmar carregamento e execução estável de jogo.

O Need for Speed: Most Wanted (2005) continua fora desta etapa e só será tratado quando o usuário autorizar. O repositório não distribui ISOs, BIOS ou arquivos comerciais.
