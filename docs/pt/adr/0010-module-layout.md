# Um módulo Gradle com fronteiras de pacote até 0.3.0

> [English](../../adr/0010-module-layout.md)


**Estado:** Aceite

## Contexto

A arquitetura define dez módulos lógicos com interfaces profundas, mas o primeiro build não tem código nem projeto Gradle. Dividir já cada módulo num módulo Gradle acrescentaria configuração de build, ligações de dependências e uma superfície de version catalog antes de as costuras estabilizarem. Manter um único módulo para sempre deixaria as fronteiras documentadas degradarem-se em imports que cruzam o domínio e os adaptadores Android.

O projeto também precisa de uma regra testável de que o domínio não depende do Android. Essa regra pode ser imposta por revisão num módulo único e pelo grafo do Gradle quando houver mais de um.

## Decisão

- A aplicação é um único módulo Gradle, `:app`, no 0.1.0.
- Os módulos do [`ARCHITECTURE.md`](../ARCHITECTURE.md) são pacotes com as interfaces e os donos descritos lá. Um pacote que detém regras de domínio não importa `android.*`.
- O build divide-se em mais módulos Gradle no 0.3.0, ou mais cedo se um destes gatilhos ocorrer primeiro:
  - os pacotes de domínio precisam de correr como testes JVM puros sem o toolchain Android;
  - aparece uma segunda superfície de entrega ou uma fronteira de biblioteca reutilizável;
  - um `assembleDebug` limpo demora mais de dois minutos na máquina de referência;
  - uma verificação do grafo de dependências não consegue expressar uma fronteira documentada dentro de um módulo.
- Uma divisão move um pacote de cada vez, mantém os testes na interface do módulo e ativa `explicitApi()` em cada módulo de biblioteca extraído.

## Alternativas consideradas

- **Multi-módulo completo desde 0.1.0:** imposição forte, mas dez módulos e os respetivos build files antes de existir comportamento; a maioria das fronteiras ainda mudaria.
- **Um módulo para sempre:** o build mais barato, mas as fronteiras de pacote dependem só da revisão e erodem em silêncio.
- **Módulos por ecrã:** otimiza o paralelismo do build, não as fronteiras de domínio que a arquitetura protege.

## Consequências

- O primeiro build fica pequeno e o grafo de CI fica curto.
- As violações de fronteira são apanhadas por revisão até 0.3.0; o primeiro módulo extraído acrescenta o grafo do Gradle como verificação automática.
- O marco 0.3.0 carrega um refactor planeado, orçamentado na sua própria issue em vez de escondido num pull request de funcionalidade.
- `explicitApi()` fica adiado com a divisão; a regra `internal` por omissão e o detekt aplicam-se até lá.
