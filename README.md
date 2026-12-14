# 2 Primos API

API REST desenvolvida em Spring Boot (Java 21) com PostgreSQL para gerenciamento de catálogo de produtos, pedidos e configuração da loja.

## URL Base

- **Local:** `http://localhost:8080` (ou a porta definida na variável `PORT`)
- **Produção (Render):** `https://<seu-servico>.onrender.com`

---

## Ambiente Local (`sandbox`)

Para testar localmente com um banco PostgreSQL local e credenciais do proprietário definidas em `application-sandbox.properties`:

```bash
# Subir o banco local (ou usar um PostgreSQL local na porta 5432)
docker compose up -d postgres

# Rodar a API no perfil sandbox
./gradlew bootRun --args="--spring.profiles.active=sandbox"
```

Credenciais padrão do perfil `sandbox` (sobrescritas por `ADMIN_EMAIL` e `ADMIN_PASSWORD`, se definidos no ambiente):
- **E-mail:** `dono@2primos.local`
- **Senha:** `2primos123`

Ou suba banco + API juntos via Docker:
```bash
docker compose --profile full up --build
```

---

## Autenticação e Controle de Acesso

A API utiliza autenticação stateless com **JWT** para o usuário administrador único (configurado pelas variáveis de ambiente `ADMIN_EMAIL`, `ADMIN_PASSWORD` e `JWT_SECRET`).

- **Rotas Públicas:** podem ser acessadas pelo app do cardápio sem login.
- **Rotas Admin (JWT):** exigem o cabeçalho `Authorization: Bearer <token>` obtido em `POST /api/auth/login`.

---

## Rotas da API

### 1. Autenticação (`/api/auth`)

| Método | Rota | Descrição | Acesso | Status de Sucesso |
| --- | --- | --- | --- | --- |
| `POST` | `/api/auth/login` | Autentica o usuário administrador único (definido via variáveis de ambiente) e retorna o token JWT. | Pública | `200 OK` |
| `GET` | `/api/auth/me` | Verifica se o token JWT atual é válido e retorna os dados do administrador autenticado. | Admin (JWT) | `200 OK` |

#### Exemplo de requisição — `POST /api/auth/login`

```json
{
  "email": "admin@2primos.com",
  "password": "sua-senha-secreta"
}
```

#### Exemplo de resposta — `POST /api/auth/login`

```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "tokenType": "Bearer",
  "expiresIn": 86400
}
```

---

### 2. Produtos (`/api/products`)

| Método | Rota | Descrição | Acesso | Status de Sucesso |
| --- | --- | --- | --- | --- |
| `GET` | `/api/products` | Lista todos os produtos. Aceita o filtro opcional `?available=true` para retornar apenas produtos disponíveis. | Pública | `200 OK` |
| `GET` | `/api/products/{id}` | Busca um produto pelo ID. | Pública | `200 OK` |
| `POST` | `/api/products` | Cadastra um novo produto. | Admin (JWT) | `201 Created` |
| `PUT` | `/api/products/{id}` | Atualiza os dados de um produto existente. | Admin (JWT) | `200 OK` |
| `PATCH` | `/api/products/{id}/availability` | Altera apenas a disponibilidade (`available`) do produto. | Admin (JWT) | `200 OK` |
| `DELETE` | `/api/products/{id}` | Remove um produto (retorna `409 Conflict` se já estiver vinculado a algum pedido). | Admin (JWT) | `204 No Content` |

#### Exemplo de requisição — `POST /api/products` e `PUT /api/products/{id}`

```json
{
  "name": "X-Burger Artesanal",
  "description": "Pão brioche, hambúrguer 180g e queijo cheddar",
  "price": 28.90,
  "imageUrl": "https://exemplo.com/xburger.png",
  "available": true
}
```

- `name` (obrigatório, único)
- `description` (opcional, máximo 500 caracteres)
- `price` (obrigatório, maior ou igual a `0`)
- `imageUrl` (opcional)
- `available` (opcional no `POST`, padrão `true`)

#### Exemplo de requisição — `PATCH /api/products/{id}/availability`

```json
{
  "available": false
}
```

#### Exemplo de resposta — Produto

```json
{
  "id": 1,
  "name": "X-Burger Artesanal",
  "description": "Pão brioche, hambúrguer 180g e queijo cheddar",
  "price": 28.90,
  "imageUrl": "https://exemplo.com/xburger.png",
  "available": true
}
```

---

### 3. Pedidos (`/api/orders`)

| Método | Rota | Descrição | Acesso | Status de Sucesso |
| --- | --- | --- | --- | --- |
| `GET` | `/api/orders` | Lista os pedidos do mais recente para o mais antigo. Aceita filtros opcionais `?status=PENDING` e `?limit=20`. | Admin (JWT) | `200 OK` |
| `GET` | `/api/orders/summary` | Retorna o resumo de vendas (quantidade por status, faturamento total, entregue e do dia). | Admin (JWT) | `200 OK` |
| `GET` | `/api/orders/{id}` | Busca um pedido pelo ID com seus respectivos itens e dados do cliente. | Admin (JWT) | `200 OK` |
| `POST` | `/api/orders` | Cria um novo pedido com cálculo automático de subtotais e total (incluindo a taxa de entrega). | Pública | `201 Created` |
| `PATCH` | `/api/orders/{id}/status` | Atualiza o status do pedido. | Admin (JWT) | `200 OK` |

#### Regras de negócio aplicadas em `POST /api/orders`

- A loja precisa estar aberta (`isOpen = true` em `StoreConfig`), caso contrário retorna `422 Unprocessable Content`.
- Todos os produtos informados em `items` precisam existir e estar disponíveis (`available = true`).
- O preço unitário (`unitPrice`) é obtido diretamente do produto cadastrado no servidor, ignorando manipulações externas.
- O campo `total` é calculado automaticamente somando os subtotais de cada item (`unitPrice * quantity`) + `deliveryFee` da loja.
- O pedido é criado inicialmente com `status = PENDING`.

#### Regras de negócio aplicadas em `PATCH /api/orders/{id}/status`

- Valores aceitos para `status`: `PENDING`, `CONFIRMED`, `DELIVERED`, `CANCELED`.
- Pedidos já finalizados (`DELIVERED`) ou cancelados (`CANCELED`) não podem ter o status alterado (`422 Unprocessable Content`).

#### Exemplo de requisição — `POST /api/orders`

```json
{
  "customerName": "Maria Silva",
  "customerPhone": "11999999999",
  "address": "Rua das Flores, 123 - Centro",
  "paymentMethod": "PIX",
  "items": [
    {
      "productId": 1,
      "quantity": 2
    }
  ]
}
```

- `paymentMethod`: `PIX`, `CASH` ou `CARD`.

#### Exemplo de requisição — `PATCH /api/orders/{id}/status`

```json
{
  "status": "CONFIRMED"
}
```

#### Exemplo de resposta — Pedido

```json
{
  "id": 1,
  "customerName": "Maria Silva",
  "customerPhone": "11999999999",
  "address": "Rua das Flores, 123 - Centro",
  "paymentMethod": "PIX",
  "status": "PENDING",
  "total": 62.80,
  "createdAt": "2026-12-07T15:25:00.123456",
  "items": [
    {
      "id": 1,
      "productId": 1,
      "productName": "X-Burger Artesanal",
      "quantity": 2,
      "unitPrice": 28.90,
      "subtotal": 57.80
    }
  ]
}
```

#### Exemplo de resposta — `GET /api/orders/summary`

```json
{
  "totalOrders": 12,
  "pendingOrders": 2,
  "confirmedOrders": 3,
  "deliveredOrders": 6,
  "canceledOrders": 1,
  "totalRevenue": 680.50,
  "deliveredRevenue": 410.00,
  "todayOrders": 4,
  "todayRevenue": 215.00
}
```

---

### 4. Configuração da Loja (`/api/store-config`)

| Método | Rota | Descrição | Acesso | Status de Sucesso |
| --- | --- | --- | --- | --- |
| `GET` | `/api/store-config` | Retorna a configuração atual da loja (cria a configuração padrão `isOpen: true, deliveryFee: 0.00` na primeira consulta). | Pública | `200 OK` |
| `PUT` | `/api/store-config` | Atualiza o status de abertura e a taxa de entrega da loja. | Admin (JWT) | `200 OK` |

#### Exemplo de requisição — `PUT /api/store-config`

```json
{
  "isOpen": true,
  "deliveryFee": 5.00
}
```

#### Exemplo de resposta — Configuração da Loja

```json
{
  "id": 1,
  "isOpen": true,
  "deliveryFee": 5.00
}
```

---

### 5. Monitoramento e Saúde (Spring Boot Actuator)

| Método | Rota | Descrição | Acesso | Status de Sucesso |
| --- | --- | --- | --- | --- |
| `GET` | `/actuator/health` | Verifica a saúde da API e a conexão com o banco de dados (usado pelo Docker e Render). | Pública | `200 OK` |
| `GET` | `/actuator/health/liveness` | Probe de *liveness* da aplicação. | Pública | `200 OK` |
| `GET` | `/actuator/health/readiness` | Probe de *readiness* da aplicação. | Pública | `200 OK` |
| `GET` | `/actuator/info` | Informações gerais expostas pelo Actuator. | Pública | `200 OK` |

---

## Tratamento de Erros

As respostas de erro seguem um formato JSON padronizado:

| Status HTTP | Quando ocorre |
| --- | --- |
| `400 Bad Request` | Campos inválidos na validação (`@Valid`) ou JSON malformado. |
| `401 Unauthorized` | Credenciais inválidas no login ou token JWT ausente/inválido em rota administrativa. |
| `404 Not Found` | Produto ou pedido não encontrado pelo ID informado. |
| `409 Conflict` | Violação de integridade no banco (ex.: exclusão de produto vinculado a um pedido). |
| `422 Unprocessable Content` | Regra de negócio violada (ex.: loja fechada, produto indisponível, nome duplicado, alteração de pedido finalizado). |

```json
{
  "timestamp": "2026-12-07T15:25:00.123456",
  "status": 400,
  "error": "Bad Request",
  "message": "Erro de validação nos campos enviados",
  "fields": {
    "customerName": "O nome é obrigatório"
  }
}
```
