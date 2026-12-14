# Rentcar Web

Interface Next.js e TypeScript para o catálogo público, as reservas do cliente e a gestão do Rentcar.

## Iniciar

1. Inicie a API conforme o [guia do backend](../rentcar-api/docs/BACKEND.md).
2. Instale Node.js 22 ou superior e pnpm 11.21.0.
3. Execute `pnpm install` e `pnpm dev` em `rentcar-web`. Acesse [http://localhost:3000](http://localhost:3000).

O servidor Next encaminha `/api/*` para `http://localhost:8080` por padrão. Para usar outro endereço, ajuste `API_URL` em `.env.local` ou nas variáveis da hospedagem. O endereço precisa ser acessível ao servidor Next.

## Sessão no navegador

No login, o servidor Next recebe o JWT da API e o guarda em um cookie `HttpOnly`, `SameSite=Strict`, com caminho `/api` e expiração igual à do token. Em produção, o cookie usa `Secure` e a aplicação deve ser servida por HTTPS. O JavaScript recebe apenas os dados públicos da conta. O proxy lê o cookie, envia `Authorization: Bearer` à API e confere a origem das requisições que alteram dados.

Ao recarregar a página, a interface recupera a conta em `GET /api/usuarios/me`. Uma resposta `401` em operação autenticada encerra o acesso na interface e solicita novo login. Sair remove o cookie do navegador. Como o JWT é stateless, um token obtido fora do navegador continua válido até expirar ou a chave de assinatura ser trocada.

O cliente consulta `Minhas reservas` e pode reservar e cancelar usando sua conta. O menu Administração usa o perfil retornado pela API. O servidor confirma as permissões a cada operação.

## Verificar

```bash
pnpm typecheck
node --test tests/*.test.mjs
pnpm build
```

Com a API e o Next em execução e um primeiro admin configurado em um banco descartável, disponibilize as credenciais de teste em `TEST_ADMIN_EMAIL` e `TEST_ADMIN_PASSWORD` e execute:

```bash
TEST_BASE_URL=http://localhost:3000/api node tests/api-flows.mjs
```

O teste percorre o proxy Next e a API, cria dados de teste e verifica cookie, logout, catálogo, reservas e permissões dos dois perfis.
