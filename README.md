# 🎮 GameLib

![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.5.7-brightgreen?logo=spring&logoColor=white)
![Status](https://img.shields.io/badge/status-em%20desenvolvimento-blue)
![Projeto](https://img.shields.io/badge/tipo-projeto%20pessoal-purple)

**API REST** para gerenciamento de uma biblioteca pessoal de jogos, com integração à API externa **RAWG** e persistência em banco de dados.

O projeto permite buscar jogos na RAWG, importar jogos para a biblioteca local, classificar por status, marcar favoritos e registrar uma avaliação pessoal com nota e comentário.

---

## 🚧 Status do projeto

***Projeto em desenvolvimento.***

Funcionalidades já implementadas:

- Cadastro e login com e-mail e senha.
- Biblioteca e dashboard individuais por usuário.
- Busca de jogos na API externa RAWG.
- Cadastro manual de jogos no banco local.
- Importação de jogos da RAWG com a URL da capa, quando disponível.
- Registro de horas jogadas e datas de início e conclusão.
- Listagem paginada de jogos salvos.
- Dashboard com estatísticas da biblioteca e rankings de gêneros e plataformas.
- Busca local por nome, gênero e plataforma.
- Filtro por status e favorito.
- Atualização de status e favorito.
- Avaliação pessoal com nota e comentário.
- Tratamento de erros da API.
- Documentação dos controllers com exemplos de parâmetros e respostas no Swagger/OpenAPI.
- Persistência em PostgreSQL com migrações automáticas.
- Testes automatizados de integração.

---

## 🛠️ Tecnologias utilizadas

- Java 21
- Spring Boot 3.5.7
- Spring Security, JWT e BCrypt
- Spring Web
- Spring Data JPA
- Bean Validation
- H2 Database
- PostgreSQL
- Docker Compose
- Flyway
- JUnit 5 e MockMvc
- Gradle
- Swagger/OpenAPI
- RAWG API

---

## 📁 Estrutura do projeto

```text
game-lib/
├── backend/             # API Spring Boot, Gradle e testes Java
│   ├── gradle/
│   ├── src/main/        # Código, configurações e migrações Flyway
│   ├── src/test/
│   ├── build.gradle
│   └── settings.gradle
├── frontend/            # React, TypeScript e Vite
│   ├── src/
│   ├── tests/           # Playwright
│   └── package.json
├── docker-compose.yml   # PostgreSQL
├── .env.example
└── README.md
```

Execute os comandos abaixo na raiz do repositório, onde fica o `docker-compose.yml`, salvo indicação em contrário. O Gradle Wrapper está em `backend/` e usa o JDK 21.

## ▶️ Como rodar o projeto localmente

### 1. Clonar o repositório

```bash
git clone https://github.com/brusoncini/game-lib.git
```

```bash
cd game-lib
```

### 2. Configurar a chave da RAWG

A variável de ambiente `RAWG_API_KEY` é opcional para usar a biblioteca local. Sem ela, as consultas e importações da RAWG retornam HTTP 503.

Nos perfis `dev` e `postgres`, salve `RAWG_API_KEY=sua-chave` no arquivo `.env` ao lado de `docker-compose.yml`. Reinicie a API ao alterar a chave. O frontend não precisa receber a chave.

No PowerShell, você pode configurar (temporariamente):

```powershell
$env:RAWG_API_KEY="sua-chave-da-rawg-aqui"
```

Depois rode o projeto no mesmo terminal.

### 3. Rodar o projeto

No Windows PowerShell:

```powershell
.\backend\gradlew.bat -p backend bootRun
```

Se preferir, entre em `backend/` e execute `.\gradlew.bat bootRun`. Em ambos os casos, o Gradle inicia a aplicação na raiz do repositório para encontrar `.env` e `data/gamelib.mv.db`. Na IDE, importe o projeto Gradle de `backend/` e use a raiz do repositório como diretório de trabalho de `GamelibApplication`.

A aplicação será iniciada em:

```txt
http://localhost:8080
```

---

## 🕹️ Frontend com React e TypeScript

O frontend inclui cadastro, login, biblioteca com capas, filtros, favoritos, importação da RAWG, registro de progresso, avaliações e dashboard com gráficos.

Com a API atual rodando na porta 8080, abra outro terminal na raiz do projeto. Use Node.js 22.12 ou superior.

```powershell
cd frontend
npm.cmd ci
npm.cmd run dev
```

Acesse [GameLib](http://localhost:5173). Se a API estiver em outra porta, defina `$env:API_URL="http://127.0.0.1:8081"` antes de iniciar o Vite. Use a porta da instância que contém as rotas de autenticação e dashboard.

O Vite encaminha `/api` para o Spring Boot. A chave da RAWG e as credenciais do banco ficam no backend. A sessão da interface usa o armazenamento da aba. Ao sair, o token é removido da aba.

### Build e teste de navegador

Na pasta `frontend`, execute `npm.cmd run build` para gerar `dist`. Na hospedagem, encaminhe `/api` para o backend na mesma origem.

Execute `npm.cmd test` para testar a interface com Playwright e JDK 21. O teste inicia o Spring Boot com H2 em memória na porta 18089 e o Vite na 5179. Usa Edge no Windows e Chromium nos demais sistemas.

---

## 💻 Swagger

A documentação da API pode ser acessada em:

```txt
http://localhost:8080/swagger-ui/index.html
```

O JSON da documentação fica disponível em:

```txt
http://localhost:8080/v3/api-docs
```

---

## 🔐 Cadastro e login

No Swagger, abra **Autenticação**. Crie uma conta com `POST /api/auth/cadastro` e use o mesmo corpo em `POST /api/auth/login`. Substitua os valores de exemplo por um e-mail e uma senha próprios.

```json
{
  "email": "jogador@example.com",
  "senha": "substitua-por-uma-senha-unica"
}
```

A senha deve ter pelo menos 8 caracteres e até 72 bytes em UTF-8. O cadastro retorna o ID da conta e o e-mail. O login retorna `token` e `expiraEm`.

1. Copie apenas o valor de `token`.
2. Clique em **Authorize** no Swagger, cole o token sem o prefixo `Bearer` e confirme.
3. Consulte `GET /api/jogos` e `GET /api/dashboard`. Cada conta vê apenas os próprios dados.

Em outros clientes HTTP, envie `Authorization: Bearer <token>`. Faça login novamente após uma hora. Sem autenticação, os endpoints protegidos retornam HTTP 401. Jogos de outras contas retornam HTTP 404. A chave da RAWG continua separada do login.

### Chave de assinatura

Por padrão, a aplicação gera uma chave aleatória ao iniciar. Reiniciar invalida os tokens existentes. Para manter sessões entre reinícios, configure `JWT_SECRET` com pelo menos 32 bytes aleatórios em Base64. Use uma chave exclusiva por ambiente. O perfil `postgres` também lê essa variável do `.env`. Mantenha o segredo fora do Git.

### Jogos anteriores à Sprint 3

A migração V3 preserva os jogos antigos sem atribuir um dono automaticamente. Por isso, uma conta recém-criada começa vazia. Para vincular os registros, o administrador deve confirmar o ID e o e-mail retornados pelo cadastro e conferir os jogos sem dono.

No PostgreSQL local, abra o terminal SQL:

```powershell
docker compose exec postgres psql -U gamelib -d gamelib
```

```sql
SELECT id, email FROM usuario;
SELECT id, nome FROM jogo WHERE usuario_id IS NULL;
```

O exemplo abaixo associa somente o jogo 2. Substitua os IDs e o e-mail pelos valores conferidos no seu banco.

```sql
UPDATE jogo
SET usuario_id = u.id
FROM usuario u
WHERE u.id = 1 AND u.email = 'jogador@example.com'
  AND jogo.id = 2 AND jogo.usuario_id IS NULL
RETURNING jogo.id, jogo.nome, jogo.usuario_id;
```

O perfil `dev` mantém o H2 em arquivo. O console web do H2 fica desativado.

---

## ⚠️ Status permitidos para jogos

Os status são controlados por enum. Os valores aceitos são:

```txt
QUERO_JOGAR
JOGANDO
JOGADO
ZERADO
ABANDONADO
```

---

## 📍 Endpoints principais

### 📊 Dashboard

```http
GET /api/dashboard
```

Consulte as estatísticas da biblioteca autenticada, sem precisar de uma chave da RAWG.

Exemplo de resposta para uma biblioteca com dois jogos:

```json
{
  "totalJogos": 2,
  "jogosPorStatus": {
    "QUERO_JOGAR": 0,
    "JOGANDO": 1,
    "JOGADO": 0,
    "ZERADO": 1,
    "ABANDONADO": 0
  },
  "semStatus": 0,
  "totalFavoritos": 1,
  "totalAvaliados": 2,
  "mediaAvaliacoes": 8.5,
  "totalHorasJogadas": 87.5,
  "percentualZerados": 50,
  "rankingGeneros": [
    { "nome": "RPG", "quantidade": 2 },
    { "nome": "Aventura", "quantidade": 1 }
  ],
  "rankingPlataformas": [
    { "nome": "PC", "quantidade": 2 }
  ]
}
```

- A média inclui notas zero e ignora jogos sem nota. Sem avaliações, ela retorna `null`.
- O percentual considera jogos com status `ZERADO` sobre o total da biblioteca, incluindo jogos sem status. Uma biblioteca vazia retorna 0%.
- Os rankings contam cada jogo uma vez por gênero ou plataforma, mesmo com nomes repetidos na lista separada por vírgulas. Empates seguem a ordem alfabética.

---

### RAWG API externa

#### Buscar jogos por nome

```http
GET /api/rawg/jogos?nome=minecraft
```

#### Buscar jogo da RAWG por ID

```http
GET /api/rawg/jogos/{rawgId}
```

---

### Jogos salvos no banco local

#### Listar jogos salvos

```http
GET /api/jogos
```

#### Buscar por nome, gênero e plataforma

```http
GET /api/jogos?nome=witcher&genero=RPG&plataforma=PC&page=0&size=10
```

A busca aceita partes do texto e ignora diferenças entre maiúsculas e minúsculas. Você também pode combinar esses filtros com `status` e `favorito`.

A primeira página é a `0`. Por padrão, a API retorna 10 jogos por página, em ordem crescente de ID. O parâmetro `size` aceita de 1 a 100 jogos.

#### Filtrar por status

```http
GET /api/jogos?status=ZERADO
```

#### Filtrar por favorito

```http
GET /api/jogos?favorito=true
```

#### Filtrar por status e favorito

```http
GET /api/jogos?status=ZERADO&favorito=true
```

#### Buscar jogo salvo por ID local

```http
GET /api/jogos/{id}
```

#### Salvar jogo manualmente

```http
POST /api/jogos
```

Exemplo de body:

```json
{
  "nome": "Hollow Knight",
  "genero": "Metroidvania",
  "plataforma": "PC",
  "favorito": true,
  "status": "ZERADO"
}
```

O nome é obrigatório. Você também pode enviar `capaUrl` (HTTP ou HTTPS), `horasJogadas`, `dataInicio` e `dataConclusao` no cadastro. Jogos anteriores à migração V2 começam com zero horas e sem capa ou datas.

#### Atualizar jogo completo

```http
PUT /api/jogos/{id}
```

Exemplo de body:

```json
{
  "rawgId": 9767,
  "nome": "Hollow Knight",
  "genero": "Metroidvania",
  "plataforma": "PC",
  "favorito": true,
  "status": "ZERADO",
  "notaPessoal": 10,
  "comentario": "Jogo excelente."
}
```

#### Remover jogo

```http
DELETE /api/jogos/{id}
```

---

### Importação de jogos

#### Importar jogo da RAWG para o banco local

```http
POST /api/jogos/importar/{rawgId}
```

---

### Atualizações parciais (PATCH)

#### Atualizar status

```http
PATCH /api/jogos/{id}/status?status=ZERADO
```

#### Atualizar favorito

```http
PATCH /api/jogos/{id}/favorito?favorito=true
```

#### Atualizar progresso

```http
PATCH /api/jogos/{id}/progresso
```

```json
{
  "horasJogadas": 12.5,
  "dataInicio": "2025-02-01",
  "dataConclusao": "2025-02-18"
}
```

Envie o total acumulado de horas. Por exemplo, `12.5` equivale a 12 horas e 30 minutos. O valor deve ser positivo ou zero, com até duas casas decimais.

Para somar uma sessão de uma hora e meia, envie apenas:

```json
{ "horasAdicionais": 1.5 }
```

O incremento precisa ser positivo. Envie apenas um dos campos de horas por requisição. Repetir um incremento soma a sessão novamente.

O PATCH preserva campos omitidos ou nulos. O PUT preserva a capa, o vínculo e as datas quando omitidos. Datas futuras ou conclusão anterior ao início retornam HTTP 400.

- Informar o início marca o jogo como `JOGANDO`. Se houver conclusão, prevalece `ZERADO`.
- Mudar o status para `JOGANDO` ou `ZERADO` preenche a respectiva data com o dia atual quando ausente. Uma conclusão já registrada impede a criação automática de um início posterior.
- Para corrigir um jogo antigo que já tem conclusão, use `PATCH /api/jogos/{id}/status?status=ZERADO`. A data original será mantida.

#### Vincular um jogo manual à RAWG

Busque o título em `GET /api/rawg/jogos?nome=witcher` e escolha o ID da edição correta.

```http
PATCH /api/jogos/{id}/rawg/{rawgId}
```

Use o ID local em `id` e o ID externo em `rawgId`. A operação exige `RAWG_API_KEY`, atualiza a capa quando disponível e completa gênero e plataforma se estiverem vazios. O nome, o progresso e a avaliação são preservados. Um vínculo já existente retorna HTTP 409.

#### Atualizar avaliação pessoal

```http
PATCH /api/jogos/{id}/avaliacao
```

Exemplo de body:

```json
{
  "notaPessoal": 10,
  "comentario": "Zerei e achei maravilhoso, mas difícil."
}
```

Também é possível atualizar apenas a nota:

```json
{
  "notaPessoal": 8
}
```

Ou apenas o comentário:

```json
{
  "comentario": "Gostei bastante, mas achei o começo lento."
}
```

A nota pessoal deve estar entre 0 e 10. O comentário aceita até 1000 caracteres. Dados inválidos retornam HTTP 400.

---

## 🐘 PostgreSQL e perfis de ambiente

- `dev` — perfil padrão, com H2 em arquivo.
- `postgres` — ativa o perfil `prod` e lê as credenciais do arquivo `.env`.
- `prod` — usa PostgreSQL com as variáveis `DB_URL`, `DB_USER` e `DB_PASSWORD`.
- `test` — usa H2 em memória para os testes automatizados.

Para usar o PostgreSQL localmente, copie o arquivo `.env.example` para `.env` e preencha `DB_PASSWORD`. Se você já tem um `.env`, mantenha as credenciais atuais.

Com o Docker em execução, rode na raiz do projeto:

```powershell
docker compose up -d --wait
.\backend\gradlew.bat -p backend bootRun --args="--spring.profiles.active=postgres"
```

O Flyway cria as tabelas na primeira execução. Os jogos ficam salvos no volume do Docker mesmo após reiniciar o contêiner.

---

## 🧪 Testes automatizados

Para testar a inicialização da aplicação, os filtros, a paginação, a documentação da API e o comportamento sem a chave da RAWG, execute:

```powershell
.\backend\gradlew.bat -p backend test
```

---

## 👩🏻‍💻 Feito por

Desenvolvido com ❤️ por [Bruna Soncini](https://www.linkedin.com/in/brunasoncini/).
