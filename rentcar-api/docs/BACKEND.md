# Como o backend funciona

Este guia descreve o comportamento atual da API e o que ainda falta implementar. O Rentcar simula a locação de veículos de uma única locadora; não há pagamentos nem integrações financeiras.

## Executar localmente

Requisitos: Java 21, PostgreSQL e acesso à internet na primeira execução para baixar as dependências Maven. O projeto inclui o Maven Wrapper; não é necessário instalar o Maven separadamente.

1. Crie um banco PostgreSQL vazio, por exemplo `rentcar_db`.
2. Na raiz do projeto, crie um arquivo `.env` com os dados da sua instalação:

   ```properties
   DB_URL=jdbc:postgresql://localhost:5432/rentcar_db
   DB_USERNAME=seu_usuario
   DB_PASSWORD=sua_senha
   ```

3. Execute na raiz do projeto:

   ```bash
   ./mvnw spring-boot:run
   ```

A API usa `http://localhost:8080` por padrão. Acesse o [Swagger UI](http://localhost:8080/swagger-ui.html) para consultar e testar os endpoints; o JSON OpenAPI está em `http://localhost:8080/v3/api-docs`.

O `.env` é ignorado pelo Git. O Spring também aceita as variáveis diretamente no ambiente. O banco precisa existir antes da inicialização: o Hibernate usa `ddl-auto=update` para criar e atualizar tabelas e índices, mas não cria o banco. Ainda não há migrações versionadas.

## Acesso e segurança

**Não há login, Spring Security ou autorização implementados.** Qualquer pessoa que consiga acessar a API pode listar dados, alterar veículos, mudar perfis e cancelar reservas informando IDs. O `usuarioId` informado no cancelamento não comprova a identidade de quem fez a requisição.

O cadastro cria usuários com perfil `CLIENTE`; a alteração de perfil aceita `CLIENTE` ou `ADMIN`. Nenhum desses perfis protege rotas atualmente. O cadastro não recebe uma senha real: o banco guarda uma credencial fictícia fixa, e a senha não aparece nas respostas. Não use dados reais nem publique a API neste estado.

## Organização do código

As classes ficam em `src/main/java/com/pedrolcs/rentcar/modules`, separadas por domínio: `usuario`, `categoria`, `veiculo` e `reserva`. Em cada domínio, as pastas existentes agrupam controllers, DTOs, entidades, repositories, services e enums. O cadastro e a consulta de usuários estão atualmente no controller.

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
| `usuario` | Nome, e-mail único, telefone, credencial fictícia e perfil `CLIENTE` ou `ADMIN`. Cada usuário tem um perfil. |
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
- O cancelamento altera o status para `CANCELADA` e preserva o registro. Um usuário de perfil `ADMIN` ou o usuário associado à reserva pode ser informado na operação; sem autenticação, essa verificação é apenas uma simulação.

## Endpoints

Os caminhos abaixo são relativos à URL da API. Os exemplos usam IDs ilustrativos: use os IDs retornados no seu banco.

### Usuários

| Método e caminho | Operação |
|---|---|
| `POST /usuarios` | Cadastra um cliente. |
| `GET /usuarios` | Lista usuários. |
| `GET /usuarios/{id}` | Consulta um usuário. |
| `PATCH /usuarios/{id}/perfil` | Altera o perfil para `CLIENTE` ou `ADMIN`. |

Exemplo de cadastro:

```json
{"nome":"Ana Silva","email":"ana@example.com","telefone":"11999999999"}
```

Para alterar o perfil, envie `{"perfil":"ADMIN"}` ou `{"perfil":"CLIENTE"}` ao endpoint de perfil.

### Categorias

| Método e caminho | Operação |
|---|---|
| `POST /categorias` | Cadastra uma categoria. |
| `GET /categorias` e `GET /categorias/{id}` | Listam ou consultam categorias. |
| `PUT /categorias/{id}` | Atualiza nome e descrição. |
| `DELETE /categorias/{id}` | Exclui uma categoria sem veículos vinculados. |

Exemplo de criação ou edição: `{"nome":"Hatch","descricao":"Veículos compactos"}`.

### Veículos

| Método e caminho | Operação |
|---|---|
| `POST /veiculos` | Cadastra um veículo ativo. |
| `GET /veiculos` | Lista veículos, inclusive inativos quando não há filtro. |
| `GET /veiculos/catalogo` | Lista somente veículos ativos. |
| `GET /veiculos/{id}` | Consulta um veículo por ID. |
| `PUT /veiculos/{id}` | Atualiza os dados do veículo. |
| `PATCH /veiculos/{id}/ativar` e `/desativar` | Alteram o estado ativo. |
| `GET /veiculos/{id}/disponibilidade` | Retorna `true` ou `false` para o período informado. |

Exemplo de criação ou edição:

```json
{
  "marca": "Chevrolet",
  "modelo": "Onix",
  "ano": 2024,
  "placa": "ABC1D01",
  "descricao": "Veículo compacto",
  "valorDiaria": 129.90,
  "imagemUrl": null,
  "categoriaId": 1
}
```

As listagens aceitam `categoriaId`, `dataInicio` e `dataFim`; `/veiculos` também aceita `ativo=true` ou `ativo=false`. Para filtrar disponibilidade, informe as duas datas. A consulta individual usa, por exemplo, `/veiculos/1/disponibilidade?dataInicio=2030-12-10&dataFim=2030-12-15`. Não há upload de imagem; apenas a URL opcional.

### Reservas

| Método e caminho | Operação |
|---|---|
| `POST /reservas` | Cria uma reserva confirmada. |
| `GET /reservas` e `GET /reservas/{id}` | Listam ou consultam reservas. |
| `GET /reservas/usuario/{usuarioId}` | Lista reservas de um usuário. |
| `PATCH /reservas/{id}/cancelar?usuarioId=...` | Cancela uma reserva usando o ID informado. |

Exemplo de criação:

```json
{"usuarioId":1,"veiculoId":1,"dataInicio":"2030-12-10","dataFim":"2030-12-15"}
```

### Respostas HTTP

A API usa `200` para consultas e alterações, `201` para criações e `204` para exclusão de categoria. Dados inválidos retornam `400`; recursos inexistentes, `404`; e conflitos como duplicidade, reserva indisponível ou categoria em uso, `409`. O cancelamento por um ID de usuário que não é dono nem `ADMIN` retorna `403`. Os detalhes e formatos das respostas de erro ainda não foram uniformizados.

## Testes

Com o PostgreSQL disponível e o `.env` configurado, execute na raiz:

```bash
./mvnw test
```

Há testes de inicialização, serviços e um teste de integração que chama os endpoints HTTP, valida cenários de reserva e envia duas requisições simultâneas para o mesmo período. O teste de integração usa o banco configurado, cria dados identificados para o teste e os remove ao final; o Hibernate pode atualizar o esquema na inicialização. Use um banco de desenvolvimento ou de testes, não um banco de produção.

A suíte não cobre todas as combinações de entrada nem testes de carga prolongados. Também não existe uma política automatizada de backup e restauração.

## Próximos passos

- Implementar autenticação e autorização por perfil, protegendo as rotas administrativas e os dados de cada cliente.
- Definir armazenamento seguro de senhas e a criação do primeiro administrador.
- Uniformizar erros e ampliar os testes, especialmente de autorização e concorrência sob carga.
- Configurar e testar backups e restauração; avaliar a estratégia de evolução do esquema antes de produção.
- Configurar CORS quando o front e a API precisarem se comunicar de origens diferentes.
