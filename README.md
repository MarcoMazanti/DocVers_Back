# DocVers - API de Documentação

> API REST para cadastrar, versionar e organizar a documentação de instituições (Matrizes e Polos).

![Java](https://img.shields.io/badge/Java-17-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.1-brightgreen)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-banco-blue)

## Sobre o projeto

O DocVers é o back-end de um sistema de gerenciamento de documentações, oferecido como SaaS. Cada **Instituição** é uma **Matriz** ou um **Polo** de uma Matriz. O Polo cria e mantém seus documentos; a Matriz enxerga os documentos dos seus Polos; e um Polo só enxerga documento de outro Polo da mesma Matriz quando o documento é marcado como público.

### Problema

Escolas e instituições de ensino precisam fornecer e armazenar documentos, como slides de aula, revisões e tarefas, para apoiar o estudo dentro e fora da sala de aula. Na prática, as informações circulam de forma dispersa entre instituição, professores e alunos, o que dificulta o acesso e a organização. O DocVers propõe centralizar essa documentação em uma única plataforma, com estrutura de Matriz e Polos, versionamento, tags e integração via API.

### Contexto acadêmico

Projeto desenvolvido como Trabalho de Graduação do curso superior de **Análise e Desenvolvimento de Sistemas** da **Faculdade de Tecnologia de Ourinhos (FATEC Ourinhos)**.

O front-end está em [GDefalt/docvers](https://github.com/GDefalt/docvers).

## Funcionalidades

- Cadastro de Matrizes (ação interna) e de Polos.
- Autenticação por `client_id` e `client_secret`, com geração de novas credenciais.
- Login por CNPJ e senha, e redefinição de senha.
- **DocInfo**: centro de informações de um documento (nome, versão máxima, visibilidade, tags).
- **Documentação**: versões de um DocInfo, com texto (`REGISTRO_INTERNO`) ou arquivo (`WORD`, `EXCEL`, `PDF`, `TXT`).
- **Tags** gerenciadas pela Matriz e usadas por seus Polos.
- Regras de acesso entre Matriz, Polo e Polos irmãos.

## Tecnologias

| Camada | Tecnologia |
|---|---|
| Linguagem | Java 17 |
| Framework | Spring Boot 4.1.1 (Web MVC, Data JPA, Validation) |
| Banco de dados | PostgreSQL |
| Segurança | BCrypt (`spring-security-crypto`) e Passay (geração de senhas e tokens) |
| Configuração | `dotenv-java` (arquivo `.env`) |
| Testes | JUnit 6 e Mockito |

## Arquitetura

```
src/main/java/tg/DocVers
├── Configurations   # WebConfig e interceptors de autenticação
├── Controller       # Endpoints REST (+ Advice: erros e envelope de resposta)
├── DTO              # Objetos de entrada e saída
├── Entity           # Entidades JPA
├── Exception        # Exceções de negócio
├── Repository       # Spring Data JPA
├── Security         # Hash e geração de tokens
└── Service          # Regras de negócio
```

## Variáveis de ambiente

Crie um arquivo `.env` na raiz do projeto (ele **não deve ser versionado**: confirme que está no `.gitignore`).

```env
BANCO_URL=jdbc:postgresql://localhost:5432/docvers
BANCO_USERNAME=postgres
BANCO_PASSWORD=sua_senha
SERVER_PORT=8080
INTERNAL_ID=id_interno_do_sistema
INTERNAL_SECRET=segredo_interno_do_sistema
```

| Variável | Obrigatória | Descrição |
|---|---|---|
| `BANCO_URL` | Sim | URL JDBC do PostgreSQL |
| `BANCO_USERNAME` | Sim | Usuário do banco |
| `BANCO_PASSWORD` | Sim | Senha do banco |
| `SERVER_PORT` | Não | Porta HTTP (padrão `8080`) |
| `INTERNAL_ID` | Sim | `client_id` das ações internas do sistema |
| `INTERNAL_SECRET` | Sim | `client_secret` das ações internas do sistema |

## Autenticação

Todas as rotas exigem dois headers:

| Header | Descrição |
|---|---|
| `client_id` | Identificador público da instituição |
| `client_secret` | Segredo da instituição (guardado com hash BCrypt) |

As credenciais de uma instituição são geradas em `POST /api/instituicao/reset/secret`. O segredo só é
exibido nessa resposta, então guarde-o. A rota `POST /api/instituicao/create/matriz` aceita **somente**
as credenciais internas (`INTERNAL_ID` e `INTERNAL_SECRET`).

Exemplo:

```bash
curl http://localhost:8080/api/docInfo/all \
  -H "client_id: SEU_CLIENT_ID" \
  -H "client_secret: SEU_CLIENT_SECRET"
```

O cliente **nunca envia o id da instituição**: ele é resolvido a partir das credenciais.

## Endpoints

### Instituição - `/api/instituicao`

| Método | Rota | Descrição |
|---|---|---|
| GET | `/polo/{idAlvo}` | Consulta um Polo (somente a Matriz dele) |
| POST | `/create` | Cria um Polo |
| POST | `/create/matriz` | Cria uma Matriz (somente credenciais internas) |
| POST | `/login` | Login por CNPJ e senha |
| POST | `/reset/senha` | Redefine a senha |
| POST | `/reset/secret` | Gera novas credenciais |

### DocInfo - `/api/docInfo`

| Método | Rota | Descrição |
|---|---|---|
| GET | `/all` | Lista os DocInfos da instituição |
| GET | `/{idDoc}` | Consulta um DocInfo |
| GET | `/{idDoc}/all` | DocInfo com todas as versões |
| GET | `/{idDoc}/versao{versao}` | DocInfo com uma versão |
| POST | `/create?nome=` | Cria um DocInfo |
| PUT | `/update/{idDoc}?nome=` | Renomeia |
| DELETE | `/{idDoc}` | Exclui o DocInfo e suas versões |

### Documentação - `/api/documentacao`

| Método | Rota | Descrição |
|---|---|---|
| GET | `/{id}` | Consulta uma documentação |
| GET | `/list/{idDocInfo}` | Lista as versões de um DocInfo |
| GET | `/doc/{nomeArquivo}` | Baixa o arquivo (depende do Docker) |
| POST | `/create/full` | Cria DocInfo e a primeira versão (`multipart/form-data`) |
| POST | `/create` | Cria uma nova versão (`multipart/form-data`) |
| DELETE | `/{idDocInfo}` | Exclui versões (corpo: lista de UUIDs) |

### Tags - `/api/tags`

| Método | Rota | Descrição |
|---|---|---|
| GET | `/` | Lista as tags da instituição |
| GET | `/{id}` | Consulta uma tag |
| GET | `/byDocInfo/{idDocInfo}` | Tags de um DocInfo |
| POST | `/` | Cria uma tag (somente Matriz) |
| PUT | `/{id}/{tag}` | Altera o texto da tag (somente Matriz) |
| DELETE | `/{id}` | Exclui a tag (somente Matriz) |

## Formato das respostas

Toda resposta com corpo usa o mesmo envelope:

```json
{
  "status": 200,
  "path": "/api/docInfo/10",
  "success": true,
  "quantity": 1,
  "itens": [ { "id": 10, "nome": "Manual de Integração" } ]
}
```

Em erro, `success` é `false` e o detalhe vem em `errors`:

```json
{
  "status": 404,
  "path": "/api/docInfo/99",
  "success": false,
  "errors": {
    "status": 404,
    "message": "Não foi encontrado nenhuma informação de documentação com o ID informado.",
    "hour": "2026-12-06T17:50:00"
  }
}
```

| HTTP | Quando |
|---|---|
| 400 | Dados ausentes ou inválidos |
| 401 | Credenciais inválidas ou regra de acesso violada |
| 404 | Registro não encontrado |
| 500 | Erro ao tratar arquivo ou erro interno |

## Testes

Os testes unitários ficam em `src/test/java/tg/DocVers` e usam JUnit e Mockito, separados por service
(`InstituicaoService`, `TagService`, `DocInfoService`, `DocumentacaoService`, `DocFileService`).

## Estado do desenvolvimento

- [x] Instituições, credenciais e login
- [x] DocInfo
- [x] Tags
- [X] Integração com o Docker (envio, download e exclusão de arquivos)
- [x] Testes de interceptors e controllers

## Fluxo de branches

| Branch | Uso |
|---|---|
| `dev` | Desenvolvimento |
| `homolog` | Validação antes de ir para produção |
| `prod` | Produção |