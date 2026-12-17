# Rentcar

Sistema de locação de veículos de uma locadora fictícia.

![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.0-6DB33F?logo=springboot&logoColor=white)
![Next.js](https://img.shields.io/badge/Next.js-16.5.1-000000?logo=nextdotjs&logoColor=white)
![React](https://img.shields.io/badge/React-19.3.1-087EA4?logo=react&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-18.6-4169E1?logo=postgresql&logoColor=white)

O Rentcar foi desenvolvido como projeto final das disciplinas de Banco de Dados, APIs e Arquitetura de Software. A aplicação permite consultar veículos disponíveis, fazer reservas e gerenciar os cadastros da locadora.

## Telas da aplicação

### Catálogo de veículos

![Página inicial com o catálogo de veículos](images/home.webp)

<details>
<summary>Ver mais telas do Rentcar</summary>

### Login

![Tela de login](images/login.webp)

### Minhas reservas

![Reservas do cliente](images/minhas_reservas.webp)

### Gestão de reservas

![Área administrativa de reservas](images/reservas.webp)

### Gestão de veículos

![Área administrativa de veículos](images/veiculos.webp)

</details>

## Funcionalidades

- Cadastro e login de usuários.
- Consulta ao catálogo e à disponibilidade dos veículos.
- Criação, consulta e cancelamento de reservas.
- Cálculo do valor total de acordo com o período e a diária.
- Gestão de veículos, categorias, usuários e reservas pelo administrador.
- Controle de acesso para clientes e administradores.

As reservas confirmadas bloqueiam períodos sobrepostos para o mesmo veículo. Ao cancelar, o período volta a ficar disponível.

## Tecnologias

- **Front-end:** Next.js, React e TypeScript.
- **Back-end:** Java 21, Spring Boot, Spring Security e Spring Data JPA.
- **Banco de dados:** PostgreSQL com Hibernate.
- **Autenticação:** JWT e BCrypt.
- **Documentação da API:** Swagger / OpenAPI.

## Organização do projeto

```text
rentcar/
├── documentacao/
│   ├── doc_geral/        # Documentação reunindo as três disciplinas
│   └── doc_por_materia/  # Documentações separadas por disciplina
├── images/               # Imagens utilizadas no README
├── rentcar-api/          # Back-end em Spring Boot
└── rentcar-web/          # Front-end em Next.js
```

- [Rentcar API](rentcar-api/docs/BACKEND.md) usa Java 21, Spring Boot e PostgreSQL para autenticação, catálogo, reservas e administração. O guia cobre a configuração local e a criação do primeiro admin.
- [Rentcar Web](rentcar-web/README.md) usa Next.js e TypeScript para o catálogo público, as reservas do cliente e a gestão administrativa.

O back-end é organizado por módulos de usuário, categoria, veículo e reserva. A interface se comunica com a API por uma rota intermediária do Next.js, e a API acessa o PostgreSQL por meio do JPA e do Hibernate.

### Modelo de dados

O banco relaciona usuários e veículos por meio das reservas. Cada veículo pertence a uma categoria.

![Diagrama das tabelas e dos relacionamentos do banco de dados](images/diagrama-banco.png)

### API

Os endpoints são organizados por usuários, categorias, veículos e reservas. O Swagger permite consultar e experimentar as rotas quando a documentação está habilitada.

<details>
<summary>Ver os endpoints no Swagger</summary>
<br>

![Endpoints da API no Swagger](images/swagger.png)

</details>

## Executar localmente

Para iniciar o projeto, são necessários Java 21, PostgreSQL, Node.js 22 ou superior e pnpm 11.21.0.

1. Crie um banco PostgreSQL vazio e configure as variáveis de conexão e a chave JWT da API. Siga o [guia do back-end](rentcar-api/docs/BACKEND.md) para iniciar a aplicação e configurar o primeiro administrador.
2. Na pasta `rentcar-web`, execute `pnpm install` e depois `pnpm dev`. Acesse [http://localhost:3000](http://localhost:3000).

A API usa a porta `8080` por padrão. Com `API_DOCS_ENABLED=true`, a documentação dos endpoints fica disponível no [Swagger UI](http://localhost:8080/swagger-ui.html).

## Documentação

- [Documentação geral](documentacao/doc_geral/doc_geral_pedrolucas.docx)
- [Banco de Dados — professor Juan](documentacao/doc_por_materia/doc_bancodedados_pedrolucas.docx)
- [API com Spring Boot](documentacao/doc_por_materia/doc_apispring_pedrolucas.docx)
- [Arquitetura de Software — documento em Word](documentacao/doc_por_materia/arquitetura/doc_arquitetura_pedrolucas_v2.docx)
- [Arquitetura de Software — requisitos, diagramas e peer review em Markdown](documentacao/doc_por_materia/arquitetura/README.md)
