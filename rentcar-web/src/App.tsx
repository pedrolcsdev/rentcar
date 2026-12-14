'use client';

import { useEffect, useRef, useState, type FormEvent } from 'react';
import DatePicker from './modules/reservations/DatePicker';
import { plateValue, currencyCents } from './modules/administration/vehicle-fields.mjs';
import { rentalDays } from './modules/reservations/date-utils.mjs';
import { phoneDigits, validPhone } from './modules/account/phone.mjs';

import type { Category, Vehicle, User, Reservation, Editable } from './shared/types';
import { errorMessage, money, api, send, Notice, ApiError } from './shared/common';
import { AccountModal } from './modules/account/AccountModal';
import { Catalog } from './modules/catalog/Catalog';
import { CarArt } from './modules/catalog/CarArt';
import { ReservationRows } from './modules/reservations/ReservationRows';
import { AdminViews } from './modules/administration/AdminViews';
export default function App() {
 const [page,setPage]=useState('catalogo'), [categories,setCategories]=useState<Category[]>([]), [cars,setCars]=useState<Vehicle[]>([]), [loading,setLoading]=useState(false), [error,setError]=useState(''), [reservationError,setReservationError]=useState(''), [notice,setNotice]=useState(''), [selected,setSelected]=useState<Vehicle | null>(null), [filters,setFilters]=useState({categoriaId:'',cambio:''});
 const [user,setUser]=useState<User | null>(null), [sessionReady,setSessionReady]=useState(false), [accountModal,setAccountModal]=useState<'entrar' | 'conta' | null>(null), [accountError,setAccountError]=useState(''), [pendingReservations,setPendingReservations]=useState(false), [rentalDates,setRentalDates]=useState({dataInicio:'',dataFim:''}), [reservations,setReservations]=useState<Reservation[]>([]), [users,setUsers]=useState<User[]>([]), [editing,setEditing]=useState<Editable | null>(null), [busy,setBusy]=useState(false), [sessionError,setSessionError]=useState('');
 const catalogRequest = useRef(0);
 const [revision, setRevision] = useState(0);
 const sessionVersion = useRef(0);
 const [adminCars, setAdminCars] = useState<Vehicle[]>([]);
 const [adminReservations, setAdminReservations] = useState<Reservation[]>([]);
 const adminPages = ['categorias','veiculos','usuarios','reservas-admin'];
 const catName=(id: number)=>categories.find(c=>c.id===id)?.nome || 'Categoria';

 function resetAccount(account: User | null, message: string) {
  sessionVersion.current++;
  setUser(account);
  setUsers([]);
  setAdminCars([]);
  setAdminReservations([]);
  setReservations([]);
  setSelected(null);
  setAccountModal(null);
  setPendingReservations(false);
  setPage('catalogo');
  setLoading(false);
  setSessionError(message);
 }

 async function handleProtectedError(error: unknown, version: number, report: (message: string) => void = setError) {
  if (version !== sessionVersion.current) return;
  if (error instanceof ApiError && error.status === 401) {
   resetAccount(null, 'Sua sessão terminou. Entre novamente.');
   return;
  }
  if (error instanceof ApiError && error.status === 403) {
   const current: User | null = await api('/usuarios/me').catch(() => null);
   if (version !== sessionVersion.current) return;
   if (current && current.perfil !== user?.perfil) {
    resetAccount(current, error.message);
    return;
   }
  }
  report(errorMessage(error));
 }

 async function loadCatalog(f=filters) { const request = ++catalogRequest.current; setLoading(true); setError(''); try { const q=new URLSearchParams(Object.entries(f).filter(([,v])=>v)); const [c,v]=await Promise.all([api('/categorias'),api('/veiculos/catalogo'+(q.size?'?'+q:''))]); if(request===catalogRequest.current){setCategories(c);setCars(v)} } catch(e){if(request===catalogRequest.current)setError(errorMessage(e))} finally{if(request===catalogRequest.current)setLoading(false)} }

 useEffect(()=>{setError('');setNotice('');setEditing(null);setSelected(null);if(page==='catalogo')loadCatalog(filters);return () => {catalogRequest.current++;};},[page]);

 useEffect(() => {
  if (!user || page === 'catalogo') return;
  let active = true;
  const version = sessionVersion.current;
  const isCurrent = () => active && version === sessionVersion.current;
  setLoading(true);
  setError('');

  async function loadPage() {
   switch (page) {
    case 'minhas': {
     const [list, vehicles]: [Reservation[], Vehicle[]] = await Promise.all([api('/reservas/minhas'), api('/veiculos/catalogo')]);
     const images = new Map(vehicles.map(vehicle => [vehicle.id, vehicle.imagemUrl]));
     if (isCurrent()) setReservations(list.map(reservation => ({ ...reservation, veiculoImagemUrl: images.get(reservation.veiculoId) ?? reservation.veiculoImagemUrl ?? null })));
     break;
    }
    case 'categorias': {
     const [current, list]: [User, Category[]] = await Promise.all([api('/usuarios/me'), api('/categorias')]);
     if (!isCurrent()) return;
     if (current.perfil !== 'ADMIN') {
      resetAccount(current, 'O perfil de administrador é necessário para acessar a gestão.');
      return;
     }
     setCategories(list);
     break;
    }
    case 'veiculos': {
     const [list, vehicles] = await Promise.all([api('/categorias'), api('/veiculos')]);
     if (isCurrent()) {
      setCategories(list);
      setAdminCars(vehicles);
     }
     break;
    }
    case 'usuarios': {
     const list: User[] = await api('/usuarios');
     if (isCurrent()) setUsers(list);
     break;
    }
    case 'reservas-admin': {
     const [list, vehicles]: [Reservation[], Vehicle[]] = await Promise.all([api('/reservas'), api('/veiculos')]);
     const images = new Map(vehicles.map(vehicle => [vehicle.id, vehicle.imagemUrl]));
     if (isCurrent()) setAdminReservations(list.map(reservation => ({ ...reservation, veiculoImagemUrl: images.get(reservation.veiculoId) ?? reservation.veiculoImagemUrl ?? null })));
     break;
    }
   }
  }

  loadPage().catch((error: unknown) => {
   if (isCurrent()) return handleProtectedError(error, version);
  }).finally(() => {
   if (isCurrent()) setLoading(false);
  });
  return () => { active = false; };
 }, [page, user, revision]);

 function refreshPage() { setRevision(value => value + 1); }

 async function action(fn: () => Promise<unknown>, success: string, refresh: (() => void) | null, reportError: (message: string) => void = setError) {
  const version = sessionVersion.current;
  setBusy(true);
  reportError('');
  setNotice('');
  try {
   await fn();
   if (version !== sessionVersion.current) return;
   if (success) setNotice(success);
   refresh?.();
  } catch (error) {
   await handleProtectedError(error, version, reportError);
  } finally {
   setBusy(false);
  }
 }

 function navigate(p: string) {
  if (adminPages.includes(p) && user?.perfil !== 'ADMIN') return;
  if (p === 'minhas' && !user) {
   setPendingReservations(true);
   openAccountModal('entrar');
   return;
  }
  if (p === 'minhas' && page !== p) {
   setReservations([]);
   setLoading(true);
  }
  setPage(p);
  window.scrollTo({top:0,behavior:'smooth'});
 }

 function openAccountModal(mode: 'entrar' | 'conta') { setAccountError(''); setAccountModal(mode); }
 function closeAccountModal() { setAccountModal(null); setPendingReservations(false); setAccountError(''); }

 useEffect(() => {
  let active = true;
  api('/usuarios/me', { cache: 'no-store' }).then((account: User) => {
   if (active) setUser(account);
  }).catch((error: unknown) => {
   if (active && !(error instanceof ApiError && error.status === 401)) {
    setSessionError('Não foi possível verificar sua sessão.');
   }
  }).finally(() => { if (active) setSessionReady(true); });
  return () => { active = false; };
 }, []);

 async function cancel(id: number) {
  if (!user || !window.confirm('Cancelar esta reserva?')) return;
  await action(() => api('/reservas/' + id + '/cancelar', send('PATCH')), 'Reserva cancelada.', refreshPage);
 }

 function finishAccount(account: User) {
  sessionVersion.current++;
  setUser(account);
  setAccountModal(null);
  setSessionError('');
  if (pendingReservations && account.perfil === 'CLIENTE') {
   setLoading(true);
   setPage('minhas');
  }
  setPendingReservations(false);
 }

 async function accountAction(fn: () => Promise<void>) {
  setBusy(true);
  setAccountError('');
  try { await fn(); } catch (error) { setAccountError(errorMessage(error)); } finally { setBusy(false); }
 }

 async function signIn(credentials: object) {
  finishAccount(await api('/usuarios/login', send('POST', credentials)));
 }

 function submitAccount(e: FormEvent<HTMLFormElement>) {
  e.preventDefault();
  const form = e.currentTarget;
  const data = Object.fromEntries(new FormData(form));
  data.telefone = phoneDigits(String(data.telefone));
  if (!validPhone(String(data.telefone))) {
   setAccountError('Informe um telefone válido com DDD.');
   return;
  }
  accountAction(async () => {
   await api('/usuarios', send('POST', data));
   form.reset();
   try {
    await signIn({ email: data.email, senha: data.senha });
    setNotice('Conta criada.');
   } catch {
    setAccountModal('entrar');
    setAccountError('Conta criada. Entre com seu e-mail e sua senha.');
   }
  });
 }

 function submitLogin(e: FormEvent<HTMLFormElement>) {
  e.preventDefault();
  const data = Object.fromEntries(new FormData(e.currentTarget));
  accountAction(() => signIn(data));
 }

 async function logout() {
  setBusy(true);
  setSessionError('');
  try {
   await api('/sessao/sair', send('POST'));
   resetAccount(null, 'Você saiu da conta.');
  } catch (error) {
   setSessionError(errorMessage(error));
  } finally {
   setBusy(false);
  }
 }

 function openVehicle(car: Vehicle){setSelected(car);setRentalDates({dataInicio:'',dataFim:''});setReservationError('');setNotice('');}
 function reserveVehicle() {
  if (!selected) return;
  if (!rentalDates.dataInicio || !rentalDates.dataFim || rentalDates.dataFim <= rentalDates.dataInicio) {
   setReservationError('Escolha a retirada e uma devolução posterior para continuar.');
   return;
  }
  if (!user) { openAccountModal('entrar'); return; }
  if (user.perfil !== 'CLIENTE') {
   setReservationError('A reserva exige uma conta de cliente.');
   return;
  }
  action(async () => {
   const reservation: Reservation = await api('/reservas', send('POST', { veiculoId: selected.id, ...rentalDates }));
   setSelected(null);
   setNotice('Reserva confirmada. Total: ' + money(reservation.valorTotal) + '.');
  }, '', null, setReservationError);
 }
 function submitCategory(e: FormEvent<HTMLFormElement>){e.preventDefault();const form=e.currentTarget;const data=Object.fromEntries(new FormData(form));action(()=>api('/categorias'+(editing?`/${editing.id}`:''),send(editing?'PUT':'POST',data)),editing?'Categoria atualizada.':'Categoria cadastrada.',()=>{setEditing(null);form.reset();refreshPage()})}
 function submitVehicle(e: FormEvent<HTMLFormElement>){e.preventDefault();const form=e.currentTarget;const d=Object.fromEntries(new FormData(form));const data={...d,marca:String(d.marca).trim(),modelo:String(d.modelo).trim(),ano:String(d.ano),placa:plateValue(String(d.placa)),valorDiaria:Number(currencyCents(String(d.valorDiaria)))/100,categoriaId:Number(d.categoriaId),imagemUrl:d.imagemUrl||null,cambio:d.cambio||null};action(()=>api('/veiculos'+(editing?`/${editing.id}`:''),send(editing?'PUT':'POST',data)),editing?'Veículo atualizado.':'Veículo cadastrado.',()=>{setEditing(null);form.reset();refreshPage()})}
 const days = rentalDays(rentalDates.dataInicio, rentalDates.dataFim);
 const visibleCars = cars;
 function filterCatalog(next: typeof filters) { setFilters(next); loadCatalog(next); }
 const carIcon = <svg viewBox="0 0 32 20" fill="none" stroke="currentColor" strokeWidth="1.5" aria-hidden="true"><path d="M3 13l2-5 5-1 4-4h8l4 4 3 2v5h-3m-17 0H5m7 0h10M10 7h15M3 13v2h3m20-1v1h3"/><circle cx="9" cy="15" r="2.5"/><circle cx="24" cy="15" r="2.5"/></svg>;
 return <><a className="skip" href="#main">Ir para o conteúdo</a><header><div className="header-inner"><button className="brand" onClick={()=>navigate('catalogo')} aria-label="RentCar, início"><svg className="brand-symbol" viewBox="0 0 48 48" aria-hidden="true"><path fill="#2f8cff" d="M24 3C12.4 3 3 12.4 3 24s9.4 21 21 21c7.5 0 14.1-3.9 17.8-9.8l-8-4.7A12 12 0 1 1 34 17l-5 3h15V5l-3.4 6.1A20.9 20.9 0 0 0 24 3Z"/><path fill="#fff" d="M15 23h15v4H15z"/></svg><span>RentCar</span></button><nav aria-label="Navegação principal"><button type="button" aria-current={page==='catalogo'?'page':undefined} className={`nav-primary${page==='catalogo'?' active':''}`} onClick={()=>navigate('catalogo')}>Alugar um carro</button>{user?.perfil!=='ADMIN'&&<button type="button" disabled={!sessionReady} aria-current={page==='minhas'?'page':undefined} className={`nav-secondary${page==='minhas'?' active':''}`} onClick={()=>navigate('minhas')}>Minhas reservas</button>}</nav><div className="header-account">{user?<details className="account-menu"><summary className="account-name" aria-label={`Abrir menu da conta de ${user.nome}`}><span>{user.nome.split(' ')[0]}</span><svg viewBox="0 0 16 16" aria-hidden="true"><path d="m4 6 4 4 4-4"/></svg></summary><div className="account-dropdown"><div className="account-summary"><strong>{user.nome}</strong><span>{user.email}</span><small>{user.perfil==='ADMIN'?'Administrador':'Cliente'}</small></div><div className="account-menu-actions">{user.perfil==='ADMIN'?<button type="button" onClick={e=>{e.currentTarget.closest('details')?.removeAttribute('open');navigate('categorias')}}>Administração</button>:<button type="button" disabled={!sessionReady} onClick={e=>{e.currentTarget.closest('details')?.removeAttribute('open');navigate('minhas')}}>Minhas reservas</button>}<button type="button" disabled={busy} onClick={e=>{e.currentTarget.closest('details')?.removeAttribute('open');logout()}}>Sair</button></div></div></details>:<><button className="account-link" disabled={!sessionReady} onClick={()=>openAccountModal('entrar')}>Entrar</button><button className="header-cta" disabled={!sessionReady} onClick={()=>openAccountModal('conta')}>Criar conta</button></>}</div></div></header><main id="main">
 {sessionError&&<div className="container"><Notice text={sessionError}/></div>}
 {page==='catalogo'&&<Catalog {...{visibleCars,categories,filters,filterCatalog,carIcon,error,notice,loading,catName,openVehicle}}/>}
 {page!=='catalogo'&&(!adminPages.includes(page)||user?.perfil==='ADMIN')&&<section className="container inner-page">{['categorias','veiculos','usuarios','reservas-admin'].includes(page)&&<><span className="overline">ÁREA DE GESTÃO</span><h1>Gerencie a Rentcar.</h1><p className="lead">Acompanhe e atualize os dados da operação.</p><div className="tabs">{[['categorias','Categorias'],['veiculos','Veículos'],['usuarios','Usuários'],['reservas-admin','Reservas']].map(([p,n])=><button key={p} className={page===p?'active':''} onClick={()=>navigate(p)}>{n}</button>)}</div></>}
 {page==='minhas'&&<><span className="overline">SUAS VIAGENS</span><h1>Minhas reservas.</h1>{!sessionReady?<div className="empty">Verificando sua sessão…</div>:user?<><p className="lead">Acompanhe suas reservas, {user.nome.split(' ')[0]}.</p>{loading?<div className="empty">Carregando reservas…</div>:<ReservationRows items={reservations} cancel={cancel}/>}</>:<div className="panel narrow"><h2>Acesse suas reservas</h2><p>Crie sua conta para fazer e acompanhar suas reservas.</p><div className="form-actions"><button className="primary" onClick={()=>openAccountModal('conta')}>Criar conta</button><button className="secondary" onClick={()=>openAccountModal('entrar')}>Entrar</button></div></div>}</>}
 <AdminViews {...{page,categories,cars:adminCars,users,reservations:adminReservations,editing,setEditing,submitCategory,submitVehicle,busy,loading,catName,action,refreshPage,cancel}}/>
 <Notice text={error} error/><Notice text={notice}/></section>}
 {selected&&<div className="overlay" onClick={()=>setSelected(null)}><section className="dialog" role="dialog" aria-modal="true" aria-labelledby="detail-title" onClick={e=>e.stopPropagation()}><button className="close" onClick={()=>setSelected(null)} aria-label="Fechar detalhes">×</button><CarArt car={selected}/><div className="dialog-content"><span className="tag">{catName(selected.categoriaId)}</span><h2 id="detail-title">{selected.marca} {selected.modelo}</h2><p>{selected.ano} · {selected.descricao||'Confira a disponibilidade para sua viagem.'}</p><div className="detail-price">{money(selected.valorDiaria)} <small>/ diária</small></div><div className="form-grid"><DatePicker vehicleId={selected.id} value={rentalDates} onChange={period=>{setRentalDates(period);setReservationError('')}}/>{days>0&&<div className="rental-summary" aria-live="polite"><div><span>{days} {days===1?'diária':'diárias'} × {money(selected.valorDiaria)}</span><strong>{money(Math.round(Number(selected.valorDiaria)*100)*days/100)}</strong></div><small>Total estimado para o período</small></div>}<button type="button" className="primary"  disabled={busy||!sessionReady} onClick={reserveVehicle}>{busy?'Confirmando…':'Reservar veículo'}</button><Notice text={reservationError} error/><Notice text={notice}/></div></div></section></div>}

 {accountModal&&<AccountModal {...{accountModal,busy,closeAccountModal,submitLogin,submitAccount,accountError,setAccountError,setAccountModal}}/>}

 </main><footer><div className="container footer-inner"><span className="brand footer-brand"><svg className="brand-symbol" viewBox="0 0 48 48" aria-hidden="true"><path fill="#2f8cff" d="M24 3C12.4 3 3 12.4 3 24s9.4 21 21 21c7.5 0 14.1-3.9 17.8-9.8l-8-4.7A12 12 0 1 1 34 17l-5 3h15V5l-3.4 6.1A20.9 20.9 0 0 0 24 3Z"/><path fill="#fff" d="M15 23h15v4H15z"/></svg><span>RentCar</span></span><p>Seu caminho começa com uma boa escolha.</p></div></footer></>;
}

