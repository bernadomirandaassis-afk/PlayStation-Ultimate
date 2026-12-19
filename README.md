# PlayStation Ultimate

Projeto de aplicativo Android com foco inicial em emulação de PlayStation 2.

## Objetivo
Criar uma interface Android para iniciar jogos de PS2 a partir de cópias legais do próprio usuário, com controles virtuais na tela e suporte futuro a controles Bluetooth.

## Estado atual
- Repositório e conexão com GitHub configurados.
- A interface HTML, sozinha, não executa jogos de PlayStation 2.
- O núcleo Play! original já foi compilado em CI como APK de teste; ainda não está integrado à interface PlayStation Ultimate.
- Ainda não existe APK funcional testado.
- Need for Speed: Most Wanted (2005) ainda não foi executado neste aplicativo.

Relatório técnico da integração: [docs/INTEGRACAO-PS2-ETAPA1.md](docs/INTEGRACAO-PS2-ETAPA1.md).

## Próximas etapas
1. Adicionar o projeto Android e organizar os arquivos-fonte.
2. Integrar um núcleo de emulação Android compatível, respeitando a licença do projeto original.
3. Implementar a comunicação entre a interface Android e o núcleo nativo.
4. Compilar o APK com Android SDK/NDK e Gradle.
5. Instalar e testar o emulador e, depois, a compatibilidade do jogo.

## Observação
Este repositório não distribui jogos, imagens ISO ou arquivos BIOS protegidos. O usuário deve utilizar apenas arquivos que tenha direito de usar.


## Compilação automática
O workflow em `.github/workflows/compilar-android.yml` tenta compilar o aplicativo Android do projeto Play! nos servidores do GitHub Actions. O APK só será considerado gerado depois que a execução terminar com sucesso e o artefato for conferido.
