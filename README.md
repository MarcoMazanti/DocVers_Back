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
- **DocInfo**: centro de informações de um documento (nome, versão máxima, visibilidade, tags).
- **Documentação**: versões de um DocInfo, com texto (`REGISTRO_INTERNO`) ou arquivo (`WORD`, `EXCEL`, `PDF`).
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

## Executar com Docker

1. Copie `../.env.example` para `../.env` e preencha os segredos.
2. Na raiz do repositório, execute `docker compose up --build`.

O Compose inicia a API, o PostgreSQL e dois volumes persistentes: `docvers-database` e `docvers-documents`. Os arquivos ficam em `/app/uploads` no contêiner e são configuráveis por `STORAGE_DIR`.

## Variáveis de ambiente

Crie um arquivo `.env` na raiz do projeto (ele **não deve ser versionado**: confirme que está no `.gitignore`).

```env
BANCO_URL=jdbc:postgresql://doc-vers-db:5432/documentacao
BANCO_USERNAME=postgres
BANCO_PASSWORD=troque_esta_senha
SERVER_PORT=8080
INTERNAL_ID=id_interno_da_api_2
INTERNAL_SECRET=segredo_interno_da_api_2
STORAGE_DIR=/app/uploads
```

| Variável | Obrigatória | Descrição |
|---|---|---|
| `BANCO_URL` | Sim | URL JDBC do PostgreSQL |
| `BANCO_USERNAME` | Sim | Usuário do banco |
| `BANCO_PASSWORD` | Sim | Senha do banco |
| `SERVER_PORT` | Não | Porta HTTP (padrão `8080`) |
| `INTERNAL_ID` | Sim | `client_id` das ações internas do sistema |
| `INTERNAL_SECRET` | Sim | `client_secret` das ações internas do sistema |
| `STORAGE_DIR` | Não | Diretório dos arquivos (padrão: `/app/uploads`) |

`spring.jpa.open-in-view` está desativado. Esta API mantém `Instituicao` e `Contrato` compatíveis com a API de contas que compartilha o banco; o dono do schema deve ser definido antes de produção. Para esta entrega, a API de contas usa `ddl-auto=update`.

## Autenticação e contrato

Todas as rotas, exceto as que são exclusivamente internas, usam os headers abaixo. A instituição autenticada é determinada no servidor; o navegador não informa o ID da instituição.

| Header | Descrição |
|---|---|
| `client_id` | Identificador público da instituição |
| `client_secret` | Segredo da instituição, armazenado como hash BCrypt |

As credenciais de uma instituição são geradas em `POST /api/instituicao/reset/secret`. O segredo é exibido apenas nessa resposta, portanto deve ser guardado pelo cliente.

O contrato da matriz precisa estar `ATIVO`, ou `CANCELADO` ainda dentro de `dataFim`; caso contrário a API devolve `403` com `code: CONTRATO_INATIVO`.

As credenciais internas podem incluir `id_instituicao` para atuar em nome de uma instituição validada. Esse header deve ser inserido pela API 2 a partir da sessão dela, nunca repassado do navegador. Sem ele, a chamada é puramente interna (`idInstituicao=0`). A criação de matriz aceita somente as credenciais internas.

## Endpoints

### Instituição — `/api/instituicao`

| Método | Rota | Descrição |
|---|---|---|
| GET | `/polo/{idAlvo}` | Consulta um Polo (somente a Matriz dele) |
| POST | `/create` | Cria um Polo |
| POST | `/create/matriz` | Cria uma Matriz (somente credenciais internas) |
| POST | `/reset/secret` | Gera novas credenciais |

### DocInfo — `/api/docInfo`

| Método | Rota | Descrição |
|---|---|---|
| GET | `/all` | Lista os DocInfos visíveis para a instituição |
| GET | `/{idDoc}` | Consulta um DocInfo |
| GET | `/{idDoc}/all` | DocInfo com todas as versões |
| GET | `/{idDoc}/versao{versao}` | DocInfo com uma versão |
| POST | `/create?nome=` | Cria um DocInfo |
| PUT | `/update/{idDoc}?nome=` | Renomeia (somente dono) |
| DELETE | `/{idDoc}` | Exclui DocInfo, versões, tags e arquivos (somente dono) |

### Documentação — `/api/documentacao`

| Método | Rota | Descrição |
|---|---|---|
| GET | `/{id}` | Consulta uma documentação |
| GET | `/list/{idDocInfo}` | Lista as versões de um DocInfo |
| GET | `/doc/{idArquivo}` | Baixa o arquivo pelo UUID da documentação |
| POST | `/create/full` | Cria DocInfo e a primeira versão (`multipart/form-data`) |
| POST | `/create` | Cria uma nova versão (`multipart/form-data`) |
| DELETE | `/{idDocInfo}` | Exclui versões (corpo: lista de UUIDs; somente dono) |

O campo `arquivo` do multipart é opcional para `REGISTRO_INTERNO` e obrigatório para os demais tipos. O limite é 20 MB por arquivo e 25 MB por requisição. A extensão original é mantida no armazenamento.

### Tags — `/api/tags`

| Método | Rota | Descrição |
|---|---|---|
| GET | `/` | Lista as tags disponíveis para a instituição |
| GET | `/{id}` | Consulta uma tag |
| GET | `/byDocInfo/{idDocInfo}` | Lista as tags de um DocInfo |
| POST | `/` | Cria uma tag (somente Matriz) |
| PUT | `/{id}/{tag}` | Altera o texto da tag (somente Matriz) |
| DELETE | `/{id}` | Exclui uma tag (somente Matriz) |
| POST | `/attribute/{idTag}/docInfo/{idDocInfo}` | Atribui tag ao DocInfo proprietário |
| DELETE | `/remove/{idTag}/docInfo/{idDocInfo}` | Remove tag do DocInfo proprietário |

## Formato das respostas

As respostas JSON da API usam o mesmo envelope:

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
| 400 | Dados ausentes, UUID inválido ou requisição inválida |
| 401 | Credenciais ausentes ou inválidas |
| 403 | Contrato inativo ou acesso não autorizado |
| 404 | Registro não encontrado |
| 413 | Arquivo ou requisição acima do limite |
| 500 | Erro ao tratar arquivo ou erro interno |

O download de `/api/documentacao/doc/{idArquivo}` não recebe envelope: devolve o conteúdo binário com `Content-Type` e `Content-Disposition`. Falhas no interceptor de autenticação também retornam um corpo JSON direto, para o cliente distinguir `CREDENCIAL_INVALIDA` de `CONTRATO_INATIVO`.

## Estado do desenvolvimento

- [x] Instituições e credenciais
- [x] DocInfo
- [x] Tags
- [X] Integração com o Docker (envio, download e exclusão de arquivos)
- [x] Testes de regras de negócio e armazenamento

## Fluxo de branches

| Branch | Uso |
|---|---|
| `dev` | Desenvolvimento |
| `homolog` | Validação antes de ir para produção |
| `prod` | Produção |