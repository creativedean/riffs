# Rastreabilidade

> [English](../traceability.md)


Os identificadores são estáveis, únicos e nunca reutilizados. Um identificador que muda de significado é um identificador novo.

## 1. Donos dos prefixos

| Prefixo | Dono | Formato | Notas |
|---|---|---|---|
| `FR-CAP-###` | [`prd.md`](./prd.md) | `FR-CAP-001` | Captura e criação de itens |
| `FR-SCH-###` | [`prd.md`](./prd.md) | `FR-SCH-001` | Agendamento e recorrência |
| `FR-OCC-###` | [`prd.md`](./prd.md) | `FR-OCC-001` | Gestão de ocorrências |
| `FR-MGT-###` | [`prd.md`](./prd.md) | `FR-MGT-001` | Consulta e organização |
| `FR-NOT-###` | [`prd.md`](./prd.md) | `FR-NOT-001` | Notificações |
| `FR-DAT-###` | [`prd.md`](./prd.md) | `FR-DAT-001` | Armazenamento local |
| `FR-BKP-###` | [`prd.md`](./prd.md) | `FR-BKP-001` | Backup e recuperação |
| `FR-SPT-###` | [`prd.md`](./prd.md) | `FR-SPT-001` | Integração com o Spotify |
| `FR-GDR-###` | [`prd.md`](./prd.md) | `FR-GDR-001` | Integração com o Google Drive |
| `BR-###` | [`prd.md`](./prd.md) | `BR-001` | Regras de negócio |
| `NFR-###` | [`prd.md`](./prd.md) | `NFR-001` | Requisitos não funcionais |
| `D-###` | [`prd.md`](./prd.md) | `D-001` | Decisões de produto |
| `SCR-###` | [`ux-specification.md`](./ux-specification.md) | `SCR-001` | Ecrãs. Só a UX os define. |
| `CMP-###` | [`design-brief.md`](./design-brief.md) | `CMP-001` | Componentes de interface |
| `R-##` | [`ocd.md`](./ocd.md) | `R-01` | Riscos operacionais |
| `ADR NNNN` | [`adr/`](./adr/) | `0002` | Decisões difíceis de reverter |

## 2. Regras

- Um requisito tem um `FR-*`; uma regra de negócio tem um `BR-*`; um requisito não funcional tem um `NFR-*`.
- Um ecrã tem um `SCR-*` definido apenas na UX Specification. O PRD referencia, não redefine.
- Uma decisão de produto tem um `D-*` no PRD. Uma decisão arquitetural tem um ADR.
- Um teste cita o requisito que verifica, por exemplo `TEST-FR-OCC-001`; não cria um requisito novo.
- Uma issue cita o requisito ou o ecrã que implementa. O número da issue vive no issue tracker do GitHub.
- Um identificador removido não é reaproveitado.

## 3. Onde procurar

| Assunto | Documento |
|---|---|
| Problema, visão, princípios, não-objetivos | [`PRODUCT.pt.md`](../../PRODUCT.pt.md) |
| Termos do domínio | [`CONTEXT.pt.md`](../../CONTEXT.pt.md) |
| Requisitos, âmbito, regras, estados, decisões | [`prd.md`](./prd.md) |
| Ecrãs, fluxos, estados de interface | [`ux-specification.md`](./ux-specification.md) |
| Conceito operacional, modos, cenários | [`ocd.md`](./ocd.md) |
| Arquitetura, stack, módulos, costuras | [`ARCHITECTURE.md`](./ARCHITECTURE.md) |
| Entidades, chaves, migrações, dados derivados | [`data-model.md`](./data-model.md) |
| Contrato do ficheiro de backup | [`api.md`](./api.md) |
| Segurança e privacidade | [`security.md`](./security.md) |
| Testes | [`testing.md`](./testing.md) |
| Processo, releases | [`process.md`](./process.md) |
