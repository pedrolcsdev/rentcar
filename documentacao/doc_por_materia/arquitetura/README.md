# Arquitetura de Software — Rentcar

O Rentcar é um sistema para uma locadora fictícia. Visitantes consultam veículos, clientes fazem e cancelam reservas e administradores gerenciam os cadastros.

## Requisitos e restrições

O sistema deve funcionar em navegadores, proteger contas e operações administrativas, impedir reservas sobrepostas para o mesmo veículo e manter os dados em um banco relacional. A interface deve se comunicar com a API por HTTP/JSON, e o código deve ser organizado para facilitar a manutenção.

O projeto tem escopo acadêmico e usa Next.js/React, Java 21 com Spring Boot e PostgreSQL. Sua configuração documentada é local. Orçamento, tamanho da equipe, volume de acessos e exigência de alta disponibilidade não foram informados.

## Atributos de qualidade priorizados

A priorização considera a ISO/IEC 25010. As metas a seguir são **propostas**, ainda não medidas:

1. **Segurança:** proteger dados pessoais e operações administrativas. Em testes de acesso, bloquear 100% das tentativas de clientes de acessar funções administrativas ou reservas de outras pessoas. As senhas usam BCrypt; HTTPS e gestão segura de segredos são necessários em produção.
2. **Confiabilidade:** evitar reservas conflitantes. Em um teste com 100 tentativas simultâneas para o mesmo veículo e período, confirmar no máximo uma reserva. Verificar o resultado no banco. A API usa transação e bloqueio do veículo; backups e recuperação ainda precisam ser definidos e testados.
3. **Eficiência de desempenho:** facilitar a consulta ao catálogo. Em teste de carga com 20 usuários simultâneos e base representativa, atingir tempo de resposta de até 2 segundos no percentil 95 para a consulta de disponibilidade.
4. **Manutenibilidade:** facilitar mudanças nas regras de negócio. Localizar cada alteração de regra de reserva no módulo correspondente e validá-la com pelo menos um teste relevante e revisão de código.
5. **Capacidade de interação:** permitir consultas e reservas em telas diferentes. Testar os fluxos em larguras de 375 px e 1366 px, sem rolagem horizontal da página.
6. **Flexibilidade e escalabilidade:** preparar a aplicação para crescimento quando houver demanda. Avaliar inicialmente 20 usuários simultâneos sob a meta de desempenho e repetir o teste antes de ampliar a infraestrutura.

## Diagrama de componentes

A interface usa uma rota intermediária do Next.js para enviar requisições HTTP/JSON à API. A API reúne os módulos de usuário, categoria, veículo e reserva; o Spring Security controla o acesso. Os repositórios usam JPA/Hibernate e JDBC para acessar o PostgreSQL. As setas representam comunicação ou dependências gerais.

![Diagrama de componentes do Rentcar](diagrama-componentes.png)

## Diagrama de implantação UML

O cenário conceitual mostra o navegador, o Next.js, a API Spring Boot e o PostgreSQL. Os processos podem estar na mesma máquina. As portas locais padrão são 3000 para o Next.js e 8080 para a API; `DB_URL` configura o endereço do banco.

![Diagrama de implantação do Rentcar](diagrama-implantacao.png)

Nuvem, contêineres, balanceamento e replicação não estão demonstrados no projeto. HTTPS, rede restrita para o banco, backups restauráveis e observabilidade são propostas para uma implantação em produção.

## Decisões arquiteturais

- **API monolítica modular:** separa os domínios e facilita execução e manutenção no escopo acadêmico. Os módulos, porém, são implantados e escalados junto com a API.
- **Next.js como interface e intermediário:** encaminha as chamadas à API e mantém a sessão em cookie HttpOnly, reduzindo a exposição do token ao JavaScript do navegador.
- **PostgreSQL e JPA/Hibernate:** representam os relacionamentos e permitem transações. O bloqueio do veículo ajuda a evitar reservas sobrepostas; ainda é necessário testar concorrência e planejar a evolução e a recuperação do banco.
- **JWT, Spring Security e BCrypt:** identificam o usuário, controlam permissões e protegem senhas armazenadas. Em produção, também são necessários transporte seguro e gestão de chaves.

## Rubrica de peer review

Outro grupo deve avaliar cada critério com **0** (ausente ou inadequado), **1** (parcial) ou **2** (atende), indicando evidências e sugestões. Total: 10 pontos.

| Critério | Nota |
| --- | --- |
| Requisitos, restrições e hipóteses | __/2 |
| Atributos priorizados, justificativas e metas | __/2 |
| Componentes, responsabilidades e comunicação | __/2 |
| Implantação, nós, artefatos e conexões | __/2 |
| Coerência entre decisões, requisitos e limitações | __/2 |

**Grupo avaliador:** ____________________  **Data:** __________  **Total:** __/10

**Pontos fortes e evidências:** ____________________

**Melhorias sugeridas e evidências:** ____________________

**Resposta e ações do grupo:** ____________________

## Reflexão sobre implantação e peer review

Os módulos do código compõem uma única API e não são necessariamente servidores independentes. A execução local facilita o desenvolvimento, mas uma única instância de cada componente cria pontos de falha. Uma implantação real exigiria definir hospedagem, acesso seguro, recuperação e metas de disponibilidade.

A rubrica ajuda outro grupo a identificar omissões e avaliar a coerência das decisões. A avaliação ainda não foi realizada; após recebê-la, devem ser registradas as observações, as decisões do grupo e as alterações feitas.
