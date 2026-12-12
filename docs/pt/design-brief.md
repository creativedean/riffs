# Brief de design

> [English](../design-brief.md)


## 1. Caráter

**Cor de palco, movimento calmo.** O Riffs é um caderno de música pessoal iluminado como um pequeno palco: o roxo é forte, o layout e o movimento são quietos. A interface fica aberta sem ruído e responde de relance a uma pergunta: **o que volta a seguir?**

As anti-referências do [`PRODUCT.pt.md`](../../PRODUCT.pt.md) aplicam-se: não deve parecer um feed social, um rastreador de hábitos gamificado ou uma cópia de uma aplicação de streaming.

## 2. Princípios

1. **O tempo é o herói.** A próxima data é o elemento mais legível a seguir ao título.
2. **Uma ação principal por ecrã.** Criar, adiar ou concluir; nunca três botões iguais. No Android fica ao alcance do polegar: um FAB na lista e no calendário, uma barra de ações fixa no detalhe e no formulário.
3. **Movimento calmo.** Transições curtas e funcionais; sem confetti, sequências ou loops de celebração.
4. **Conteúdo primeiro.** A aplicação funciona sem capa, metadados ou rede.
5. **Acessível por omissão.** Contraste, alvos de toque, escala de texto e leitores de ecrã fazem parte do componente, não são um extra.

## 3. Tokens

**Cor.** Paleta fixa com tema claro, escuro e do sistema. A aplicação segue o tema do sistema por omissão (`theme = system`); claro e escuro são ambos de primeira classe. Sem cor dinâmica no MVP; a paleta é a mesma em todos os dispositivos.

| Token | Claro | Escuro | Uso |
|---|---|---|---|
| `primary` | `#9146FF` | `#9146FF` | Ação principal, estado selecionado, ecrãs de palco |
| `onPrimary` | `#FFFFFF` | `#FFFFFF` | Texto e ícones sobre a primária |
| `primaryPressed` | `#772CE8` | `#772CE8` | Primária premida |
| `accentText` | `#772CE8` | `#A970FF` | Texto e ícones de acento, navegação ativa |
| `background` | `#FFFFFF` | `#0E0E10` | Fundo da aplicação |
| `surface` | `#EFEFF1` | `#1F1F23` | Cartões, estados vazios, campos |
| `surfacePressed` | `#E5E5E8` | `#2A2A30` | Cartão premido |
| `onSurface` | `#0E0E10` | `#FFFFFF` | Texto principal |
| `onSurfaceMuted` | `#53535F` | `#ADADB8` | Texto secundário, metadados |
| `outline` | `#DEDEE3` | `#2F2F35` | Divisórias, limites dos blocos |
| `controlOutline` | `#8E8E99` | `#6F6F7A` | Contorno de campos e botões com linha |
| `error` | `#C4000B` | `#FF8280` | Erros, texto destrutivo |
| `focus` | `#0E0E10` | `#FFFFFF` | Anel de foco |
| `disabled` | `#8E8E99` | `#6F6F7A` | Texto e ícones desativados |
| `ink` | `#0E0E10` | `#0E0E10` | Blocos e botões principais nos ecrãs de palco |
| `snackbarSurface` | `#0E0E10` | `#EFEFF1` | Fundo da snackbar |
| `onSnackbar` | `#FFFFFF` | `#0E0E10` | Texto da snackbar |

O calendário (P1) acrescenta quatro níveis de densidade. No calendário são decorativos; a contagem é sempre escrita na célula:

| Token | Claro | Escuro | Texto sobre ele |
|---|---|---|---|
| `calendarLevel1` | `#E6DAFF` | `#34285A` | `#0E0E10` / `#FFFFFF` |
| `calendarLevel2` | `#CBB0FF` | `#5A3AA6` | `#0E0E10` / `#FFFFFF` |
| `calendarLevel3` | `#A272FF` | `#7A3FDB` | `#0E0E10` / `#FFFFFF` |
| `calendarLevel4` | `#772CE8` | `#9146FF` | `#FFFFFF` / `#FFFFFF` |

Branco sobre `primary` mede **4,64:1**: o par mais apertado do sistema. Não clarear o roxo sem voltar a medir.

**Tipografia.** Space Grotesk, pesos 400, 500 e 700, embutida na aplicação ao abrigo da SIL Open Font License 1.1. Nenhum outro tipo de letra.

| Token | Tamanho / linha | Peso | Uso |
|---|---|---|---|
| `display` | 32 / 35 | 700 | Título do detalhe |
| `title` | 28 / 32 | 700 | Título dos ecrãs de palco |
| `headline` | 22 / 28 | 700 | Cabeçalho de ecrã |
| `heading` | 18 / 23 | 700 | Título de secção e de estado vazio |
| `metric` | 36 / 36 | 700 | A data no carimbo do detalhe |
| `body` | 17 / 24 | 400 | Texto de leitura, perguntas |
| `bodySmall` | 15 / 22 | 400 | Texto de apoio |
| `label` | 13 / 20 | 700 | Botões, títulos de cartão, tags; maiúsculas, +0,09em |
| `caption` | 12 / 16 | 700 | Dias da semana, kickers, contadores; maiúsculas, +0,06em |

Rótulos, botões, títulos de cartão e cabeçalhos de secção vão em maiúsculas com espaçamento entre letras. O texto de leitura vai em caixa de frase. Nunca um parágrafo em maiúsculas.

**Espaçamento.** 4, 8, 12, 16, 20, 24, 32 dp. Margem de ecrã 20 dp; intervalo entre itens da lista 8 dp; intervalo entre secções 20 dp; barra de topo 56 dp; botão principal 56 dp; alvo de toque mínimo 48 dp; 8 dp entre alvos adjacentes, como um botão principal e um secundário.

**Raio.** 6 dp em cartões, botões, campos, tags e células do calendário. Círculo completo apenas nos pontos de rádio e de estado.

**Elevação.** 0 em todo o lado. A separação vem da cor do bloco e de um contorno de 1 dp; não há sombras. As sobreposições são ecrã inteiro, não folhas flutuantes.

**Movimento.** 180 ms ease-out à entrada e à saída (subida de 8 dp e desvanecimento). O esqueleto de carregamento pulsa a 1,2 s. O recolher do FAB e o regresso de um deslize largado também levam 180 ms. Respeitar a preferência de movimento reduzido do sistema: sem subida, sem pulso e sem transição.

## 4. Componentes

- **CMP-001 — Cartão de lembrete:** título em maiúsculas, artista ou origem na segunda linha, data na terceira; tag de recorrência e chevron. O artista ou a origem fica a 13/18 em `onSurfaceMuted`; a linha da data é `onSurface` a 15/20, peso 500, para o tempo continuar a ser a linha mais legível a seguir ao título. `surface`, raio 6, altura mínima 68 dp. O cartão do próximo lembrete a voltar, o primeiro que não está em atraso, é o único cartão preenchido: `primary` com texto branco, a linha da data em `body` 17/24 peso 700 seguida do tempo relativo («Hoje, às 14:00 · daqui a 3 h 30»). Um cartão em atraso nunca é preenchido. Deslizar um cartão para a direita conclui-o e para a esquerda adia-o para amanhã, ambos com Anular; é um atalho, nunca o único caminho (CMP-014), e o TalkBack recebe as mesmas duas ações como ações personalizadas.
- **CMP-002 — Data:** dia relativo e hora, por exemplo «Hoje, às 18:00»; o formato exato está em [`ui-copy.md`](./ui-copy.md).
- **CMP-003 — Tag de recorrência:** ícone e texto `caption` em maiúsculas, contornada com `currentColor`, 24 dp de altura; formas curtas `recurrence_chip_weekly` e `recurrence_chip_daily`. Escondida num lembrete pontual.
- **CMP-004 — Botão principal:** um por ecrã, largura total nos formulários; preenchimento `primary`, rótulo branco em maiúsculas, 56 dp de altura, raio 6. Num ecrã de palco o preenchimento é `ink`. Uma ação destrutiva nunca ocupa este lugar (CMP-006).
- **CMP-005 — Botão de texto:** cancelar e ações secundárias; rótulo em maiúsculas na cor `accentText`, altura mínima 48 dp.
- **CMP-006 — Confirmação destrutiva:** sobreposição de ecrã inteiro; título, consequência, o nome do item num bloco `ink`, depois dois botões de 56 dp a 8 dp um do outro. O botão seguro é o preenchido e recebe o primeiro foco (`delete_keep`, `db_delete_keep`, `discard_keep`); o destrutivo é contornado com uma linha de 1,5 dp na cor do rótulo. Eliminar nunca usa `primary` nem é o botão preenchido.
- **CMP-007 — Estado vazio:** bloco `surface`, `heading` em maiúsculas, `bodySmall`, uma ação.
- **CMP-008 — Aviso de permissão:** alerta em linha com ícone, texto e ação; não bloqueia a lista.
- **CMP-009 — Aviso de duplicado:** não bloqueante; abrir o item existente (botão contornado) ou guardar mesmo assim (botão de texto). O Guardar fixo do formulário (CMP-014) continua a ser o único botão preenchido.
- **CMP-010 — Seletor de data e hora:** grelha mensal própria com células de 48 dp, anel de 1,5 dp em hoje e preenchimento `primary` no dia selecionado, mais um campo de hora em 24 horas; hora local, sem seletor de fuso.
- **CMP-011 — Seletor de recorrência:** lista de rádio em ecrã inteiro com não repetir, diário e semanal. Mensal e personalizado ficam escondidos até à P1.
- **CMP-012 — Ecrã de palco:** fundo `primary` a sangrar, texto branco; ícone de 96 dp, `title`, `body` limitado a 30 caracteres por linha, um bloco `ink` para dados técnicos como a data ou o nome do ficheiro, um botão principal `ink` e um botão de texto branco. É o detalhe do lembrete e os ecrãs de confirmação ou explicação.
- **CMP-013 — Grelha mensal do calendário:** cabeçalho com o mês e o ano, controlos de mês anterior e seguinte de 48 dp e «Hoje»; sete colunas, semanas a começar na segunda-feira, células de pelo menos 48 dp que crescem com a escala de texto. Cada célula tem uma faixa superior fixa: uma marca oca de 6 dp à esquerda para uma ocorrência prevista e, à direita, um selo invertido com a contagem de lembretes ativos (raio 6, compacto, 1 ou 2 dígitos). O número do dia fica por baixo da faixa, por isso não se desloca quando o selo não existe; os quatro níveis de densidade são decoração atrás. Hoje recebe um anel interior de 1,5 dp em `onSurface`; o dia selecionado recebe um contorno de 2 dp em `onSurface` com 2 dp de afastamento. Uma nota condicional de uma linha sob a grelha explica a marca, e uma linha de resumo diário fica sob o título do mês. A secção de atrasados reutiliza o CMP-001; um dia vazio usa o CMP-007.
- **CMP-014 — Barra de ações:** barra fixa na base do detalhe e do formulário de criação e edição, acima da margem de gestos, para as ações do ecrã ficarem ao alcance do polegar enquanto o conteúdo desliza. Detalhe: Adiar (contornado) e Concluir (preenchimento `ink` num ecrã de palco), 56 dp, numa grelha 1 : 1,4; o link do conteúdo é uma linha da lista de factos, não um botão. Formulário: o único Guardar preenchido, com um resumo de uma linha do primeiro erro por cima; uma gravação falhada também desliza até ao primeiro campo inválido. A snackbar fica acima da barra e nunca a tapa, e a barra sobe acima do teclado.
- **CMP-015 — FAB estendido:** a única ação principal da lista e do calendário: `create` com o ícone de link, preenchimento `primary`, rótulo branco em maiúsculas, 56 dp de altura, raio 6, sem sombra, a 16 dp da margem e acima da barra de navegação. Recolhe para o ícone enquanto a lista desliza e sobe acima da snackbar. No calendário cria um lembrete no dia selecionado quando esse dia é hoje ou posterior. Fica escondido com a lista vazia, a carregar ou com erro; o estado vazio traz a sua própria ação.
- **CMP-016 — Linha de atrasados:** o grupo de atrasados é uma linha calada (`caption`, `onSurfaceMuted`, 48 dp) com a contagem, o título do primeiro lembrete em atraso e um chevron; ao tocar, expande os cartões por baixo. Só abre sozinha quando não há mais nada pendente.

Cada componente tem os estados normal, premido, focado, desativado e erro, quando aplicável.

## 5. Acessibilidade

Alvo WCAG 2.2 AA. O contraste é medido contra os tokens; os pares críticos:

| Par | Rácio | Mínimo |
|---|---|---|
| `onSurface` sobre `background`, claro | 19,28 | 4,5 |
| `onSurfaceMuted` sobre `background`, claro | 7,58 | 4,5 |
| `onSurface` sobre `surface`, claro | 16,79 | 4,5 |
| `onSurface` sobre `background`, escuro | 19,28 | 4,5 |
| `onSurfaceMuted` sobre `background`, escuro | 8,67 | 4,5 |
| branco sobre `primary` | 4,64 | 4,5 |
| `accentText`, claro / escuro | 6,34 / 5,92 | 4,5 |
| `error`, claro / escuro | 6,26 / 8,04 | 4,5 |
| `focus` sobre `background`, claro | 19,28 | 3 |
| `focus` sobre `primary` | 4,15 | 3 |
| `controlOutline`, claro / escuro | 3,24 / 3,89 | 3 |

Níveis de densidade do calendário, do nível 1 ao 4: escuro **13,15 / 8,11 / 5,90 / 4,64**; claro **14,54 / 10,28 / 5,87 / 6,34**.

- Contraste mínimo de 4,5:1 para texto normal e 3:1 para texto grande.
- Alvos de toque com pelo menos 48 × 48 dp.
- O TalkBack anuncia nome, estado e ação; a data lê-se como uma frase completa.
- O texto escala até 200% sem cortes nem sobreposição; células e cartões crescem com ele.
- Nenhuma ação e nenhum valor dependem só da cor; o calendário escreve a contagem e os restantes estados usam palavras ou ícones.
- O movimento respeita a preferência do sistema.
- A ação principal é alcançável sem atalhos de gesto. Deslizar um cartão é só um atalho: as mesmas ações estão sempre no detalhe.
- Os campos de texto mostram a borda `accentText` e um anel `focus` de 3 dp quando têm foco.

## 6. Comportamento responsivo

- **Telefone em retrato:** uma coluna; lista, detalhe e formulários são ecrãs separados.
- **Telefone em paisagem:** lista e detalhe podem ficar lado a lado quando a largura o permite.
- **Tablet:** duas colunas lista/detalhe são P1; o layout de telefone continua válido até lá.

## 7. Recursos

- **Ícones:** o conjunto Riffs (SVG numa grelha de 48 unidades, traço de 1,5, extremidades redondas), desenhado a 24 dp; o detalhe e os ecrãs de palco usam 36 a 96 dp. As variantes preenchidas marcam o estado selecionado. Não há dependência de Material Symbols.
- **Ícone da aplicação:** a marca de riff, adaptativa e segura a preto e branco. É produzida na fase de design; não é uma dependência de código.
- **Fontes:** Space Grotesk, embutida com o aviso e o texto da SIL Open Font License 1.1; nenhuma fonte é obtida pela rede.
- **Capas:** opcionais e futuras; o layout tem de funcionar sem elas.
