import type { ReactNode } from 'react';
export const errorMessage = (error: unknown) => error instanceof Error ? error.message : 'Não foi possível concluir a operação.';

export const money = (value: number) => new Intl.NumberFormat('pt-BR', {style:'currency', currency:'BRL'}).format(value || 0);
export const date = (value: string) => value ? new Intl.DateTimeFormat('pt-BR', {timeZone:'UTC'}).format(new Date(`${value}T00:00:00Z`)) : '—';
const today = () => { const d = new Date(); return `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')}`; };
export class ApiError extends Error {
  constructor(public readonly status: number, message: string) {
    super(message);
  }
}

export async function api(path: string, options: RequestInit = {}) {
  let response;
  try { response = await fetch(`/api${path}`, { ...options, headers: options.body ? {'Content-Type':'application/json'} : {} }); }
  catch { throw new Error('Não foi possível conectar à API. Confira se ela está em execução.'); }
  if (!response.ok) {
    let data; try { data = await response.json(); } catch { /* response may be empty */ }
    const fallback: Record<number, string> = {400:'Confira os dados informados.',401:path==='/usuarios/login'?'E-mail ou senha inválidos.':'Sua sessão terminou. Entre novamente.',403:'Este usuário não pode realizar esta operação.',404:'Registro não encontrado.',409:'Não foi possível concluir: existe um conflito com outro registro.'};
    throw new ApiError(response.status, data?.detail || data?.message || data?.mensagem || fallback[response.status] || `Não foi possível concluir a operação (${response.status}).`);
  }
  return response.status === 204 ? null : response.json();
}
export const send = (method: string, body?: object) => ({method, ...(body ? {body:JSON.stringify(body)} : {})});
export function Field({label, children}: {label: string; children: ReactNode}) { return <label className="field"><span>{label}</span>{children}</label>; }
export function Notice({text, error=false}: {text: string; error?: boolean}) { return text ? <p className={`notice ${error?'error':''}`} role={error?'alert':'status'}>{text}</p> : null; }
