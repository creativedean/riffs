# A direção visual é cor de palco, movimento calmo

> [English](../../adr/0009-visual-direction.md)


**Estado:** Aceite

## Contexto

O brief de design fixava uma direção calma, quente e tátil, construída sobre uma paleta índigo, a fonte do sistema e componentes Material 3. O trabalho de design explorou depois uma linguagem diferente: roxo neon sobre preto, Space Grotesk, um conjunto de ícones próprio, raio de 6 dp, movimento de 180 ms e ecrãs inteiros roxos para o detalhe e as confirmações. O responsável escolheu a segunda direção.

Três forças limitam a escolha. Os princípios e as anti-referências do [`PRODUCT.pt.md`](../../../PRODUCT.pt.md) não mudam: a aplicação tem de continuar simples e não pode parecer um feed social ou um rastreador gamificado. A paleta tem de passar o WCAG 2.2 AA nos pares medidos. O tipo de letra tem de funcionar sem rede, porque a aplicação promete funcionar sem ligação. Reverter a direção mais tarde toca em todos os ecrãs e em todos os tokens.

## Decisão

A linguagem visual é a do [`design-brief.md`](../design-brief.md): cor de palco com movimento calmo. O roxo `#9146FF` carrega a ação e os ecrãs de palco; o layout, a tipografia e o movimento ficam quietos.

A paleta, a tipografia, o espaçamento, o raio, a elevação, o movimento, os ícones e os ecrãs de palco estão definidos no brief de design. O tema segue o sistema por omissão. A Space Grotesk é embutida na aplicação ao abrigo da SIL Open Font License 1.1, com o respetivo aviso. O conjunto de ícones é o do Riffs; Material Symbols não é uma dependência.

Os princípios e as anti-referências do produto continuam a ser o teste de cada ecrã.

## Alternativas consideradas

- **Manter a direção calma e índigo documentada, com o neon como acento:** contradiz os ecrãs escolhidos, em que o detalhe é um palco roxo inteiro; um acento não sustenta um ecrã.
- **Uma direção mais alta, com energia de concerto no movimento e na tipografia:** reabre as anti-referências e o princípio do movimento calmo, e desvia a atenção da data.
- **Deixar a direção em aberto até à implementação:** os documentos continuariam a descrever uma direção que o design já não segue, e cada implementador escolheria de forma diferente.

## Consequências

- O brief de design é reescrito; a paleta antiga e a regra da fonte do sistema desaparecem.
- O contraste é medido de novo: branco sobre a primária é 4,64:1, o par mais apertado do sistema, e o roxo não pode ser clareado sem nova medição.
- A fonte é embutida, e o aviso da licença acompanha-a.
- O conjunto de ícones e os ecrãs de palco passam a componentes documentados, não a decisões do ficheiro de design.
- Uma mudança futura à paleta ou ao tipo de letra é um ADR novo, não um ajuste.
- Os princípios e as anti-referências do produto continuam em vigor; a cor pode ser forte, o produto não.
