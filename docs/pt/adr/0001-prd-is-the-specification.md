# O PRD é a especificação

> [English](../../adr/0001-prd-is-the-specification.md)


**Estado:** Aceite

## Contexto

O modelo do projeto prevê um `docs/spec.md` separado. O PRD do Riffs já contém os requisitos funcionais, as prioridades, os critérios de conclusão do MVP e as decisões de produto. Duas fontes para os mesmos requisitos acabariam por divergir.

## Decisão

O PRD é a única fonte dos requisitos. `docs/spec.md` aponta para ele. A UX Specification é a única fonte dos ecrãs e fluxos, e `docs/screens-and-lifecycle.md` aponta para ela.

## Alternativas consideradas

- Separar um SRS do PRD: duplica o trabalho para um projeto pessoal de um utilizador.
- Copiar os requisitos para `docs/spec.md`: duas fontes.

## Consequências

Os critérios de aceitação por requisito (linhas "Done when" testáveis) continuam a ser escritos no PRD. O `make docs-check` não valida o conteúdo do PRD, só que `docs/spec.md` existe e que as ligações resolvem.
