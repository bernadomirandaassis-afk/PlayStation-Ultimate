# Registro de correção da compilação Android

## Falha identificada em 22/12/2026

Os testes JVM do scanner/barreira, a política da WebView e a auditoria do manifesto passaram. A etapa de compilação do APK falhou ao resolver a dependência `com.google.code.findbugs:jsr305:3.0.2`, porque o Maven Central respondeu HTTP 429 (Too Many Requests).

## Correção aplicada ao workflow

O workflow agora substitui as chamadas `mavenCentral()` nos arquivos Gradle do projeto upstream pelo espelho HTTPS do Maven Central hospedado pelo Google Storage. A configuração também mantém o espelho disponível para resolução de plugins. O workflow foi atualizado para `actions/setup-java@v5`.

## Validação pendente

A correção precisa ser confirmada por uma nova execução completa do GitHub Actions. Até essa execução terminar com sucesso, não considerar o APK recompilado nem a integração Android validada.
