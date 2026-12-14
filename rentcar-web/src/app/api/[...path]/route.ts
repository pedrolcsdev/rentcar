import { NextRequest, NextResponse } from 'next/server';

const sessionCookie = 'rentcar_session';
const cookieOptions = {
  httpOnly: true,
  secure: process.env.NODE_ENV === 'production',
  sameSite: 'strict',
  path: '/api',
} as const;
const noStore = { 'cache-control': 'no-store' };

async function proxy(request: NextRequest, { params }: { params: Promise<{ path: string[] }> }) {
  const { path } = await params;
  const route = path.join('/');
  const mutation = request.method !== 'GET' && request.method !== 'HEAD';

  // O Next pode normalizar o hostname da URL interna para localhost.
  const origin = request.nextUrl.protocol + '//' + request.headers.get('host');
  if (mutation && request.headers.get('origin') !== origin) {
    return NextResponse.json({ message: 'Origem da requisição não permitida.' }, { status: 403, headers: noStore });
  }

  if (route === 'sessao/sair' && request.method === 'POST') {
    const response = new NextResponse(null, { status: 204, headers: noStore });
    response.cookies.set(sessionCookie, '', { ...cookieOptions, maxAge: 0 });
    return response;
  }

  if (path.some(segment => !/^[a-z0-9-]+$/.test(segment))) {
    return new Response(null, { status: 404, headers: noStore });
  }

  const login = route === 'usuarios/login' && request.method === 'POST';
  const contentType = request.headers.get('content-type');
  const token = request.cookies.get(sessionCookie)?.value;
  const headers = new Headers();
  if (contentType) headers.set('content-type', contentType);
  if (token && !login) headers.set('authorization', 'Bearer ' + token);

  try {
    const base = (process.env.API_URL || 'http://localhost:8080').replace(/\/$/, '');
    const target = new URL(base + '/' + route);
    target.search = request.nextUrl.search;
    const upstream = await fetch(target, {
      method: request.method,
      headers,
      ...(mutation ? { body: await request.arrayBuffer() } : {}),
      cache: 'no-store',
      redirect: 'manual',
    });

    if (login && upstream.ok) {
      const session = await upstream.json();
      const expires = new Date(session.expiraEm);
      if (typeof session.token !== 'string' || !session.usuario || !Number.isFinite(expires.getTime())) {
        return NextResponse.json({ message: 'A API retornou uma sessão inválida.' }, { status: 502, headers: noStore });
      }
      const response = NextResponse.json(session.usuario, { headers: noStore });
      response.cookies.set(sessionCookie, session.token, { ...cookieOptions, expires });
      return response;
    }

    const responseHeaders = new Headers(noStore);
    const responseType = upstream.headers.get('content-type');
    if (responseType) responseHeaders.set('content-type', responseType);
    return new Response(upstream.body, { status: upstream.status, headers: responseHeaders });
  } catch {
    return NextResponse.json({ message: 'Não foi possível conectar à API. Confira se ela está em execução.' }, { status: 502, headers: noStore });
  }
}

export { proxy as GET, proxy as POST, proxy as PUT, proxy as PATCH, proxy as DELETE };
