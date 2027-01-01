# FinanceApp

**Português** · [English](README.en.md)

Gerenciador de finanças pessoais: registre receitas e despesas, acompanhe o saldo e veja para onde vai o seu dinheiro. É formado por uma API REST em Spring Boot e uma interface em React.

![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-6DB33F?logo=springboot&logoColor=white)
![React 19](https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=black)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?logo=postgresql&logoColor=white)
![tests Playwright](https://img.shields.io/badge/tests-Playwright-2EAD33?logo=playwright&logoColor=white)

> **Status:** projeto de aprendizado, funcional de ponta a ponta.

## Sumário

- [Funcionalidades](#funcionalidades)
- [Tecnologias](#tecnologias)
- [Como executar](#como-executar)
- [Estrutura do projeto](#estrutura-do-projeto)
- [Arquitetura](#arquitetura)
- [Autenticação e segurança](#autenticação-e-segurança)
- [API](#api)
- [Telas](#telas)
- [Testes](#testes)
- [Solução de problemas](#solução-de-problemas)
- [Melhorias futuras](#melhorias-futuras)
- [Contribuição](#contribuição)
- [Licença](#licença)

## Funcionalidades

- **Contas:** cadastro, login, edição de perfil e troca de senha. Com um servidor SMTP configurado, também recuperação de senha e verificação de e-mail.
- **Transações:** criação, edição e exclusão de receitas e despesas, em 17 categorias. Cada usuário só acessa os próprios dados.
- **Painel:** saldo atual, últimos 7 dias, receitas e despesas dos últimos 6 meses, despesas do mês por categoria e transações recentes.
- **Histórico:** busca, filtros por tipo, categoria e período, e totais do resultado.
- **Segurança:** sessão guardada no banco, proteção CSRF, limite de tentativas de login e senhas com BCrypt.
- **Documentação da API:** Swagger UI em `/swagger` e OpenAPI em `/v3/api-docs`.

## Tecnologias

| Camada | Escolha |
|---|---|
| Back-end | Java 21, Spring Boot 3.5, Spring Data JPA, Spring Security e Spring Session |
| Banco de dados | PostgreSQL 16 com migrações Flyway; H2 nos testes |
| Interface | React 19, React Router 7, Axios e CSS puro |
| Testes | JUnit 5, MockMvc, Jest, Testing Library, Playwright e axe-core |
| Build | Maven (wrapper incluído) e Create React App |

## Como executar

É preciso ter JDK 21 ou mais recente, Node.js com npm e PostgreSQL ou Docker. O Maven não precisa ser instalado, pois o projeto inclui o wrapper.

```bash
git clone https://github.com/maria-brito15/FinanceApp.git
cd FinanceApp
cp .env.example .env                              # depois, edite DB_PASSWORD
cp frontend/.env.example frontend/.env.local      # opcional: só para mudar o endereço da API
(cd frontend && npm ci)
docker compose up -d db                           # PostgreSQL com o banco financeapp
```

Para usar um PostgreSQL já instalado, crie um banco chamado `financeapp` e um usuário igual ao do `.env`. O Flyway cria as tabelas na primeira execução, e as 17 categorias são cadastradas automaticamente. Veja [docs/database.md](docs/database.md).

```bash
# Terminal 1: API em http://localhost:8080
set -a; source .env; set +a
cd backend && ./mvnw spring-boot:run

# Terminal 2: interface em http://localhost:3000
cd frontend && npm start
```

Para gerar a versão de produção da interface, rode `npm run build` em `frontend/`.

### Variáveis de ambiente

| Variável | Obrigatória | Padrão | Uso |
|---|---|---|---|
| `DB_USERNAME`, `DB_PASSWORD` | sim | – | Usuário e senha do banco |
| `DB_URL` | não | `jdbc:postgresql://localhost:5432/financeapp` | Endereço do banco |
| `CORS_ALLOWED_ORIGINS` | não | `http://localhost:3000` | Origens que podem chamar a API, separadas por vírgula |
| `SESSION_TIMEOUT` | não | `7d` | Tempo de inatividade da sessão |
| `MAX_FAILED_LOGINS` | não | `5` | Falhas de login por e-mail e endereço antes do bloqueio |
| `MAX_FAILED_LOGINS_PER_ADDRESS` | não | `20` | Falhas de login por endereço antes do bloqueio |
| `LOGIN_LOCK_MINUTES` | não | `15` | Duração do bloqueio |
| `FRONTEND_URL` | não | `http://localhost:3000` | Endereço usado nos links dos e-mails |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` | não | – / `587` / – / – / `no-reply@financeapp.local` | Servidor SMTP. **Sem `MAIL_HOST`, nenhum e-mail é enviado:** as contas já começam verificadas e não há recuperação de senha |
| `MAIL_SMTP_AUTH`, `MAIL_STARTTLS` | não | `true` | Opções do SMTP |
| `REQUIRE_EMAIL_VERIFICATION` | não | `false` | Exige e-mail confirmado para o login, quando há SMTP |
| `SESSION_COOKIE_SECURE` | não | `false` | Use `true` com HTTPS |
| `JPA_SHOW_SQL` | não | `false` | Mostra o SQL no log |

A interface lê `REACT_APP_API_URL`, com padrão `http://localhost:8080`. **Nunca envie o `.env` ao repositório.**

## Estrutura do projeto

```
FinanceApp/
├── backend/                      aplicação Spring Boot (Maven)
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/financeapp/financeapp/
│       │   ├── config/           segurança (sessão, CSRF, CORS), senhas e relógio
│       │   ├── controller/       rotas REST (/auth, /api/...)
│       │   ├── dto/              dados de entrada e saída, com validação
│       │   ├── exception/        exceções e tratamento global de erros
│       │   ├── models/           entidades JPA e o enum TransactionType
│       │   ├── repository/       repositórios Spring Data (consultas por dono)
│       │   ├── security/         criação da sessão, usuário autenticado e filtro CSRF
│       │   ├── seeders/          categorias criadas na primeira execução
│       │   └── service/          regras de negócio
│       ├── main/resources/application.properties
│       ├── main/resources/db/migration/   migrações Flyway (V1 base, V2 sessões, V3 tokens)
│       └── test/                 testes de unidade e de integração (H2)
├── frontend/                     aplicação React
│   └── src/{components,context,pages,services,styles,utils}
├── e2e/                          testes ponta a ponta e de acessibilidade
├── docs/                         arquitetura, banco, API, desenvolvimento e interface
├── docker-compose.yml            PostgreSQL para desenvolvimento
├── .env.example                  modelo das variáveis de ambiente
├── CONTRIBUTING.md
└── CHANGELOG.md
```

## Arquitetura

```mermaid
flowchart LR
    SPA["React SPA<br/>(localhost:3000)"] -- "JSON via HTTP<br/>JSESSIONID + X-XSRF-TOKEN" --> SEC
    subgraph API["Spring Boot API (localhost:8080)"]
        SEC["Filtros de segurança<br/>CORS · CSRF · sessão"] --> C["Controllers"]
        C --> S["Services"]
        S --> R["Repositories (Spring Data JPA)"]
    end
    R --> DB[("PostgreSQL")]
```

Os controllers só tratam do HTTP, os services concentram as regras de negócio e os repositories cuidam dos dados. Mais detalhes em [docs/architecture.md](docs/architecture.md).

## Autenticação e segurança

- **Login:** a sessão fica no banco, e o navegador guarda só o cookie `JSESSIONID` (`HttpOnly`, `SameSite=Lax`). O identificador muda a cada login e é invalidado no logout.
- **Limite de tentativas:** depois de 5 falhas para o mesmo e-mail e endereço, ou 20 para o mesmo endereço, o login responde `429` por 15 minutos.
- **Senhas:** trocar ou redefinir a senha encerra as outras sessões. Os links enviados por e-mail têm uso único, expiram (1 h ou 24 h) e são guardados só como hash SHA-256.
- **Permissões:** o dono de uma transação vem sempre da sessão. Transações de outros usuários respondem `404`.
- **CSRF:** as requisições de escrita precisam enviar o valor do cookie `XSRF-TOKEN` no cabeçalho `X-XSRF-TOKEN`.
- **Erros:** seguem o formato `{"error": "...", "fieldErrors": {...}}`, sem detalhes internos.
- **Limitações:** a contagem de tentativas fica em memória, por instância. O envio de e-mail só foi testado com um simulador, não com um servidor SMTP real.

## API

Rotas em JSON. Os detalhes estão em [docs/api-reference.md](docs/api-reference.md).

| Método e rota | Login | Uso |
|---|---|---|
| `POST /auth/register` | Não | Cria uma conta |
| `POST /auth/login` | Não | Inicia a sessão |
| `POST /auth/logout` | Sim | Encerra a sessão |
| `POST /auth/forgot-password` | Não | Envia o link de recuperação (sempre `202`) |
| `POST /auth/reset-password` | Não | Define uma nova senha pelo link |
| `POST /auth/verify-email` | Não | Confirma o e-mail pelo link |
| `GET /auth/me` | Sim | Usuário atual |
| `POST /api/user/edit` | Sim | Altera nome de usuário e e-mail |
| `POST /api/user/password` | Sim | Troca a senha |
| `POST /api/user/resend-verification` | Sim | Reenvia o e-mail de verificação |
| `GET /api/categories` | Sim | Lista as categorias |
| `GET /api/transactions` | Sim | Lista as transações do usuário |
| `GET /api/transactions/summary` | Sim | Dados do painel |
| `POST /api/transactions` | Sim | Cria uma transação |
| `PUT /api/transactions/{id}` | Sim | Altera uma transação |
| `DELETE /api/transactions/{id}` | Sim | Exclui uma transação |

## Telas

| Rota | Tela |
|---|---|
| `/login`, `/register`, `/forgot-password` | Acesso à conta |
| `/reset-password`, `/verify-email` | Abertas pelos links dos e-mails |
| `/dashboard` | Saldo, gráficos e transações recentes |
| `/history` | Lista de transações com busca e filtros |
| `/profile` | Dados da conta e troca de senha |

O menu lateral vira uma gaveta em tablets e celulares, e a tabela de transações vira uma lista de cartões. Veja [docs/frontend.md](docs/frontend.md).

## Testes

```bash
cd backend && ./mvnw test                            # 37 testes, sem banco externo
cd frontend && CI=true npm test -- --watchAll=false  # 33 testes de unidade e de componentes
cd e2e && npm install && node run.mjs                # 31 verificações no navegador (requer a aplicação em execução)
```

Veja o que cada suíte cobre em [docs/development.md](docs/development.md).

## Solução de problemas

| Sintoma | Causa e solução |
|---|---|
| `Connection refused` ao iniciar a API | O PostgreSQL está parado ou `DB_URL` está errada. Rode `docker compose up -d db`. |
| `password authentication failed for user "${DB_USERNAME}"` | As variáveis não foram carregadas no terminal: `set -a; source .env; set +a`. Com o usuário real na mensagem, as credenciais estão erradas. |
| O login funciona, mas o resto responde `401` ou `403` | A origem da interface não está em `CORS_ALLOWED_ORIGINS`, ou os cookies estão bloqueados. |
| `403 Requisição não autorizada` com curl | Falta o cabeçalho `X-XSRF-TOKEN`. |
| `./mvnw: Permission denied` | `chmod +x backend/mvnw` |
| Porta 5432, 8080 ou 3000 em uso | Encerre o outro programa ou mude a porta. |
| `429` no login | Muitas tentativas. Aguarde 15 minutos. |
| `Schema-validation: missing table/column` | O banco está diferente do esperado. Compare com [docs/database.md](docs/database.md). |
| `Migrations have failed validation` | Uma migração já aplicada foi editada. Crie uma nova em vez de alterar a antiga. |
| E-mails não chegam | `MAIL_HOST` não foi definido ou os dados do SMTP estão errados. |

## Melhorias futuras

- Teste de envio com um servidor SMTP real e e-mails em HTML
- Limite de tentativas compartilhado entre instâncias
- Paginação e filtros de transações no servidor
- Categorias e orçamentos por usuário
- Testes manuais com leitor de tela

## Contribuição

Veja [CONTRIBUTING.md](CONTRIBUTING.md). As mudanças estão em [CHANGELOG.md](CHANGELOG.md).

## Licença

Nenhuma licença foi definida ainda. Todos os direitos são reservados.

---

Desenvolvido por [Duda P. Brito](https://dudabrito.netlify.app/)

Se este projeto te ajudou, [me paga um café no Ko-fi](https://ko-fi.com/dudapbrt) ☕
