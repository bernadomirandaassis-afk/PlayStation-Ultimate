# Proteção básica de arquivos

## Estado atual

O scanner lê arquivos em fluxo, calcula SHA-256 e procura a assinatura de teste EICAR. A barreira de importação bloqueia arquivos com EICAR e também bloqueia todos os demais como **não verificados**. Portanto, atualmente nenhum arquivo é liberado para a biblioteca.

## Limites

EICAR é uma assinatura de teste, não uma base de malware real. O scanner não oferece detecção geral de vírus e ainda não valida a estrutura de imagens ISO/CHD nem inspeciona conteúdo compactado. O hash identifica o conteúdo, mas não prova que ele é seguro.

A importação só poderá ser liberada após integrar e testar uma fonte antimalware confiável e um validador dos formatos realmente suportados, com limites contra arquivos malformados e compactados perigosos. Até lá, o bloqueio preventivo é intencional.
