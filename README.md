# Ticket Sales Platform Services

Backend de uma plataforma de venda de ingressos, construído com **Java 25**, **Spring Boot 4**, **Spring Modulith**, **PostgreSQL**, **Redis** e serviços **AWS** (S3, SQS e RDS) emulados localmente pelo **Floci**.

## Sumário

- [Arquitetura](#arquitetura)
  - [Monólito modular](#monólito-modular)
  - [Por que monólito modular](#por-que-monólito-modular)
  - [Arquitetura hexagonal dentro dos módulos](#arquitetura-hexagonal-dentro-dos-módulos)
- [Infraestrutura local](#infraestrutura-local)
  - [Floci: AWS simulada](#floci-aws-simulada)
  - [Redis: cache](#redis-cache)
- [Como executar](#como-executar)
- [Endpoints principais](#endpoints-principais)

## Arquitetura

### Monólito modular

A aplicação é **um único deployável** (um só JAR e um só banco), dividida internamente em **módulos de negócio** com fronteiras explícitas, verificadas pelo [Spring Modulith](https://spring.io/projects/spring-modulith).

```
org.estudos.ticket_sales_platform_services
├── catalog     # eventos, categorias, lotes de ingressos, vitrine, banners
├── identity    # usuários e produtores (expõe apenas o pacote `api`)
└── ticketing   # pedidos e ingressos
```

Regras de convivência entre módulos:

- Um módulo **não acessa as classes internas** de outro. Só pode usar o que o outro expõe de propósito: no `identity`, o pacote `identity.api` é marcado com `@NamedInterface("api")`.
- Dependências entre módulos passam por **portas** (ex.: o `catalog` consulta produtores por meio de `CheckProducerExistsOutPort`/`OrganizerLookupOutPort`, implementadas por adaptadores que chamam a API do `identity`).
- A comunicação assíncrona usa **eventos de aplicação** do Spring (ex.: eventos de log de execução publicados com `ApplicationEventPublisher`).
- O Spring Modulith permite **validar a estrutura** com `ApplicationModules.of(...).verify()` em testes, falhando o build se um módulo violar a fronteira de outro (ainda não há um teste dedicado no projeto).

### Por que monólito modular

| Motivo | Explicação |
|---|---|
| **Simplicidade operacional** | Um único deploy, um banco e um pipeline. Sem rede entre serviços, sem tracing distribuído obrigatório e sem versionamento de contratos entre times. |
| **Consistência transacional** | Operações como criar lotes e assentos ou publicar um evento acontecem na mesma transação local, sem sagas ou consistência eventual. |
| **Fronteiras claras desde o início** | Cada módulo tem seu domínio e suas portas. Isso evita o "monólito bagunçado" e deixa o código pronto para evoluir. |
| **Caminho de evolução** | Se um módulo (ex.: `ticketing`, com pico de carga em vendas) precisar escalar de forma independente, ele pode ser extraído para um microsserviço, pois já se comunica por portas e eventos. |
| **Custo e produtividade** | Menos infraestrutura e menos código de integração. Mais adequado ao tamanho atual do projeto do que microsserviços desde o dia 1. |

### Arquitetura hexagonal dentro dos módulos

Cada módulo segue **portas e adaptadores**, mantendo o núcleo de negócio independente de framework e infraestrutura:

```
catalog
├── adapter
│   ├── in    # controllers REST, DTOs e mapeadores (entrada)
│   └── out   # persistência JPA, S3, SQS, integrações com outros módulos (saída)
├── application
│   ├── core  # domínio, modelos e casos de uso (regras de negócio)
│   └── ports # in = o que o núcleo oferece | out = o que o núcleo precisa
└── config    # beans, cache, observabilidade
```

- **Controllers** chamam portas de entrada (`ListEventsInPort`, `ListCategoriesInPort`…).
- **Casos de uso** implementam essas portas e dependem apenas de portas de saída.
- **Adaptadores** de saída (`EventAdapter`, `CategoryAdapter`, `StorageAdapter`…) implementam as portas usando JPA, S3 ou SQS.
- Os casos de uso são registrados como beans em `CatalogBeansConfig`, o que mantém o núcleo sem anotações do Spring.

## Infraestrutura local

Todo o ambiente de apoio sobe via Docker em [`compose.yaml`](compose.yaml). O objetivo é que qualquer pessoa rode o projeto **sem conta AWS, sem custo e sem instalar serviços na máquina**, com um ambiente próximo ao de produção.

### Floci: AWS simulada

O [Floci](https://github.com/ofsazib/floci-dash) emula localmente a API da AWS em `http://localhost:4566`. Os serviços usados são:

| Serviço AWS | Uso na aplicação |
|---|---|
| **S3** | Armazena a imagem de capa dos eventos (`StorageAdapter`), com `path-style-access` habilitado para o emulador. |
| **SQS (FIFO + DLQ)** | Recebe os logs de execução publicados por `ExecutionLogEventListener` (fila `execution-logs-queue.fifo`, com fila de mensagens mortas `execution-logs-queue-dlq.fifo`). |
| **RDS** | Fornece o PostgreSQL da aplicação; as portas `7000-7010` expõem os bancos criados. |

Por que simular a AWS:

- **Custo zero e offline:** nenhum recurso real é criado ou cobrado.
- **Paridade com produção:** o código usa os SDKs reais (Spring Cloud AWS). Em produção, basta remover o `endpoint` de `spring.cloud.aws` e usar credenciais reais.
- **Ambiente reproduzível e descartável:** os dados ficam no volume `floci-data` (modo `hybrid`, com gravação assíncrona em disco para sobreviver a reinícios).
- **Interface web** em `http://localhost:3000` para inspecionar buckets, filas e bancos.

Scripts de apoio em [`scripts/`](scripts):

- `scripts/sqs/connect-execution-logs-dlq.sh`: cria a fila FIFO e a conecta à DLQ.
- `scripts/sqs/verify-execution-logs-dlq.sh`: verifica a configuração da DLQ.
- `scripts/rds/describe-db-instance.sh`: mostra o host e a porta reais das instâncias RDS emuladas.

> As credenciais configuradas (`test`/`test`) são fictícias e válidas somente para o emulador.

### Redis: cache

O Redis (`redis:7.4-alpine`, porta `6379`) é o cache da aplicação, via Spring Cache (`RedisCacheConfig`):

| Cache | Dados | TTL |
|---|---|---|
| `event_details_cache` | Detalhes de um evento, por `eventId` | 22 s |
| `active_event_banners` | Banners ativos da vitrine (chave global) | 2 min, com invalidação por evento de aplicação |

Por que usar cache:

- **Reduz a carga no banco** nas leituras mais frequentes, como a página de detalhes e os banners da home.
- **Menor latência** nas rotas públicas, que concentram a maior parte do tráfego.
- **`sync = true`** evita que várias requisições simultâneas recalculem a mesma entrada ao mesmo tempo (cache stampede).
- **TTL curto** limita a defasagem dos dados sem exigir invalidação complexa.
- Configurado com `maxmemory 256mb` e política `allkeys-lru`, para descartar as entradas menos usadas quando a memória acabar.

## Como executar

Pré-requisitos: **JDK 25**, **Maven** (ou o `mvnw` incluso) e **Docker**.

```bash
# 1. Subir Floci (AWS) e Redis
docker compose up -d

# 2. Configurar a fila SQS e a DLQ (a partir de um shell bash)
./scripts/sqs/connect-execution-logs-dlq.sh

# 3. Definir as variáveis de ambiente do perfil dev
#    DB_HOST, DB_PORT, DB_NAME, DB_USER, DB_PASSWORD, JWT_SECRET_KEY
#    (REDIS_HOST e REDIS_PORT são opcionais: padrão localhost:6379)

# 4. Rodar a aplicação (perfil dev por padrão)
./mvnw spring-boot:run
```

Para descobrir o host e a porta do banco no Floci: `./scripts/rds/describe-db-instance.sh`.

A API fica em `http://localhost:8080/api` e as migrações do Flyway rodam automaticamente na inicialização. A documentação OpenAPI está em `http://localhost:8080/api/swagger-ui.html`.

Testes:

```bash
./mvnw test
```

Os testes de repositório usam Testcontainers (PostgreSQL) e são ignorados quando o Docker não está disponível.

## Endpoints principais

| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/v1/events` | Lista cards de eventos publicados, com filtros opcionais `city`, `categoryId` e `q` (nome do evento) e paginação |
| `GET` | `/v1/events/banners` | Banners ativos da vitrine |
| `GET` | `/v1/events/{eventId}` | Detalhes de um evento |
| `POST` | `/v1/events` | Cadastra um evento |
| `PATCH` | `/v1/events/{eventId}/cover-image` | Envia a imagem de capa (S3) |
| `POST` | `/v1/events/{eventId}/batches` | Cria um lote de ingressos |
| `PATCH` | `/v1/events/{eventId}/publish` | Publica o evento |
| `GET` | `/v1/categories` | Lista as categorias (`id` e `name`) |
