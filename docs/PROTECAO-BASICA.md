# Proteção básica de arquivos

O PlayStation Ultimate possui uma primeira camada de verificação aplicada aos arquivos encontrados nas pastas de jogos.

## O que faz nesta etapa

- Lê os arquivos em fluxo, sem carregar uma ISO inteira na memória.
- Procura a assinatura de teste EICAR, usada para validar a detecção de antivírus.
- Não adiciona à biblioteca um arquivo que contenha essa assinatura.
- Se não conseguir ler/verificar um arquivo, não o adiciona à biblioteca nessa varredura.

## Limitações importantes

Esta é uma proteção inicial, não um antivírus completo. A detecção EICAR confirma que o mecanismo de leitura e bloqueio está conectado, mas não significa que ele reconheça vírus reais desconhecidos ou todas as ameaças. Arquivos de jogos também não são executados pelo scanner.

A próxima etapa é compilar e testar no Android virtual, incluindo um arquivo EICAR de teste e um arquivo comum. Só depois dos testes a proteção será considerada validada.
