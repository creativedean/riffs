# Estender o Riffs

> [English](../extending.md)


Como acrescentar uma implementação numa costura (adaptador, fornecedor, importador, plug-in) sem tocar no núcleo.

## 1. As costuras

| Costura | Propósito | Interface |
|---|---|---|
| `Scheduler` | Traduzir a ocorrência efetiva num alarme da plataforma | `schedule`, `cancel`, `rescheduleAll` |
| `Clock` | Fornecer o instante atual | `now(): Instant` |
| `TimeZoneSource` | Fornecer o fuso atual | `current(): ZoneId` |
| `FileGateway` | Ler e escrever o ficheiro de backup | `openRead`, `openWrite` |
| `IdGenerator` | Criar identificadores estáveis | `newId(): String` |
| `MetadataProvider` | Metadados futuros de links, começando pelo Spotify | `fetch(url): Metadata?` |
| `Logger` | Logs estruturados sem dados pessoais | `event(code, fields)` |

As interfaces vivem ao lado do consumidor. [`ARCHITECTURE.md`](./ARCHITECTURE.md) nomeia as implementações atuais e os falsos usados nos testes.

## 2. Acrescentar uma implementação

1. Criar a implementação ao lado do pacote do adaptador; não editar o chamador.
2. Implementar a interface exatamente.
3. Acrescentá-la à suite de contrato da costura; tem de passar sem alterações.
4. Acrescentar fixtures gravadas ou sintéticas; nunca dados reais.
5. Documentar as definições em [`configuration.md`](./configuration.md) e qualquer termo novo em [`CONTEXT.pt.md`](../../CONTEXT.pt.md).
6. Aplicar o checklist de [`security.md`](./security.md) a todas as entradas e chamadas externas.
7. Se a escolha for difícil de reverter ou surpreendente, escrever um ADR.

## 3. O que uma implementação não pode fazer

- Escrever diretamente nas tabelas de outro módulo.
- Registar URLs, títulos, notas, tokens ou conteúdo de ficheiros.
- Contornar o gateway único de saída ou acrescentar rede ao MVP.
- Mudar o significado de um ID estável ou reutilizar um ID removido.
- Editar uma migração Room já publicada.
- Assumir que a rede está disponível ou que uma notificação foi entregue.
