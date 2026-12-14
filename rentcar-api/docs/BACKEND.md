# Como o backend funciona

A API do Rentcar gerencia o catálogo, os usuários e as reservas de uma locadora fictícia.

## Executar localmente

Requisitos: Java 21, PostgreSQL e acesso à internet na primeira execução para baixar as dependências Maven. O projeto inclui o Maven Wrapper; não é necessário instalar o Maven separadamente.

1. Crie um banco PostgreSQL vazio, por exemplo `rentcar_db`.
2. Na pasta `rentcar-api`, crie um arquivo `.env` com a configuração:

   ```properties
   DB_URL=jdbc:postgresql://localhost:5432/rentcar_db
   DB_USERNAME=seu_usuario
   DB_PASSWORD=sua_senha
   JWT_SECRET=
   API_DOCS_ENABLED=true
   ```

3. Gere uma nova chave com `openssl rand -base64 32` e defina o valor em `JWT_SECRET` no ambiente ou no `.env`. Execute `./mvnw spring-boot:run` na pasta `rentcar-api`.

A API usa `http://localhost:8080` por padrão. Com `API_DOCS_ENABLED=true`, abra o [Swagger UI](http://localhost:8080/swagger-ui.html) ou consulte `/v3/api-docs`. Para testar rotas protegidas no Swagger, obtenha o token em `POST /usuarios/login` e use o botão **Authorize**. A documentação interativa fica desabilitada por padrão.

O `.env` é ignorado pelo Git. O banco precisa existir antes da inicialização. Use um banco vazio para esta versão. O Hibernate cria as tabelas e os índices na primeira inicialização. Cadastros novos armazenam a senha com BCrypt e aceitam até 72 bytes em UTF-8.

## Acesso e segurança

O login segue o fluxo do SP Spaces. O Spring Security valida o e-mail e a senha com BCrypt, e a API emite um JWT assinado com HS256. Envie `Authorization: Bearer <token>` em requisições protegidas. `JWT_SECRET` deve conter pelo menos 32 bytes aleatórios codificados em Base64. O token expira em 30 minutos. O servidor carrega a conta e seu perfil a cada requisição autenticada. Trocar a chave invalida todos os tokens anteriores.

Cadastro, login, catálogo e consultas públicas de disponibilidade aceitam visitantes. Clientes autenticados gerenciam suas próprias reservas. Administradores gerenciam categorias, veículos, usuários, perfis e as reservas gerais. Ambos os perfis podem consultar a própria conta em `GET /usuarios/me`.

O navegador fala com o Next, que encaminha as requisições à API e envia o token Bearer quando existe uma sessão.

### Primeiro administrador

Defina `RENTCAR_ADMIN_NOME`, `RENTCAR_ADMIN_EMAIL`, `RENTCAR_ADMIN_TELEFONE` e `RENTCAR_ADMIN_SENHA` no ambiente do servidor ou em seu gerenciador de segredos e inicie a API. Use um e-mail novo, telefone com DDD e senha exclusiva de pelo menos 16 caracteres e até 72 bytes em UTF-8.

A inicialização cria uma conta nova somente quando ainda não há um administrador. Caso o e-mail já pertença a um cliente, o comando de inicialização falha e preserva a conta existente. Se já houver um administrador, reiniciar não cria outro nem troca sua senha. Após validar o login, remova as quatro variáveis de bootstrap. O primeiro admin pode promover outras contas pela gestão. A API impede retirar o perfil do último administrador.

## Organização do código

As classes ficam em `src/main/java/com/pedrolcs/rentcar/modules`, separadas por domínio: `usuario`, `categoria`, `veiculo` e `reserva`. No módulo de usuários, `AutenticacaoService` cuida de login e cadastro, e `UsuarioService` concentra as consultas e os perfis. O filtro JWT e as permissões por rota ficam em `security`.

Uma requisição chega ao **controller**, passa pelas validações do **DTO** e, quando há service, pelas regras de negócio; o **repository** usa JPA para acessar as entidades no PostgreSQL. O tratamento global converte conflitos de integridade em HTTP 409 sem retornar detalhes do banco.

## Banco de dados

```mermaid
erDiagram
    USUARIO ||--o{ RESERVA : realiza
    VEICULO ||--o{ RESERVA : recebe
    CATEGORIA ||--o{ VEICULO : agrupa
```

| Tabela | Finalidade |
|---|---|
| `usuario` | Nome, e-mail único, telefone, hash de senha e perfil `CLIENTE` ou `ADMIN`. Cada usuário tem um perfil. |
| `categoria` | Nome único e descrição opcional. Uma categoria pode agrupar vários veículos. |
| `veiculo` | Marca, modelo, ano, placa única, diária, URL de imagem opcional, estado ativo e categoria obrigatória. |
| `reserva` | Usuário, veículo, período, diária contratada, total, status e data de criação. |

As relações são unidirecionais nas entidades: o veículo aponta para uma categoria; a reserva aponta para usuário e veículo. Não há exclusão em cascata das reservas. A exclusão de uma categoria vinculada a um veículo é rejeitada pelo banco.

A tabela `reserva` tem índices por usuário e por veículo, status e data de início. Eles auxiliam as consultas previstas, mas seu impacto ainda não foi medido com volume representativo de dados.

## Regras de reserva

- O usuário deve existir e ter perfil `CLIENTE`; o veículo deve existir e estar ativo.
- A data inicial não pode estar no passado, e a final deve ser posterior à inicial. As datas usam `AAAA-MM-DD`.
- O início é inclusivo e o fim exclusivo. De 10 a 15 são cinco diárias; outra reserva pode começar no dia 15.
- Uma reserva confirmada bloqueia períodos sobrepostos para o mesmo veículo. Uma reserva cancelada não bloqueia o período.
- A reserva é criada com status `CONFIRMADA`. O valor total é o número de diárias multiplicado pelo preço vigente, e a diária contratada fica registrada na reserva.
- Para evitar conflitos simultâneos, criação e cancelamento usam transação e bloqueio pessimista no veículo. Alterações de veículo também usam esse bloqueio.
- O cancelamento altera o status para `CANCELADA` e preserva o registro. A operação exige o token do dono da reserva ou de um administrador.

## Endpoints

Os caminhos abaixo são relativos à URL da API. Os exemplos usam IDs ilustrativos: use os IDs retornados no seu banco.

### Usuários

| Método e caminho | Acesso | Operação |
|---|---|---|
| `POST /usuarios` | Público | Cadastra um cliente. |
| `POST /usuarios/login` | Público | Valida e-mail e senha e retorna `token`, `expiraEm` (UTC) e `usuario`. |
| `GET /usuarios/me` | Autenticado | Retorna a conta vinculada ao token. |
| `GET /usuarios` | Admin | Lista usuários. |
| `GET /usuarios/{id}` | Admin | Consulta um usuário. |
| `PATCH /usuarios/{id}/perfil` | Admin | Altera o perfil para `CLIENTE` ou `ADMIN`. |

Exemplo de cadastro:

```json
{"nome":"Ana Silva","email":"ana@example.com","telefone":"11999999999","senha":"senha-de-teste"}
```

O cadastro exige telefone com DDD e somente dígitos. Use 10 dígitos para telefone fixo iniciado entre 2 e 5, ou 11 dígitos para celular iniciado em 9. A API salva e-mails em minúsculas e ignora a diferença de caixa no cadastro e no login.

Para alterar o perfil, envie `{"perfil":"ADMIN"}` ou `{"perfil":"CLIENTE"}` ao endpoint de perfil.

### Categorias

| Método e caminho | Acesso | Operação |
|---|---|---|
| `POST /categorias` | Admin | Cadastra uma categoria. |
| `GET /categorias` | Público | Lista categorias para o catálogo. |
| `GET /categorias/{id}` | Admin | Consulta uma categoria. |
| `PUT /categorias/{id}` | Admin | Atualiza nome e descrição. |
| `DELETE /categorias/{id}` | Admin | Exclui uma categoria sem veículos vinculados. |

Exemplo de criação ou edição: `{"nome":"Hatch","descricao":"Veículos compactos"}`.

### Veículos

| Método e caminho | Acesso | Operação |
|---|---|---|
| `POST /veiculos` | Admin | Cadastra um veículo ativo. |
| `GET /veiculos` | Admin | Lista veículos, inclusive inativos quando não há filtro. |
| `GET /veiculos/catalogo` | Público | Lista somente veículos ativos. |
| `GET /veiculos/{id}` | Admin | Consulta um veículo por ID. |
| `PUT /veiculos/{id}` | Admin | Atualiza os dados do veículo. |
| `PATCH /veiculos/{id}/ativar` e `/desativar` | Admin | Alteram o estado ativo. |
| `GET /veiculos/{id}/disponibilidade` | Público | Retorna `true` ou `false` para o período informado. |
| `GET /veiculos/{id}/periodos-ocupados` | Público | Retorna datas de início e fim das reservas confirmadas que se sobrepõem ao intervalo informado. |

Exemplo de criação ou edição:

```json
{
  "marca": "Chevrolet",
  "modelo": "Onix",
  "ano": "2024",
  "placa": "ABC1D01",
  "descricao": "Veículo compacto",
  "valorDiaria": 129.90,
  "imagemUrl": null,
  "categoriaId": 1,
  "cambio": "AUTOMATICO"
}
```

As listagens aceitam `categoriaId`, `cambio`, `dataInicio` e `dataFim`; `/veiculos` também aceita `ativo=true` ou `ativo=false`. Para filtrar disponibilidade, informe as duas datas. A consulta individual usa, por exemplo, `/veiculos/1/disponibilidade?dataInicio=2030-12-10&dataFim=2030-12-15`. O campo `cambio` aceita `MANUAL` ou `AUTOMATICO` e é opcional para compatibilidade com veículos já cadastrados; registros sem câmbio não aparecem ao filtrar por ele. A carroceria (Hatch, Sedã, SUV etc.) usa a categoria cadastrada: consulte `GET /categorias` e envie seu ID em `categoriaId`. Exemplo combinando filtros: `/veiculos/catalogo?categoriaId=1&cambio=AUTOMATICO&dataInicio=2030-12-10&dataFim=2030-12-15`. O Hibernate adiciona a coluna `cambio` ao iniciar a aplicação; atualize os veículos existentes com seus valores reais. Não há upload de imagem; apenas a URL opcional.

### Reservas

| Método e caminho | Acesso | Operação |
|---|---|---|
| `POST /reservas` | Cliente | Cria uma reserva confirmada para a conta autenticada. |
| `GET /reservas` | Admin | Lista todas as reservas. |
| `GET /reservas/minhas` | Cliente | Lista as reservas da conta autenticada. |
| `GET /reservas/{id}` | Dono ou admin | Consulta uma reserva. |
| `GET /reservas/usuario/{usuarioId}` | Dono ou admin | Lista as reservas de uma conta pelo ID. Para clientes, prefira `/reservas/minhas`. |
| `PATCH /reservas/{id}/cancelar` | Dono ou admin | Cancela uma reserva. |

Exemplo de criação:

```json
{"veiculoId":1,"dataInicio":"2030-12-10","dataFim":"2030-12-15"}
```

O servidor usa o titular do token autenticado. Se um cliente antigo ainda enviar `usuarioId` na criação ou no cancelamento, esse valor é ignorado. As respostas de reserva também incluem `usuarioNome`, `veiculoMarca` e `veiculoModelo`, além dos IDs e demais campos existentes. Os nomes refletem os dados atuais dos cadastros; valores contratados continuam preservados na reserva.

### Respostas HTTP

A API usa `200` para consultas e alterações, `201` para criações e `204` para exclusão de categoria. Dados inválidos retornam `400`; recursos inexistentes, `404`; e conflitos como duplicidade, reserva indisponível ou categoria em uso, `409`. Uma rota protegida retorna `401` com token ausente, inválido ou expirado. A API retorna `403` quando o perfil não permite a operação ou quando o cliente tenta listar reservas pelo ID de outra conta. Consultar ou cancelar uma reserva específica de outra pessoa retorna `404`.

## Testes

Aponte as variáveis `DB_*` para um banco PostgreSQL descartável e vazio e execute na pasta `rentcar-api`:

```bash
./mvnw test
```

A suíte gera uma chave JWT de teste e cria e remove suas próprias contas e reservas. Os testes HTTP cobrem autenticação, permissões, reservas simultâneas e criação do primeiro administrador. Execute sem as variáveis `RENTCAR_ADMIN_*` para que o teste do primeiro admin controle a criação da conta.
