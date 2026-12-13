# Todo API

API REST simples em **Java + Spring Boot** com cadastro de usuário, autenticação via JWT, recuperação de senha e CRUD de tarefas (to-do list).

Projeto feito para estudo de arquitetura em camadas, princípios SOLID e design patterns básicos.

---

## Stack

| Tecnologia | Uso |
|---|---|
| Java 21 | Linguagem |
| Spring Boot 3 | Framework principal |
| Spring Security + JWT (jjwt) | Autenticação stateless |
| PostgreSQL | Banco de dados relacional |
| Spring Data JPA (Hibernate) | ORM / acesso a dados |
| Redis | Tokens de recuperação de senha (com TTL) e blacklist de JWT no logout |
| Maven | Build e dependências |

> **Nota sobre TypeORM:** TypeORM é um ORM do ecossistema TypeScript/Node. No Java, o equivalente é o **Spring Data JPA com Hibernate**, que é o que este projeto usa.

---

## Funcionalidades

- [x] Cadastro de usuário
- [x] Login (retorna access_token e refresh_token)
- [ ] Logout (invalida o token via Redis)
- [ ] Recuperação de senha (solicitar token + redefinir senha)
- [ ] CRUD de tarefas (cada usuário vê apenas as suas)

---

## Arquitetura

Arquitetura em **camadas**, organizada por **feature** (pacote por funcionalidade):

```
Controller  →  Service (interface + implementação)  →  Repository  →  Banco
   ↑                         ↑
  DTOs                    Entidades
```

| Camada | Responsabilidade |
|---|---|
| **Controller** | Recebe a requisição HTTP, valida o DTO e delega ao service. Não tem regra de negócio. |
| **Service** | Regras de negócio. Depende de interfaces, não de implementações concretas. |
| **Repository** | Acesso a dados (Spring Data JPA). |
| **DTO** | Objetos de entrada/saída da API (nunca expomos a entidade diretamente). |
| **Entity** | Mapeamento das tabelas. |

### Domínio separado da persistência (DDD simplificado)

A classe `User` (em `domain/`) é a fonte das regras de negócio e não conhece Spring nem JPA. A tabela é representada por outra classe, `UserJpaEntity`, e o `UserMapper` converte entre as duas. O service depende apenas da interface `UserRepository` (definida no domínio), implementada em `infrastructure/`.

### Design pattern principal: Repository + Service Layer

Escolhido por ser simples e muito comum em projetos Spring. O `Service` orquestra a regra de negócio e o `Repository` esconde os detalhes de persistência.

### SOLID aplicado de forma simples

| Princípio | Onde aparece |
|---|---|
| **S**ingle Responsibility | Cada classe faz uma coisa: `AuthService` autentica, `PasswordResetService` cuida da recuperação, `TaskService` cuida das tarefas. |
| **O**pen/Closed | Envio de e-mail via interface `EmailSender`: dá para trocar a implementação (log, SMTP) sem mexer no service. |
| **L**iskov Substitution | Qualquer implementação de `EmailSender` ou `TokenStore` pode substituir outra sem quebrar o código. |
| **I**nterface Segregation | Interfaces pequenas e focadas (`TokenStore`, `EmailSender`, `TaskService`). |
| **D**ependency Inversion | Services dependem de interfaces e recebem dependências por **injeção via construtor**. |

---

## Estrutura de pastas

```
src/main/java/com/example/todo/
├── TodoApplication.java
├── config/
│   ├── SecurityConfig.java
│   └── RedisConfig.java
├── common/
│   └── exception/            # exceções e handler global
├── auth/
│   ├── AuthController.java
│   ├── AuthService.java          (interface)
│   ├── AuthServiceImpl.java
│   ├── TokenProvider.java        (interface)
│   ├── JwtService.java
│   ├── AuthTokens.java
│   ├── InvalidCredentialsException.java
│   ├── JwtAuthFilter.java
│   └── dto/
├── user/
│   ├── UserService.java          (interface)
│   ├── UserServiceImpl.java
│   ├── domain/                   # regras de negócio (sem Spring/JPA)
│   │   ├── User.java
│   │   ├── UserRepository.java   (porta / interface)
│   │   └── EmailAlreadyExistsException.java
│   ├── infrastructure/           # persistência (JPA)
│   │   ├── UserJpaEntity.java
│   │   ├── UserJpaRepository.java
│   │   ├── UserMapper.java
│   │   └── UserRepositoryImpl.java
│   └── dto/
├── password/
│   ├── PasswordResetController.java
│   ├── PasswordResetService.java
│   ├── TokenStore.java           (interface)
│   ├── RedisTokenStore.java
│   ├── EmailSender.java          (interface)
│   └── LogEmailSender.java       (imprime o link no console, para dev)
└── task/
    ├── Task.java
    ├── TaskRepository.java
    ├── TaskService.java
    ├── TaskController.java
    └── dto/
```

---

## Endpoints planejados

### Autenticação

| Método | Rota | Descrição | Auth |
|---|---|---|---|
| POST | `/api/auth/register` | Cadastra usuário | Não |
| POST | `/api/auth/login` | Retorna JWT | Não |
| POST | `/api/auth/logout` | Invalida o JWT atual | Sim |
| POST | `/api/auth/forgot-password` | Gera token de recuperação e envia e-mail | Não |
| POST | `/api/auth/reset-password` | Redefine a senha usando o token | Não |

### Tarefas

| Método | Rota | Descrição | Auth |
|---|---|---|---|
| GET | `/api/tasks` | Lista tarefas do usuário | Sim |
| GET | `/api/tasks/{id}` | Busca uma tarefa | Sim |
| POST | `/api/tasks` | Cria tarefa | Sim |
| PUT | `/api/tasks/{id}` | Atualiza tarefa | Sim |
| PATCH | `/api/tasks/{id}/complete` | Marca como concluída | Sim |
| DELETE | `/api/tasks/{id}` | Remove tarefa | Sim |

---

## Autenticação com JWT

`POST /api/auth/login`

```json
// request
{ "email": "maria@email.com", "password": "12345678" }

// response 200
{
  "accessToken": "eyJ...",
  "refreshToken": "eyJ...",
  "tokenType": "Bearer",
  "expiresIn": 900
}
```

| Token | Expiração | Para que serve |
|---|---|---|
| `access_token` | 15 minutos | Enviado no header `Authorization: Bearer <token>` para acessar as rotas protegidas. |
| `refresh_token` | 7 dias | Usado apenas para pedir um novo `access_token` quando o atual expira. Não é enviado em todas as requisições. |

A cada login são gravados no banco o `access_token`, o `refresh_token` e o `dt_last_login` (timestamp do momento do login). Credenciais inválidas retornam `401` com mensagem genérica, sem revelar se o e-mail existe.

---

## Fluxo de recuperação de senha

1. `POST /forgot-password` com o e-mail.
2. O service gera um token aleatório (UUID) e o salva no **Redis** com **TTL de 15 min** (`reset:{token} → userId`).
3. O token é enviado por e-mail (em dev, apenas impresso no log).
4. `POST /reset-password` com `token` + `newPassword`.
5. O service busca o token no Redis, atualiza a senha (hash BCrypt) e **apaga o token** (uso único).

> Por segurança, `forgot-password` sempre responde `200`, exista ou não o e-mail, para não revelar quais e-mails estão cadastrados.

---

## Modelo de dados

**users**: `id (UUID)`, `name`, `email (único)`, `password_hash`, `created_at`, `access_token` (nullable), `refresh_token` (nullable), `dt_last_login` (nullable)

**tasks**: `id (UUID)`, `title`, `description`, `completed`, `due_date`, `user_id (FK)`, `created_at`, `updated_at`

---

## Como rodar

### Pré-requisitos

- Java 21+
- Maven 3.9+
- PostgreSQL e Redis rodando (ou Docker)

### Variáveis de ambiente

Copie `.env.example` para `.env` e preencha os valores. A aplicação lê o `.env` automaticamente da raiz do projeto.

```bash
cp .env.example .env
```

| Variável | Exemplo |
|---|---|
| `DATABASE_URL` | `jdbc:postgresql://localhost:5432/todo` |
| `DB_USER` | `postgres` |
| `DB_PASSWORD` | `postgres` |
| `REDIS_HOST` | `localhost` |
| `REDIS_PORT` | `6379` |
| `JWT_SECRET` | string aleatória com 32+ caracteres (`openssl rand -base64 48`) |

### Baixar dependências e executar

```bash
mvn dependency:resolve   # baixa as dependências
mvn spring-boot:run      # sobe a aplicação
mvn test                              # roda todos os testes (unitários, integração e E2E)
mvn test -DexcludedGroups=e2e         # roda tudo, exceto os E2E
mvn test -Dgroups=e2e                 # roda apenas os testes E2E
```

---

## Rodando com Docker

```bash
cp .env.example .env          # ajuste DB_USER e DB_PASSWORD
docker compose up --build     # sobe API + PostgreSQL + Redis
```

- API: http://localhost:8080
- O banco (`DB_NAME`, padrão `todo`) é criado automaticamente na primeira subida.
- Os dados ficam no volume `postgres_data`. Para apagar tudo: `docker compose down -v`.

Teste rápido:

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name":"Maria","email":"maria@email.com","password":"12345678"}'
```

---

## Roadmap

1. [x] Planejamento e README
2. [x] `pom.xml` e dependências
3. [x] `docker-compose.yml` (API + Postgres + Redis)
4. [x] Módulo `user` + cadastro
5. [x] Módulo `auth`: login com JWT (filtro de autorização e logout pendentes)
6. [ ] Módulo `task`
7. [ ] Módulo `password` (recuperação com Redis)
8. [x] Tratamento global de erros (parcial)
9. [ ] Testes unitários dos services
10. [ ] Documentação OpenAPI (Swagger)

---

## Licença

MIT
