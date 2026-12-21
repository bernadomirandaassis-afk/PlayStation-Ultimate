# Segurança do PlayStation Ultimate — etapa inicial

## Ordem definida
1. Antivírus e verificação de arquivos.
2. Proteção do aplicativo e dos dados.
3. Defesa contra adulteração e acesso não autorizado.
4. Auditoria completa de erros, seguida de testes funcionais do núcleo PS2.

## O que foi implementado nesta etapa
- O verificador básico existente continua examinando arquivos importados e bloqueia a assinatura de teste EICAR ou uma leitura que falhe.
- A interface WebView recebe configurações de segurança: bloqueio de conteúdo externo e misto, acesso a conteúdo desativado, cookies desativados, navegação restrita à página local empacotada, downloads bloqueados e Safe Browsing quando suportado.
- O manifesto Android desativa backup automático do aplicativo e tráfego HTTP sem TLS; a página local usa uma Content Security Policy que bloqueia conexões, objetos e formulários externos.
- A auditoria registra sinais do pacote Android, como presença de assinatura, compilação depurável e depurador conectado.

## Limites importantes
- A assinatura do APK é verificada pelo Android durante instalação/atualização; a verificação de presença em tempo de execução não é um mecanismo de pinagem de certificado nem prova que o app está livre de adulteração.
- A detecção de EICAR é somente uma assinatura de teste. Não é um antivírus geral, não analisa comportamento e não detecta todas as ameaças.
- Não existe proteção anti-hack infalível. Root, hooking, instrumentação e repacotamento exigem uma estratégia adicional e testes específicos; sinais isolados podem gerar falsos positivos.
- A versão de depuração usada nos testes pode reportar que é depurável. Isso é esperado no APK de teste e deve ser tratado na configuração de lançamento, não como prova de ataque.
- Nenhuma funcionalidade desta etapa garante proteção total.

## Política de integridade de lançamento adicionada
- Antes de abrir a biblioteca nativa, o launcher bloqueia se o Android não conseguir confirmar um certificado de assinatura.
- Em builds de lançamento (não depuráveis), também exige correspondência exata com o SHA-256 do certificado oficial.
- O valor esperado permanece intencionalmente vazio até a chave/certificado oficial de lançamento ser definido. Portanto, builds de lançamento ficam bloqueados até essa configuração; APKs de teste depuráveis continuam utilizáveis.
- O SHA-256 precisa ser obtido do certificado real de lançamento e configurado por processo seguro. Não se deve copiar o fingerprint do APK debug nem inventar um valor.

## Próximas tarefas
- Integrar a auditoria e o endurecimento ao fluxo de build.
- Criar testes automatizados para navegação WebView, bloqueio de downloads, importação de arquivos e eventos de auditoria.
- Separar configuração de depuração e lançamento; assinar builds de lançamento com chave protegida fora do repositório.
- Avaliar verificações de integridade e detecção de instrumentação com política de resposta proporcional, evitando bloquear usuários por falsos positivos.
- Só então executar a checagem completa do projeto: compilação, análise estática, testes unitários, testes Android, inicialização do núcleo, vídeo/áudio/controles e testes com imagens de jogos legais do usuário.
