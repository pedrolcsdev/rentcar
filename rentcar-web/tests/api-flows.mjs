import assert from 'node:assert/strict';
import { randomUUID } from 'node:crypto';

const base = process.env.TEST_BASE_URL || 'http://localhost:3000/api';
const origin = new URL(base).origin;
const email = process.env.TEST_ADMIN_EMAIL;
const password = process.env.TEST_ADMIN_PASSWORD;
assert.ok(email && password, 'Configure TEST_ADMIN_EMAIL e TEST_ADMIN_PASSWORD para o banco de testes.');

async function request(path, { method = 'GET', body, cookie, status = 200, requestOrigin = origin } = {}) {
  const headers = new Headers();
  if (method !== 'GET' && requestOrigin) headers.set('Origin', requestOrigin);
  if (body) headers.set('Content-Type', 'application/json');
  if (cookie) headers.set('Cookie', cookie);
  const response = await fetch(base + path, { method, headers, body: body ? JSON.stringify(body) : undefined });
  assert.equal(response.status, status, method + ' ' + path);
  return {
    data: response.headers.get('content-type')?.includes('json') ? await response.json() : null,
    setCookie: response.headers.get('set-cookie'),
  };
}

async function login(email, senha, perfil) {
  const { data, setCookie } = await request('/usuarios/login', { method: 'POST', body: { email, senha } });
  assert.equal(data.perfil, perfil);
  assert.equal(Object.hasOwn(data, 'token'), false);
  assert.equal(Object.hasOwn(data, 'senha'), false);
  assert.match(setCookie, /HttpOnly/i);
  assert.match(setCookie, /SameSite=strict/i);
  assert.match(setCookie, /Path=\/api/i);
  assert.match(setCookie, /Expires=/i);
  if (process.env.TEST_SECURE_COOKIE === 'true') assert.match(setCookie, /; Secure/i);
  return setCookie.split(';', 1)[0];
}

const suffix = randomUUID().slice(0, 8);
const cadastro = { nome: 'Teste Rentcar', email: `teste-${suffix}@example.com`, telefone: '11999999999', senha: 'senha-teste' };
const { data: user } = await request('/usuarios', { method: 'POST', body: cadastro, status: 201 });
const otherSignup = { ...cadastro, email: `outro-${suffix}@example.com` };
const { data: otherUser } = await request('/usuarios', { method: 'POST', body: otherSignup, status: 201 });

await request('/usuarios/me', { status: 401 });
await request('/usuarios/login', { method: 'POST', body: { email: user.email, senha: 'incorreta' }, status: 401 });
await request('/usuarios/login', {
  method: 'POST', body: { email: user.email, senha: cadastro.senha }, requestOrigin: 'https://outra-origem.example', status: 403,
});
const admin = await login(email, password, 'ADMIN');
const cliente = await login(user.email, cadastro.senha, 'CLIENTE');
const outro = await login(otherUser.email, cadastro.senha, 'CLIENTE');
assert.equal((await request('/usuarios/me', { cookie: cliente })).data.id, user.id);
await request('/usuarios/me', { cookie: 'rentcar_session=invalido', status: 401 });
await request('/usuarios', { cookie: cliente, status: 403 });
await request(`/usuarios/${user.id}/perfil`, { method: 'PATCH', cookie: cliente, body: { perfil: 'ADMIN' }, status: 403 });
await request('/reservas', { cookie: cliente, status: 403 });

const { data: category } = await request('/categorias', {
  method: 'POST', cookie: admin, status: 201, body: { nome: `Teste ${suffix}`, descricao: 'Categoria de teste' },
});
await request(`/categorias/${category.id}`, {
  method: 'PUT', cookie: admin, body: { nome: category.nome, descricao: 'Atualizada' },
});
const { data: car } = await request('/veiculos', {
  method: 'POST', cookie: admin, status: 201,
  body: { marca: 'Teste', modelo: 'Modelo', ano: '2024', placa: `T${suffix}`, valorDiaria: 100, categoriaId: category.id },
});
assert.ok((await request(`/veiculos/catalogo?categoriaId=${category.id}`)).data.some(item => item.id === car.id));
const inicio = '2099-01-10';
const fim = '2099-01-12';
const disponibilidade = `/veiculos/${car.id}/disponibilidade?dataInicio=${inicio}&dataFim=${fim}`;
assert.equal((await request(disponibilidade)).data, true);

const { data: reservation } = await request('/reservas', {
  method: 'POST', cookie: cliente, status: 201,
  body: { usuarioId: otherUser.id, veiculoId: car.id, dataInicio: inicio, dataFim: fim },
});
assert.equal(reservation.valorTotal, 200);
assert.equal(reservation.usuarioId, user.id);
assert.equal((await request(`/reservas/${reservation.id}`, { cookie: cliente })).data.id, reservation.id);
assert.ok((await request('/reservas/minhas', { cookie: cliente })).data.some(item => item.id === reservation.id));
assert.deepEqual((await request('/reservas/minhas', { cookie: outro })).data, []);
await request(`/reservas/${reservation.id}`, { cookie: outro, status: 404 });
await request(`/reservas/${reservation.id}/cancelar?usuarioId=${user.id}`, { method: 'PATCH', cookie: outro, status: 404 });
assert.equal((await request(disponibilidade)).data, false);
assert.ok((await request('/reservas', { cookie: admin })).data.some(item => item.id === reservation.id));
await request(`/reservas/${reservation.id}/cancelar`, { method: 'PATCH', cookie: cliente });
assert.equal((await request(disponibilidade)).data, true);

await request(`/veiculos/${car.id}/desativar`, { method: 'PATCH', cookie: admin });
assert.ok(!(await request('/veiculos/catalogo')).data.some(item => item.id === car.id));
await request(`/veiculos/${car.id}/ativar`, { method: 'PATCH', cookie: admin });
await request(`/usuarios/${user.id}/perfil`, { method: 'PATCH', cookie: admin, body: { perfil: 'ADMIN' } });
assert.equal((await request('/usuarios/me', { cookie: cliente })).data.perfil, 'ADMIN');

await request('/sessao/sair', { method: 'POST', cookie: cliente, requestOrigin: null, status: 403 });
const logout = await request('/sessao/sair', { method: 'POST', cookie: cliente, status: 204 });
assert.match(logout.setCookie, /rentcar_session=;/);
assert.match(logout.setCookie, /Max-Age=0/i);
await request('/usuarios/me', { status: 401 });
console.log('Fluxos Next/API passaram: login, cookie, logout, catálogo, reservas e permissões.');
