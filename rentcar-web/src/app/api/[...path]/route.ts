import { NextRequest } from 'next/server';

async function proxy(request: NextRequest, { params }: { params: Promise<{ path: string[] }> }) {
  const { path } = await params;
  const base = (process.env.API_URL || 'http://localhost:8080').replace(/\/$/, '');
  const target = new URL(base + '/' + path.map(encodeURIComponent).join('/'));
  target.search = request.nextUrl.search;
  try {
    const contentType = request.headers.get('content-type');
    const response = await fetch(target, {
      method: request.method,
      headers: contentType ? { 'content-type': contentType } : {},
      ...(request.method !== 'GET' && request.method !== 'HEAD' ? { body: await request.arrayBuffer() } : {}),
      cache: 'no-store',
      redirect: 'manual',
    });
    const responseType = response.headers.get('content-type');
    return new Response(response.body, { status: response.status, headers: responseType ? { 'content-type': responseType } : {} });
  } catch {
    return Response.json({ message: 'Não foi possível conectar à API. Confira se ela está em execução.' }, { status: 502 });
  }
}
export { proxy as GET, proxy as POST, proxy as PUT, proxy as PATCH, proxy as DELETE };
