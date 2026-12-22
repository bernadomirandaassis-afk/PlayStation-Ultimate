# Scanner de segurança do PlayStation Ultimate

## Estado implementado

O scanner atual (`security/BasicVirusScanner.java`) faz uma leitura em fluxo do arquivo selecionado, calcula SHA-256 e procura a assinatura de teste EICAR. Ele limita a leitura a 64 GiB e retorna estados distintos para arquivo aprovado pelas verificações atuais, ameaça de teste detectada, erro de leitura e arquivo acima do limite.

A barreira `ImportSecurityGate` bloqueia ameaças detectadas, erros e também arquivos que não contenham EICAR. Mesmo quando o scanner retorna `CLEAN`, a importação permanece bloqueada (`BLOCK_UNVERIFIED`), porque ainda não existe antimalware geral nem validador de estrutura dos formatos de disco.

## Limite importante

A assinatura EICAR é um arquivo de teste, não uma base de malware real. Portanto, o resultado `CLEAN` significa somente que as verificações atualmente implementadas passaram. Não significa que o arquivo esteja livre de vírus. O scanner ainda não possui:
- base de assinaturas reais de malware, autenticada e atualizável;
- análise de conteúdo de arquivos compactados;
- análise comportamental ou sandbox;
- reputação de arquivos consultada em serviço externo;
- cobertura comprovada contra famílias de malware.

O SHA-256 identifica o conteúdo analisado, mas sozinho não determina se um arquivo é malicioso.

## Estado atual da importação

**Todas as importações estão bloqueadas preventivamente.** A decisão `ALLOW` não é emitida pelo gate atual. Isso evita tratar a ausência da assinatura EICAR como prova de segurança.

## Próximas etapas para ampliar a proteção

1. Definir uma fonte confiável de inteligência de ameaças e um formato de atualização autenticado. Não aceitar listas de assinaturas sem validar sua origem e integridade.
2. Definir política de privacidade antes de qualquer consulta externa. Imagens de jogos, BIOS e arquivos pessoais não devem ser enviados automaticamente a terceiros.
3. Adicionar inspeção segura de formatos compactados, com limites de quantidade de entradas, tamanho expandido, profundidade e tempo de análise para reduzir risco de arquivos-bomba.
4. Manter a regra de bloqueio preventivo quando a análise falhar, exceder limites ou usar formato não suportado.
5. Criar testes para cada nova assinatura, formato e limite; executar a compilação Android e os testes de regressão após cada alteração.
6. Só declarar o scanner ampliado quando a cobertura implementada e os limites estiverem documentados e os testes correspondentes passarem.

## Critério para o status “concluído”

O scanner não deve ser anunciado como antivírus completo. O status deve informar exatamente quais formatos e fontes de detecção estão ativos, quando a base foi atualizada e quais tipos de análise não estão disponíveis.
