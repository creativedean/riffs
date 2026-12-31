# Testes

> [English](../testing.md)


As regras de nomes e organização vivem em [`conventions.md`](./conventions.md). A superfície de teste é a interface de cada módulo em [`ARCHITECTURE.md`](./ARCHITECTURE.md).

## 1. Princípios

- **A interface é a superfície de teste.** Um teste atravessa a mesma interface que o chamador usa. Se um módulo não se consegue testar assim, provavelmente tem a forma errada.
- **Armazenamento real, sem falsos do que é nosso.** Usar Room contra uma base SQLite real, descartável, em ficheiro ou em memória, com as migrações aplicadas.
- **Falsos só nas costuras** nomeadas em `ARCHITECTURE.md`: `Scheduler`, `Clock`, `TimeZoneSource`, `FileGateway`, `IdGenerator`, `Logger`.
- **Determinístico.** Sem esperas, sem rede real, relógio e fuso controlados, IDs fixos.
- **A cobertura apoia o comportamento, não o substitui.** O alvo de cobertura de linhas é 80% nos módulos de domínio (secção 7), medido com Kover; a UI Compose, o código gerado e os adaptadores ficam excluídos. O comportamento que importa continua a ser coberto de propósito (secção 6).
- **Vermelho, verde, refactor.** O teste que falha vem primeiro.
- **Aceitação com prova.** Cada linha de aceitação é um teste automatizado ou um registo com ecrã, passo e resultado. Critérios qualitativos de UX são verificações registadas, não linhas de aceitação.

## 2. Tipos de teste

| Tipo | O que prova | Onde |
|---|---|---|
| Unitário / tabela | Uma regra nos seus limites, sobretudo recorrência e URLs | `app/src/test/` |
| Propriedade | Um invariante de recorrência para muitas datas e fusos | `app/src/test/` |
| Contrato | Todas as implementações de uma costura comportam-se igual | Suite partilhada em `app/src/test/`, instrumentada quando necessário |
| Integração | Os módulos funcionam com Room real | `app/src/test/` com SQLite em memória |
| Migração | Uma migração Room preserva os dados; uma destrutiva exige exportação e confirmação | `app/src/test/` com Robolectric e `MigrationTestHelper`, contra uma base anonimizada |
| Ponta a ponta | Capturar, agendar, notificar, adiar e concluir como o utilizador vê | `app/src/androidTest/` num dispositivo |
| Benchmark | Arranque e scroll da lista dentro dos orçamentos NFR | Macrobenchmark, antes de uma release |
| Arquitetura | Um pacote de domínio não importa `android.*` e nenhum pacote depende de outro que não possui | `app/src/test/` (Konsist) |

Os testes instrumentados precisam de um dispositivo ou emulador. O CI corre unitários, lint, docs e validação do schema do backup; os testes de dispositivo correm antes de uma release e a pedido.

A pilha de testes unitários mantém-se em JUnit 4 com Truth, Turbine e Robolectric até ao 0.5.0; o JUnit 5/6 é reavaliado na consolidação do MVP ([ADR 0005](./adr/0005-native-kotlin-stack.md)).

Para o `Scheduler`, a suite de contrato corre contra o falso nos testes JVM e contra o `AndroidAlarmScheduler` sob Robolectric (`app/src/test/`), onde o `AlarmManager` sombreado expõe os alarmes agendados; o contrato é o mesmo nos dois. Os testes instrumentados da entrega real do alarme e da notificação, incluindo o atraso em Doze, correm antes de uma versão.

Os testes de migração usam `room-testing` e `MigrationTestHelper` contra os esquemas exportados para `app/schemas/`; uma divergência de esquema falha o teste. O build junta `app/schemas/` apenas aos assets de debug, para o helper encontrar os esquemas na JVM, e o build de release nunca os contém. Cada subida de versão acrescenta um teste de migração; a suite prova que as entidades correspondem ao `<versão>.json` mais recente, que cada versão entre `1` e a mais recente tem uma migração e que os dados das versões `2`, `3` e `4` sobrevivem até ao esquema mais recente. Uma migração destrutiva é testada pelo plano de pré-verificação e pelo ecrã de arranque: o ficheiro antigo não abre enquanto a migração está pendente, uma exportação falhada ou cancelada mantém o esquema antigo, a confirmação reabre com a migração, e um backup feito a partir do esquema antigo restaura-se com a importação JSON. `fallbackToDestructiveMigration` não substitui um teste de migração, e o detekt proíbe-o em `make lint`.

O teste de arquitetura corre com os testes JVM em `make test`; vê as fronteiras de pacote da [`conventions.md`](./conventions.md) §1.17 e falha o build quando o domínio importa `android.*` ou quando um pacote depende de outro que não possui. Os ficheiros de adaptador de plataforma com nome `Android*` (atualmente `AndroidFileGateway` e `AndroidOldSchemaReader`) são os únicos ficheiros de um pacote de domínio autorizados a importar `android.*`. Se o Konsist for rejeitado, a regra de import equivalente do detekt corre em `make lint`.

Os nomes dos testes seguem a tabela de nomenclatura da [`conventions.md`](./conventions.md) §1.18: `snake_case`, a descrever o comportamento, sem backticks nem espaços para que os testes instrumentados também os executem.

## 3. Fixtures

Pequenas, representativas e **anonimizadas**. Dados reais nunca entram no repositório.

Uma fixture produz-se escolhendo um registo real, removendo nomes e identificadores, substituindo-os sem quebrar relações, deslocando os instantes para uma data fixa e documentando o caso num README ao lado da fixture. Os URLs apontam para `example.com`.

Relógio fixo: `2026-11-15T09:00:00` em `Europe/Lisbon`. Fusos fixos para testes de DST: `Europe/Lisbon` e `America/New_York`.

Não verificado: o modelo exato do dispositivo de referência dos orçamentos de desempenho. Verificar no M1 e atualizar este parágrafo; até lá, usar um Android de gama média de 2023 ou posterior com API 33+.

## 4. Ficheiros golden

O JSON golden vive em `app/src/test/resources/golden/`. Um ficheiro golden só é regenerado por um comando explícito, e o diff é revisto como código. O schema em `api/backup.schema.json` valida todos os documentos golden no `make schema-check`.

## 5. Execução

`make test` corre os testes unitários e de integração, gera o relatório HTML do Kover para `debug` e impõe o limiar de cobertura de linhas do domínio da secção 7. `make check` corre docs, validação do schema do backup, a verificação de segredos, verificação de formato, lint e testes, e é o que o CI corre. Os testes instrumentados correm com `./gradlew connectedDebugAndroidTest` num dispositivo ligado.

## 6. O que tem de ser coberto de propósito

**Tempo e recorrência**

- Datas diárias e semanais a atravessar meses e anos.
- Uma regra semanal mantém o dia da semana e a hora de parede.
- Mudar de fuso mantém a hora local; o `zoneId` guardado é atualizado e o instante absoluto muda.
- Primavera: uma hora inexistente (02:30) passa à primeira hora válida; nenhuma ocorrência se perde.
- Outono: uma hora ambígua (02:30) usa a primeira ocorrência; não há duplicado.
- Uma só ocorrência efetiva: a adiada e a regular nunca coexistem.
- Uma ocorrência regular que chega antes da adiada substitui-a, e o alarme da regular é agendado mesmo que a adiada seja ignorada.
- Concluir duas vezes não cria duas ocorrências futuras.
- Concluir um lembrete pontual não deixa ocorrência futura.
- O relógio recua; nenhuma ocorrência se perde nem duplica.
- Dia-âncora 31 (P1): 31 → último dia do mês curto → 31.

**Captura e dados**

- Validação de URL: válido, inválido, sem esquema, texto à volta, entrada muito longa, `javascript:` e `mailto:` rejeitados com `invalid_url`.
- Extração da partilha: `EXTRA_TEXT` preferido, recurso ao `EXTRA_HTML_TEXT` descodificado, primeiro URL `http(s)`, pontuação final removida, limite de 64 KiB rejeitado com `share_too_large`.
- Serviços suportados: cada apex e subdomínio do FR-CAP-007 é aceite sem pedido; um host desconhecido devolve `NeedsDomainConfirmation`; cancelar não guarda nada e confirmar guarda; um caminho de navegação devolve `navigationWarning` e permite guardar.
- Comparação de duplicados: espaços e caixa no esquema/domínio são equivalentes; caminho, query e fragmento não são; editar um link para um URL equivalente produz o mesmo aviso.
- Texto partilhado sem URL preenche o campo Link e mostra `invalid_url`; texto acima de 64 KiB é rejeitado com `share_too_large`.
- Campo Link manual acima de 64 KiB mostra `invalid_url` e não guarda.
- A confirmação de host desconhecido é pedida em cada link, inclusive depois de uma confirmação anterior; `itunes.apple.com` é aceite; `amazon.com/music/...` e imitações como `music.amazon.evil.example` exigem confirmação.
- Criar, editar, eliminar e eliminar em cascata.
- `reminders.createWithItem` cria item e lembrete numa só transação: uma falha a meio não deixa item sem lembrete.
- `EditReminder` não guarda nada e devolve `NotEditable` para um item concluído; o detalhe esconde Editar nesse caso e o ecrã de edição mostra `edit_completed_notice`.
- `reminders.edit` substitui o link e o agendamento numa só transação, mantém o identificador e a data de guardado, nunca acrescenta um segundo lembrete, e uma falha mantém o link e o agendamento anteriores.
- `reminders.complete` faz commit ou rollback das duas tabelas em conjunto.
- `items.insert` e `items.restoreAll` são internos e não são superfície de teste fora do dono.
- Uma adiada posterior à regular é substituída quando a regular dispara; nunca chega a existir um alarme para a adiada, só o da regular.
- `Item.status` só é escrito por `items`; um item concluído tem `effectiveLocal` nulo e `lastCompletedAt` preenchido.
- Persistência depois da morte do processo.
- Identificadores estáveis entre exportação e importação.

**Notificações e recuperação**

- Agendamento aproximado através da costura `Scheduler`.
- Arranque, reinício, atualização da aplicação, mudança de hora, de fuso ou de permissão e importação reconstroem o agendamento sem duplicar alarmes, incluindo a hora saltada na primavera e a repetida no outono.
- Uma ação de notificação antiga, com uma data efetiva que já não é a atual, não faz nada de errado.
- Um alarme que dispara durante uma edição, adiamento, eliminação ou importação relê o estado e não executa uma ação obsoleta.
- Permissão de notificações negada: a aplicação continua a guardar e a listar.
- Falha ao agendar: o item e a ocorrência são preservados.
- Uma notificação atrasada ou perdida não envia notificação de recuperação; a ocorrência fica atrasada na abertura seguinte.
- O racional da notificação aparece antes do pedido do sistema quando o primeiro lembrete é criado; o canal é `reminders` com importância predefinida e privado no ecrã bloqueado.
- Uma base de dados corrompida mostra o ecrã de recuperação; tentar novamente reabre o mesmo ficheiro; apagar exige confirmação explícita; cancelar mantém o ficheiro; a eliminação confirmada remove a base de dados e as preferências e devolve ao primeiro arranque; a aplicação nunca declara sucesso depois de falhar a abertura ou a eliminação.
- Uma falha temporária ao abrir (armazenamento cheio, erro de E/S, ficheiro que não pode ser aberto) mostra apenas tentar novamente, nunca diz que o ficheiro está danificado, e uma confirmação deixada aberta não remove nada. A costura de teste de `RiffsDatabase.open` lança as falhas que um teste não consegue provocar de verdade.
- `SQLITE_CORRUPT` ou `SQLITE_NOTADB` numa consulta abre o ecrã de recuperação; um erro de consulta normal mostra um erro de operação.
- Uma falha ao apresentar a notificação mantém o alarme seguinte agendado.
- Um alarme é cancelado depois de o processo morrer e reiniciar.

**Backup**

- A exportação cumpre o schema e o documento golden.
- A exportação usa a mesma validação da importação: um instantâneo que a importação rejeitaria é reportado como `export_error` e nada é escrito.
- O nome sugerido é `riffs-AAAA-MM-DD-HHmm.json` com a hora local do dispositivo, e a exportação declara `application/json`.
- Uma exportação acima de 5 MiB falha com `export_too_large` e não deixa ficheiro parcial.
- Uma falha de cópia devolve `export_error`, não deixa ficheiro parcial no destino e nunca declara sucesso; a escrita direta de recurso comporta-se da mesma forma depois de o destino ser aberto, eliminando o ficheiro parcial e avisando quando a eliminação também falha; uma escrita falhada do temporário ou um destino que não pode ser aberto deixa intacto um backup existente.
- Uma falha ao escrever o ficheiro temporário devolve `export_error` e deixa intacto um backup existente no destino; uma permissão revogada (`SecurityException`) em qualquer operação do gateway é mapeada para um erro de exportação ou importação em vez de falhar a aplicação.
- O round-trip restaura itens, lembretes, regras e preferências.
- Propriedades desconhecidas ao nível do documento, item, lembrete e preferências são ignoradas na importação, e os campos conhecidos continuam a ser validados; o golden do esquema inclui um documento com campos aditivos.
- JSON inválido, UTF-8 malformado (`invalid_json`), versão não suportada, IDs duplicados, referências pendentes, estado incoerente (`invalid_state`) e ficheiro demasiado grande deixam os dados intactos.
- O importador lê em blocos limitados e rejeita um ficheiro acima de 5 MiB logo após o primeiro byte extra, sem o carregar por inteiro.
- O seletor de importação aceita `application/json` e `text/plain`; um documento válido é aceite independentemente do tipo MIME declarado.
- Um URL do backup fora da allow-list atual é aceite quando é um URL absoluto `http(s)` com host.
- Um URL do backup acima de 64 KiB em bytes UTF-8 ou sem host rejeita o ficheiro com `invalid_document` e deixa os dados intactos.
- Um título de 200 code points e notas de 10 000 são aceites pelo formulário e pela importação; com um a mais, o formulário deixa-o de fora e a importação rejeita o ficheiro com `invalid_document` e deixa os dados intactos.
- Um esquema em maiúsculas é aceite de ponta a ponta: a captura, a criação/edição, a exportação e a importação preservam o URL tal como foi escrito, e a comparação do esquema é insensível à caixa tanto no validador como no schema, segundo a RFC 3986.
- Um UUID em maiúsculas, um `zoneId` de offset fixo ou um lembrete com `updatedAt < createdAt` rejeita o ficheiro com `invalid_document` ou `invalid_state`.
- A importação é atómica: uma falha a meio volta atrás.
- A importação confirma os dados restaurados antes de reconstruir o agendamento; uma falha na reconstrução mantém os dados restaurados, devolve `schedule_error`, não volta atrás e chama a reconstrução uma vez (sem nova tentativa automática).
- Exportar e importar não correm em simultâneo com uma escrita que altere o conjunto exportado.

**Interface**

- Guardar abre o detalhe do novo lembrete e mostra `save_success`; editar volta ao detalhe atualizado com `updated_success`.
- Estado vazio, sem resultados, erro de validação e aviso de permissão.
- Sem dados, a lista dá as boas-vindas e oferece o primeiro lembrete. As Definições abrem pela navegação inferior: exportar e importar passam para o seletor de ficheiros do sistema com os tipos de FR-BKP-002 e FR-BKP-003, nada é substituído sem confirmação, a entrada de permissão mostra o estado e abre as definições do sistema, a secção de notificações mostra `notification_public` com `notification_lock_note`, e o Sobre mostra a versão instalada e volta.
- Adiar mostra uma só data efetiva e mantém a regra.
- Concluir mostra a próxima data regular ou o item concluído.
- O detalhe mostra o link, a data em que foi guardado, a próxima data, o estado e a linha de abrir conteúdo; um item concluído não tem próxima data.
- O formulário de edição abre preenchido com o link, a data e a hora guardados, usa `edit_title` e `edit_error`, aplica as mesmas verificações de link e data da criação (um link inválido ou demasiado grande mostra `invalid_url`, uma data passada `past_date`), pede a confirmação de serviço desconhecido, mantém válido um agendamento passado que não mudou, e volta ao detalhe atualizado depois de guardar; o detalhe oferece a ação `edit`.
- O nome, o tipo e as notas são opcionais nos formulários de criação e edição: são guardados sem espaços à volta, um campo em branco fica ausente, o formulário de edição abre preenchido com os valores guardados e permite limpá-los, a lista e o detalhe usam o título ou, sem ele, o link truncado, e os valores sobrevivem à exportação e importação.
- Abrir conteúdo entrega o link guardado ao Android; uma abertura falhada mostra `open_content_error` (sem verificação de ligação, porque a app não tem permissão de rede), e o lembrete fica inalterado.
- Eliminar pede confirmação com o nome do lembrete; «Manter lembrete» é o botão preenchido com o primeiro foco, «Eliminar» é contornado, e manter não elimina nada. Uma eliminação confirmada remove o lembrete e o detalhe sai para a lista; uma falha de armazenamento mostra `delete_error`, mantém o lembrete e permite nova tentativa; uma segunda confirmação durante a eliminação é ignorada. O primeiro foco em «Manter lembrete» verifica-se num dispositivo, porque o Robolectric não dá foco à janela do diálogo.
- Guardar a partir do formulário de criar ou editar nunca deixa o botão preso: qualquer falha que não seja cancelamento, esperada ou não, liberta o botão, mantém o formulário como foi escrito e mostra o erro de armazenamento. O estado derivado acompanha o relógio: a lista, o detalhe e os grupos são derivados de novo a cada minuto, de modo que um lembrete que vence com o ecrã aberto passa a em atraso (e um adiado que é alcançado deixa de estar adiado) sem alteração nos dados guardados; os testes controlam o tick e um relógio que eles dominam.
- Acessibilidade: etiquetas TalkBack, texto a 200%, contraste, alvos de 48 dp.

## 7. Definição de pronto e cobertura

Uma alteração está pronta quando cada linha «Done when» é verificada por um teste ou um registo, `make check` passa, o documento dono e o seu espelho português estão atualizados e nenhum dado real está incluído; o checklist completo está em [`conventions.md`](./conventions.md) §8.

A cobertura de linhas é medida com **Kover** e é de pelo menos **80% nos módulos de domínio**; a UI Compose, o código gerado e os adaptadores ficam excluídos. `make test` corre `koverVerifyDebug` com o limiar de 80% de linhas, por isso um resultado abaixo dele falha `make check`.

## 8. Verificações em aparelho

Estas verificações correm num dispositivo Android real com notificações permitidas e o seletor de ficheiros do sistema, antes de uma versão. Registar no pull request o dispositivo e a versão do Android, o passo e o resultado de cada uma; os testes unitários e de integração continuam a ser a prova de cada regra.

- **Entrega:** criar um lembrete para daqui a poucos minutos e confirmar que `adb shell dumpsys alarm` lista um alarme `RTC_WAKEUP` para `AlarmReceiver`. Bloquear o ecrã, esperar pela notificação, registar o atraso face à hora efetiva, verificar o conteúdo e o texto privado no ecrã bloqueado, e abrir o lembrete a partir da notificação. Agendar o lembrete antes de bloquear o ecrã, forçar o dispositivo para deep idle (`adb shell dumpsys deviceidle force-idle deep`) e registar o atraso em Doze.
- **Reinício:** agendar um lembrete futuro, anotar os dados guardados e o alarme pendente, reiniciar o dispositivo, e antes de abrir a app confirmar que o lembrete está guardado e que `adb shell dumpsys alarm` lista o único alarme reconstruído depois de `BOOT_COMPLETED`.
- **Mudança de hora:** com um lembrete futuro agendado, desativar a hora automática e mover o relógio com `adb shell cmd alarm set-time`; confirmar que `TIME_SET` deixa um alarme à mesma hora local. Mudar o fuso com `adb shell cmd alarm set-timezone`; confirmar que a hora local se mantém, que o `zoneId` guardado acompanha o dispositivo e que fica um alarme agendado para o novo instante. Repor a hora e o fuso automáticos no fim.
- **Partilha:** enviar texto com um link `http(s)` de outra app, ou com `adb shell am start -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT 'texto com https://example.com/link' -n io.github.creativedean.riffs/.share.ShareActivity`; confirmar que o formulário de criar abre preenchido com o link e a origem, guardá-lo, e no primeiro lembrete confirmar que o motivo das notificações aparece antes do pedido de permissão do sistema.
- **Exportar e importar:** exportar das Definições pelo seletor do sistema e confirmar que o nome sugerido `riffs-YYYY-MM-DD-HHmm.json` usa a hora local do dispositivo; validar o documento exportado contra o esquema. Eliminar os lembretes no detalhe com confirmação, ou limpar os dados da app com `adb shell pm clear io.github.creativedean.riffs`; importar o ficheiro pelo seletor do sistema, confirmar a substituição, e confirmar que os dados e os alarmes ficam restaurados. Dados reais nunca entram no repositório.
