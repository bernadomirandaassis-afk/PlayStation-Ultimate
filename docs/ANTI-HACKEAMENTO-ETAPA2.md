# Anti-hackeamento — estado da proteção de execução

## Implementado nesta etapa

- Auditoria do certificado de assinatura que o Android informa para o pacote instalado.
- Registro do SHA-256 do primeiro certificado apresentado, para permitir comparar com a impressão digital oficial quando a chave permanente de lançamento estiver definida.
- Sinais de depuração: FLAG_DEBUGGABLE, depurador conectado/aguardado e TracerPid do processo.
- Auditoria retorna um relatório estruturado com falha crítica de ausência de assinatura e indicadores de depuração.
- A interface continua com as restrições da WebView já existentes.

## Limites importantes

- O Android já exige uma assinatura compatível para instalar/atualizar um pacote com o mesmo identificador. A presença de um certificado não prova, sozinha, que ele é o certificado oficial do projeto.
- A impressão digital registrada ainda NÃO é comparada com uma impressão digital oficial fixa. Isso só deve ser ativado depois de definir e proteger a chave de assinatura permanente de release. Não fixar o certificado temporário de um APK debug/CI.
- FLAG_DEBUGGABLE, debugger e TracerPid são sinais, não prova definitiva de invasão; podem gerar falsos positivos e podem ser contornados.
- Esta camada não detecta todo root, hooking, modificação em memória ou malware e não substitui testes de segurança independentes.
- O APK debug de CI é depurável por definição; esse aviso é esperado durante desenvolvimento.

## Próximos passos

1. Definir a chave de assinatura release permanente em ambiente protegido.
2. Obter e revisar a impressão digital SHA-256 do certificado release.
3. Adicionar comparação com a impressão digital aprovada e política de bloqueio para release.
4. Testar builds debug e release separadamente em dispositivo/emulador.
