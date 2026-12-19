# Integração do núcleo PS2

## Estado
A interface inicial está em `app/src/main/assets/index.html`. Ela permite selecionar um arquivo e apresenta o estado do projeto, mas não executa jogos.

## Trabalho necessário
1. Criar o projeto Android Gradle com Activity e WebView ou interface nativa.
2. Integrar um núcleo PS2 Android nativo compatível (por exemplo, Play!), verificando licença, dependências e versão.
3. Conectar carregamento de mídia, ciclo de vida, superfície de vídeo e áudio por JNI.
4. Mapear controles virtuais para os comandos esperados pelo núcleo.
5. Compilar com Android SDK/NDK e testar em aparelho real.
6. Validar compatibilidade com jogos de propriedade do usuário; Need for Speed: Most Wanted (2005) é um teste-alvo, não uma compatibilidade garantida.

## Limitação atual
Este commit contém apenas a interface web inicial e documentação. Não contém o núcleo de emulação, não gera APK e não permite jogar ainda.
