import { useState } from 'react';
import type { Reservation } from '../../shared/types';
import { date, money } from '../../shared/common';

function ReservationImage({ url, brand, model }: { url?: string | null; brand: string; model: string }) {
 const [failed, setFailed] = useState(false);
 return url && !failed ? <img className="reservation-image" src={url} alt={`Foto do ${brand} ${model}`} loading="lazy" onError={() => setFailed(true)} /> : <div className="reservation-image reservation-image-empty" aria-label="Foto do veículo indisponível"><svg viewBox="0 0 220 90" aria-hidden="true"><path d="M23 59l10-19 29-5 21-19h63l24 19 22 7 7 17v12h-12a14 14 0 0 1-28 0H68a14 14 0 0 1-28 0H23zM69 35l19-14h55l18 14z"/><circle cx="54" cy="70" r="8"/><circle cx="173" cy="70" r="8"/></svg><span>Foto indisponível</span></div>;
}

export function ReservationRows({ items, admin=false, cancel }: { items: Reservation[]; admin?: boolean; cancel: (id: number) => void }) {
 return items.length ? <div className="records">{items.map(r=><article className="record" key={r.id}><div className="reservation-car"><ReservationImage url={r.veiculoImagemUrl} brand={r.veiculoMarca} model={r.veiculoModelo}/><div><span className="eyebrow">RESERVA #{r.id}</span><h3>{r.veiculoMarca} {r.veiculoModelo}</h3>{admin&&<p>Cliente: {r.usuarioNome}</p>}<p>{date(r.dataInicio)} — {date(r.dataFim)}</p></div></div><div className="record-end"><span className={`status ${r.status==='CANCELADA'?'muted':''}`}>{r.status==='CONFIRMADA'?'Confirmada':'Cancelada'}</span><strong>{money(r.valorTotal)}</strong>{r.status==='CONFIRMADA'&&<button className="text-button danger" onClick={()=>cancel(r.id)}>Cancelar reserva</button>}</div></article>)}</div> : <div className="empty">Nenhuma reserva encontrada.</div>;
}
