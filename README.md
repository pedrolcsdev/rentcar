# Rentcar

Sistema de locação de veículos de uma locadora fictícia. O projeto está organizado em duas pastas:

- `rentcar-api`: API REST em Java 21, Spring Boot e PostgreSQL, com usuários, categorias, veículos e reservas.
- `rentcar-web`: pasta reservada para o front-end, ainda não implementado.

O [guia do backend](rentcar-api/docs/BACKEND.md) explica a configuração local, os endpoints, o modelo de dados e as regras atuais. Com a API em execução, a documentação interativa fica em [Swagger UI](http://localhost:8080/swagger-ui.html).

A API está em desenvolvimento e ainda não possui autenticação ou autorização. Use apenas dados fictícios e não exponha a aplicação publicamente nesse estado.
