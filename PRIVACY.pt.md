# Política de privacidade

> [English](PRIVACY.md)


O Riffs é uma aplicação Android local-first para guardar links de música e trazê-los de volta numa data escolhida. Esta política explica o que a aplicação faz com os dados que o utilizador escreve.

## Dados tratados pela aplicação

- Links, títulos e notas que o utilizador guarda.
- Lembretes, regras de recorrência e preferências.
- A data e o fuso horário usados para calcular uma ocorrência.

Tudo fica no armazenamento privado da aplicação no dispositivo, numa base de dados local. Não há conta, servidor nem destinatário terceiro.

## O que a aplicação não faz

- Não recolhe analytics, telemetria ou relatórios de falhas.
- Não rastreia o utilizador nem cria um perfil.
- Não mostra publicidade.
- Não envia dados automaticamente.
- Não usa WebView.
- Não faz chamadas de rede no MVP. Se a integração com o Spotify ou o Google Drive for adicionada mais tarde, esta política é revista antes da primeira chamada.

## Backup

O utilizador pode exportar um backup JSON para um destino escolhido através do seletor de ficheiros do Android. O ficheiro contém os mesmos dados pessoais da aplicação e **não está encriptado**. O utilizador é responsável por o guardar em segurança. A importação lê um ficheiro escolhido pelo utilizador e, após confirmação, substitui os dados atuais pelo conteúdo do backup; nada é lido sem essa ação.

O backup automático do Android está desativado. A exportação e a importação JSON explícitas (disponíveis a partir do 0.2.0) são o único caminho de recuperação, e desinstalar a aplicação remove os dados locais.

## Permissões

- Notificações: pedidas quando o utilizador cria o primeiro lembrete, para o entregar.
- Arranque concluído: usada apenas para reconstruir alarmes depois de o dispositivo reiniciar.

A aplicação não pede a permissão de alarmes exatos.

## Retenção e eliminação

Os dados ficam no dispositivo até o utilizador apagar um item, apagar os dados da aplicação ou desinstalar a aplicação. Apagar um item remove o respetivo lembrete e a regra de recorrência. Não há cópia no servidor para apagar.

## Crianças

A aplicação é um utilitário pessoal e não se dirige a crianças.

## Alterações

Esta política muda por pull request no repositório do projeto. Uma alteração material é publicada antes da release que a introduz.

## Contacto

Dúvidas e pedidos vão para as issues do GitHub do projeto.
