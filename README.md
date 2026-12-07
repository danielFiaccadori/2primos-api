# 2 Primos API

API Spring Boot (Java 21) com PostgreSQL, Docker e configuração pronta para deploy no Render.

## Domínio implementado

Pacote `com.lucas._primos.domain`:
- `Product`
- `Order` (`calculateTotal()`, `addItem()`, `removeItem()`, `@PrePersist` para `createdAt` e `status`)
- `OrderItem` (`getSubtotal()`)
- `StoreConfig`
- `OrderStatus` (`PENDING`, `CONFIRMED`, `DELIVERED`, `CANCELED`)
- `PaymentMethod` (`PIX`, `CASH`, `CARD`)

## Rodando localmente

### 1. Apenas com Gradle (Spring Boot Docker Compose inicia o Postgres automaticamente)
```bash
./gradlew bootRun
```

### 2. Stack completa em containers (API + PostgreSQL)
```bash
docker compose --profile full up --build
```

Verifique o health check em:
- `http://localhost:8080/actuator/health`

## Deploy no Render

### Opção 1: Blueprint (`render.yaml`) — Recomendado
1. Suba este repositório para o GitHub/GitLab.
2. No painel do Render, clique em **New +** -> **Blueprint**.
3. Conecte o repositório; o Render detectará automaticamente o arquivo `render.yaml`, criará o banco PostgreSQL (`doisprimos-db`) e o serviço web Docker (`doisprimos-api`) com health check em `/actuator/health`.

### Opção 2: Manual (Web Service + PostgreSQL no Render)
1. Crie um **PostgreSQL** no Render e copie a **Internal Database URL**.
2. Crie um **Web Service** conectado ao repositório com **Language: Docker**.
3. Configure **Health Check Path** como `/actuator/health`.
4. Adicione a variável de ambiente `DATABASE_URL` com a Internal Database URL do banco (o `docker-entrypoint.sh` converte automaticamente `postgres://...` / `postgresql://...` para `SPRING_DATASOURCE_URL` JDBC e ativa o profile `prod`).

## Variáveis de ambiente suportadas
- `PORT`: porta HTTP (padrão `8080`; injetada automaticamente pelo Render).
- `SPRING_PROFILES_ACTIVE`: use `prod` em produção.
- `DATABASE_URL`: URL padrão do PostgreSQL no formato `postgres://` ou `postgresql://` (opcional se `DB_HOST`/`DB_NAME`/`DB_USER`/`DB_PASSWORD` estiverem definidos).
- `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`: parâmetros individuais do PostgreSQL usados pelo `application-prod.properties`.
- `DDL_AUTO`: estratégia Hibernate (padrão `update`).
- `CORS_ALLOWED_ORIGINS`: origens permitidas separadas por vírgula (padrão `*`).
