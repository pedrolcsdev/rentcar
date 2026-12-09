# Rentcar Web

Interface em Next.js e TypeScript para o catálogo, reservas e gestão da Rentcar. A API define os dados e regras; a API ainda não oferece autenticação. O acesso de teste usa e-mail e senha, e a identificação fica somente na aba atual. As senhas são armazenadas em texto puro e não há proteção das rotas.

## Iniciar

1. Inicie a API conforme `../rentcar-api/docs/BACKEND.md`.
2. Instale uma versão Node.js LTS compatível (22 ou superior) e pnpm 11.21.0.
3. Execute `pnpm install` e `pnpm dev`. Acesse http://localhost:3000.

Por padrão, o servidor Next acessa a API em `http://localhost:8080`. Para usar outro endereço, copie `.env.example` para `.env.local`, ajuste `API_URL` e reinicie o servidor. As requisições `/api/*` passam pelo servidor Next até a API, inclusive em produção.

Para conferir o build localmente, execute `pnpm build` e depois `pnpm start`. Na Vercel, configure `API_URL` nas variáveis de ambiente com um endereço que a Vercel consiga acessar. `localhost` na Vercel não aponta para o seu computador. Para hospedagem própria em contêiner, é possível configurar a saída `standalone` ao preparar o contêiner, junto com o servidor e a rede.

## Verificação de integração

`TEST_BASE_URL=http://localhost:3000/api node tests/api-flows.mjs` exercita criação e consulta de usuário, categorias e veículo, filtro de catálogo, disponibilidade, criação e cancelamento de reserva, ativação e alteração de perfil. Execute somente contra um banco de testes descartável: o script cria registros e não os remove.

A API ainda não implementa login ou autorização e aceita IDs informados pelo cliente. Não exponha esta aplicação nem a API publicamente e não use dados reais até que essas proteções estejam implementadas.

O calendário do veículo consulta a disponibilidade por diária usando a API atual. O período completo é conferido novamente ao reservar. O menu administrativo é exibido apenas para o perfil ADMIN na interface, mas a API não protege as operações. Para acesso seguro, é necessário armazenar senhas com hash e implementar sessões e autorização na API.
