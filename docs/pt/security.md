# Segurança e privacidade

> [English](../security.md)


Ler antes de escrever código que toque na rede, em ficheiros, credenciais, logs, cookies ou dados pessoais.

## 1. Ativos e atores

**Ativos**

- Os links, títulos e notas guardados; são dados pessoais escritos pelo utilizador.
- Os dados de itens, lembretes e preferências; perdê-los quebra o produto.
- O ficheiro de backup; contém os mesmos dados pessoais num formato portátil.
- A permissão de notificações e a capacidade de entregar lembretes.

**Atores**

- O utilizador, dono do dispositivo e dos dados.
- O sistema Android, que entrega intents, notificações, alarmes e acesso a ficheiros.
- Outras aplicações que podem enviar um intent de partilha.
- Um fornecedor de ficheiros escolhido pelo utilizador para o backup.
- Integrações futuras opcionais: Spotify e Google Drive.
- Um atacante com acesso físico a um dispositivo desbloqueado, ou uma aplicação maliciosa no dispositivo.

## 2. Fronteiras de confiança

| Fronteira | Dados que entram | Validação |
|---|---|---|
| Intent de partilha | Texto, URL, MIME | Limite de tamanho, extração de URL, allow-list de esquema, sem execução |
| Importação de backup | Ficheiro JSON | Limite de tamanho, JSON Schema, integridade referencial, transação |
| Ação de notificação | ID do item, chave local da ocorrência e ação | A ocorrência ainda é atual antes de agir |
| Exportação | Documento JSON | Escrito apenas para o URI escolhido via SAF |
| Rede futura | Pedidos de metadados | TLS, allow-list, timeout, sem segredos nos logs |

## 3. Ameaças

| Ameaça | Onde | Mitigação |
|---|---|---|
| Texto de partilha ou link manual malicioso ou enorme | Intent de partilha ou campo Link | Limitar a entrada; tratar como texto; nunca executar nem renderizar HTML |
| Host desconhecido apresentado como serviço musical | Intent de partilha ou link escrito | Allow-list fixa (PRD FR-CAP-007); um host desconhecido exige confirmação explícita que mostra o host; um caminho de navegação avisa sem bloquear |
| Falsificação de intent ou ação de notificação antiga | Atividade exportada, `PendingIntent` | Exportar só a atividade de partilha; intents explícitos; `PendingIntent` imutável; um `PendingIntent` por item e por notificação, distinguidos pelo id do item nos dados do intent e não pelo request code; revalidar o estado |
| Ficheiro de backup malicioso | Importação | JSON Schema, limite de tamanho, tipos, integridade referencial, transação única |
| Injeção de SQL | Consultas Room | Apenas consultas parametrizadas; sem concatenação de strings |
| Dados pessoais nos logs | Logs | Registar IDs de item e códigos de erro; nunca URLs, títulos, notas ou conteúdo de ficheiros |
| Fuga do backup | Exportação | Destino escolhido pelo utilizador; aviso claro; sem upload automático |
| Fuga no ecrã bloqueado | Notificação | Visibilidade privada por omissão; versão pública sem o título |
| Compromisso de dependências | Build | Versões fixas no version catalog; auditoria e verificação de licenças antes de uma release |
| Perda do dispositivo | Armazenamento local | Sandbox do Android e encriptação do dispositivo; sem encriptação adicional na aplicação no MVP |
| Fuga de token futuro | Spotify/Drive | Armazenamento seguro da plataforma; nunca no repositório, logs ou erros |

## 4. Regras

- **Segredos:** nenhum no MVP. Um segredo futuro vive no armazenamento seguro da plataforma, nunca no repositório, logs ou mensagens de erro.
- **Entrada:** validada na fronteira. O texto partilhado tem limite de 64 KiB: o extrator prefere `EXTRA_TEXT`, recorre ao `EXTRA_HTML_TEXT` descodificado, procura o primeiro URL `http` ou `https`, remove a pontuação final `.,;:!?)]}` e nunca renderiza HTML; acima de 64 KiB a partilha é rejeitada com `share_too_large` sem preencher o formulário; até 64 KiB, texto sem URL mostra `invalid_url`. Só `http` e `https` são aceites. O mesmo limite de 64 KiB aplica-se ao campo Link manual; acima dele o link é rejeitado com `invalid_url`. O host é verificado contra a allow-list do PRD FR-CAP-007; um host fora dela não é rejeitado em silêncio: o utilizador vê o host e tem de confirmar antes de guardar, e cancelar não guarda nada. A confirmação é pedida sempre e não é memorizada entre links ou sessões. Um caminho de navegação avisa mas não bloqueia. Os backups têm o limite de 5 MiB.
- **Chamadas externas:** nenhuma no MVP. Uma chamada futura passa por um único gateway com TLS, timeout, limite de tentativas e allow-list.
- **Logs:** sem dados pessoais, credenciais ou conteúdo. Apenas IDs e códigos de erro estáveis.
- **Cookies e sessões:** nenhuns.
- **Notificações:** o racional é mostrado quando o utilizador cria o primeiro lembrete, antes do pedido do sistema; `POST_NOTIFICATIONS` é pedida nesse momento; `RECEIVE_BOOT_COMPLETED` é uma permissão normal usada apenas para reconstruir alarmes; não é pedida permissão de alarmes exatos. O canal é `reminders` com importância predefinida. As notificações são privadas no ecrã bloqueado; a versão pública diz que existe um lembrete sem revelar o título.
- **Componentes exportados:** só a atividade principal e a atividade de partilha são exportadas (`android:exported="true"`); todos os outros componentes declaram `android:exported="false"`. Um `PendingIntent` usa `FLAG_IMMUTABLE` a menos que uma API da plataforma exija mutabilidade, o que o local da chamada documenta. As permissões ficam no mínimo (`POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`); não há `usesCleartextTraffic`, porque não há rede. Os extras de intents são validados como o texto partilhado.
- **Dependências:** fixas no version catalog e revistas; auditoria e verificação de licenças antes de uma release. A licença do projeto é `AGPL-3.0-or-later`; as licenças das dependências têm de continuar compatíveis.
- **Cadeia de fornecimento:** o Dependabot propõe atualizações de Gradle e Actions; a verificação de dependências do Gradle confere os artefactos descarregados. O `dependency-review` e o CodeQL ficam adiados enquanto o repositório for privado sem GitHub Code Security e regressam quando o repositório for público ou a funcionalidade estiver disponível. Uma atualização de versão major nunca é integrada automaticamente. O SBOM da release é gerado com CycloneDX e anexado à release, não é commitado.
- **Auto-backup do Android:** desativado. `android:allowBackup` é `false`, `fullBackupContent` é `false` e `dataExtractionRules` desativam o cloud backup e a transferência entre dispositivos. A exportação JSON e a importação (substituir) explícitas (a partir do 0.2.0) são o único caminho de recuperação; os dados pessoais nunca saem por um caminho implícito do sistema.
- **Verificação de segredos:** `make secrets` corre o gitleaks na árvore de trabalho; o CI corre a mesma verificação em cada pull request e push para `main`. Um segredo detetado bloqueia o merge.
- **Retenção e eliminação:** os dados ficam locais até o utilizador os apagar ou desinstalar. Eliminar um item faz cascata para o lembrete e a regra. A eliminação de recuperação remove a base de dados e as preferências, devolvendo a aplicação ao primeiro arranque.
- **Backup:** ação explícita, destino explícito, aviso claro de que o JSON não está encriptado. A importação aceita `application/json` e `text/plain` e valida o conteúdo analisado, não o tipo MIME declarado. O P2 pode acrescentar uma exportação opcional protegida por password; a password nunca é guardada e não pode ser recuperada.
- **Sem WebView, sem analytics, sem SDK de publicidade.**

## 5. Privacidade e legal

O MVP trata apenas dados que o utilizador escreve: links, títulos e notas. Não tem conta, servidor nem destinatário terceiro. Nada sai do dispositivo exceto um backup que o utilizador exporta explicitamente.

Não há analytics, rastreamento nem perfilagem. O backup é a única via de exportação; a partir do 0.2.0, a importação JSON repõe-no. Desinstalar remove os dados locais; o utilizador é responsável por guardar um backup exportado. Uma política de privacidade pública ([`PRIVACY.md`](../../PRIVACY.md)) é publicada antes da primeira distribuição pública.

Se o Spotify ou o Google Drive forem adicionados, esta secção é revista antes da primeira chamada de rede, com os dados enviados, a base legal e os terceiros nomeados.

## 6. Checklist de segurança para pull requests

- [ ] Nenhum segredo ou dado pessoal foi adicionado a código, fixtures, logs ou erros.
- [ ] Toda a nova entrada externa é validada e tem limite de tamanho.
- [ ] Toda a nova chamada externa está na lista da secção 2 e tem timeout.
- [ ] As dependências novas são justificadas e as licenças são compatíveis.
- [ ] As verificações de dependency review e CodeQL passam quando estão ativas (adiadas enquanto o repositório for privado sem GitHub Code Security).
- [ ] As regras de auto-backup e extração do Android continuam desativadas.
- [ ] A verificação de segredos (`make secrets`) passa.
- [ ] As mensagens de erro não revelam nada interno.
- [ ] Os componentes Android exportados são intencionais e documentados.
