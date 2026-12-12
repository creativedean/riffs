# Produto

> [English](PRODUCT.md)


## Propósito

Riffs é uma aplicação Android pessoal que guarda links de músicas, álbuns e playlists e os faz regressar ao utilizador na data que ele escolher. Guardar música é fácil; voltar a descobri-la no momento certo também deve ser. O ciclo guardar, agendar, notificar e revisitar funciona sem Internet e sem conta.

## Utilizadores

Um utilizador individual que descobre música em serviços de streaming, redes sociais, conversas ou browsers e quer voltar a ela mais tarde, sem manter listas à mão. Fora de âmbito: equipas, perfis públicos e qualquer utilização social.

## Problema

Os links ficam dispersos por notas, conversas, playlists e favoritos, sem forma de definir quando devem voltar à atenção. Muitos conteúdos guardados para ouvir mais tarde ficam esquecidos.

## Princípios

1. **Captura com o mínimo de fricção**, porque o utilizador está noutra aplicação quando encontra o conteúdo (Partilha Android).
2. **A memória musical pertence ao utilizador**: dados locais e exportáveis, sem conta externa.
3. **O utilizador controla o tempo**: datas, recorrência, adiamento e conclusão são dele.
4. **Offline-first**, porque as funcionalidades essenciais não podem depender de rede.
5. **Integrações opcionais**: a falha do Spotify ou do Google Drive não compromete o essencial.
6. **Simplicidade antes da complexidade**, porque a primeira versão resolve bem um só ciclo.

Detalhe e requisitos: [`docs/pt/prd.md`](./docs/pt/prd.md).

## Sucesso

O sucesso é pessoal: durante quatro semanas, a aplicação é aberta pelo menos uma vez por semana e pelo menos um lembrete é concluído. Se isso não acontecer, o MVP falhou como produto, mesmo que os critérios funcionais passem.

## Plataforma e entrega

Android, aplicação nativa. A pilha é Kotlin, Jetpack Compose e Room, justificada no [ADR 0005](./docs/pt/adr/0005-native-kotlin-stack.md) e descrita em [`docs/pt/ARCHITECTURE.md`](./docs/pt/ARCHITECTURE.md). A primeira distribuição é pessoal, por instalação direta; a publicação pública fica para depois (PRD D-010).

## Não-objetivos

- Substituir o Spotify ou outro serviço de streaming, ou reproduzir música.
- Alojar ficheiros de áudio.
- Construir uma rede social ou perfis públicos.
- Exigir conta remota ou servidor próprio para agendar lembretes.
- Garantir que um serviço externo mantém os links acessíveis.

## Anti-referências

O Riffs não é:

- um feed social nem um lugar para partilhar gostos publicamente;
- um tracker de hábitos gamificado;
- uma cópia da biblioteca ou do leitor de uma aplicação de streaming.
