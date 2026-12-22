# Revisão final do sistema de proteção — 22/12/2026

## Escopo

Revisão somente da camada de proteção já presente no repositório. Nenhuma alteração foi feita no núcleo do emulador, na interface de jogos ou na integração de títulos.

## Resultado da revisão

### 1. Scanner e barreira de importação

- `BasicVirusScanner` lê o arquivo em fluxo, calcula SHA-256 e procura a assinatura de teste EICAR.
- O limite de leitura está definido em 64 GiB.
- Erros de leitura, fluxo ausente, arquivo vazio e arquivos acima do limite não são classificados como limpos.
- `ImportSecurityGate` bloqueia uma detecção EICAR e também bloqueia resultados sem verificação suficiente.
- A decisão `ALLOW` não é emitida pelo gate atual: importações permanecem bloqueadas preventivamente.

**Limitação:** EICAR é uma assinatura de teste. Não há mecanismo antimalware geral, base de assinaturas reais, análise comportamental ou sandbox. SHA-256 identifica o conteúdo, mas não determina se ele é malicioso.

### 2. Proteção da interface WebView

- JavaScript local permanece habilitado para a ponte Android; o acesso a conteúdo, cookies, downloads, rede e conteúdo misto está restringido.
- A política CSP da página restringe scripts e estilos a arquivos locais e bloqueia conexões, objetos e frames.
- A WebView permite somente os recursos locais previstos na lista de permissões.
- A ponte JavaScript expõe somente o método `openNativeLibrary` no código atual.

**Limitação:** `addJavascriptInterface` é uma superfície sensível do WebView e o objeto JavaScript é exposto às páginas carregadas na WebView. A política local reduz a superfície, mas não substitui uma revisão independente da ponte e de todo conteúdo carregado.

### 3. Integridade e anti-adulteração

- O aplicativo calcula o SHA-256 do certificado de assinatura apresentado pelo Android.
- São observados `FLAG_DEBUGGABLE`, `FLAG_TEST_ONLY`, depurador conectado/aguardado e `TracerPid`.
- Falhas de leitura de `TracerPid` são tratadas preventivamente.
- A comparação com o certificado oficial de release ainda não está configurada: `EXPECTED_RELEASE_SIGNER_SHA256` permanece vazio intencionalmente.

**Bloqueio importante:** uma build release não deve ser publicada com o fingerprint vazio. O valor precisa ser obtido do certificado oficial de release e confirmado pelo responsável pela assinatura. Não foi inventado nem substituído por um fingerprint de APK de teste.

## Validação observada

A execução GitHub Actions **51119414411** terminou com sucesso. O job `build-android` concluiu:

- testes JVM do scanner, da barreira e das políticas de integridade;
- teste estático da política WebView;
- auditoria do manifesto Android;
- compilação do APK debug;
- verificações dos recursos, biblioteca nativa e ligação JNI;
- inicialização no emulador Android;
- publicação do artefato APK de teste.

Essa execução comprova que os passos automatizados listados passaram naquela revisão. Não comprova proteção antimalware geral, resistência contra todas as formas de adulteração, nem prontidão de uma build release assinada.

## Pendências antes de declarar a proteção concluída

1. Integrar um mecanismo antimalware real, com origem e atualização autenticadas, política de privacidade e testes de cobertura documentados.
2. Validar a estrutura dos formatos de imagem de disco aceitos antes de permitir importação.
3. Manter importações bloqueadas até que essas validações existam e sejam testadas.
4. Configurar e revisar o fingerprint SHA-256 do certificado oficial de release em ambiente protegido.
5. Revisar a ponte WebView e executar testes específicos em builds release e em dispositivos Android.
6. Fazer revisão humana deste relatório e das alterações antes de qualquer merge.

## Conclusão

A camada atual tem controles preventivos e testes automatizados úteis, mas **não deve ser anunciada como antivírus completo nem como proteção anti-hack completa**. A compilação debug passou; as pendências acima continuam abertas. Nenhuma importação deve ser liberada por causa de um resultado EICAR ausente.
