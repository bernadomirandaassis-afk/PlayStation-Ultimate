# Integração Android do núcleo Play! — etapa 1

## Resultado da inspeção técnica

A compilação do workflow `Compilar emulador Play! para Android` terminou com sucesso no run 8. O artefato `Play-emulador-Android-debug` foi publicado (20.830.188 bytes). Isso confirma que o projeto original do Play! compila no ambiente do GitHub Actions; não confirma integração com a interface PlayStation Ultimate nem compatibilidade de jogos.

## Componentes reais encontrados no Play!

O projeto upstream já contém:
- `Source/ui_android/java/com/virtualapplications/play/MainActivity.java`: biblioteca/tela inicial e indexação dos jogos.
- `EmulatorActivity.java`: tela de execução e superfície de vídeo.
- `NativeInterop.java`: ponte JNI para a biblioteca nativa `libPlay`.
- `VirtualPadView.java`, `VirtualPadButton.java` e `VirtualPadStick.java`: controles virtuais.
- `build_android/build.gradle`: configuração Android que compila os fontes Java e o núcleo C/C++ via CMake.

## Decisão de integração

Não criar uma segunda implementação JNI nem copiar somente a biblioteca `libPlay`: o núcleo depende da camada Android do próprio Play!, dos recursos, assets, configurações e do ciclo de vida das Activities. A integração mais segura é partir do aplicativo Android upstream como base nativa e adaptar a identidade/tela inicial do PlayStation Ultimate sem quebrar `MainActivity`, `EmulatorActivity` e `NativeInterop`.

## Próximas tarefas de código

1. Incorporar o projeto Android upstream de forma reproduzível no workflow, fixando uma revisão conhecida.
2. Adicionar a tela inicial PlayStation Ultimate como Activity Android/WebView e manter a biblioteca/emulação do Play! como destino nativo.
3. Implementar a ponte do botão “Adicionar jogo” para o seletor Android de documentos e entregar a URI ao fluxo de carregamento já suportado pelo Play!.
4. Ajustar nome, ícone, tema e permissões; manter os avisos de que a interface não substitui o núcleo.
5. Compilar o APK personalizado e testar abertura da tela, seleção de ISO e inicialização de um jogo legalmente obtido.

## Situação

- [x] Inspecionar o app Android e a ponte JNI upstream.
- [x] Confirmar compilação upstream no CI.
- [ ] Criar Activity inicial personalizada.
- [ ] Conectar seleção de arquivo à biblioteca do Play!.
- [ ] Gerar APK personalizado.
- [ ] Testar em aparelho Android real.

O jogo Need for Speed: Most Wanted (2005) continua sendo um alvo de teste, não uma compatibilidade confirmada. O repositório não distribui ISO, BIOS ou arquivos comerciais.
