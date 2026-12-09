'use client';

import { useEffect, useId, useRef, useState } from 'react';
import { getLocalTimeZone, parseDate, today, type CalendarDate } from '@internationalized/date';
import {
  Button, CalendarCell, CalendarGrid, CalendarGridBody, CalendarGridHeader,
  CalendarHeaderCell, Heading, I18nProvider, RangeCalendar, type DateRange,
} from 'react-aria-components';
import { addDays, monthDays } from './date-utils.mjs';

const formatDate = (value: string) => new Intl.DateTimeFormat('pt-BR', { day: '2-digit', month: 'short', year: 'numeric', timeZone: 'UTC' }).format(new Date(value + 'T00:00:00Z'));

export default function DatePicker({ value, onChange, vehicleId }: {
  value: { dataInicio: string; dataFim: string };
  onChange: (period: { dataInicio: string; dataFim: string }) => void;
  vehicleId?: number;
}) {
  const id = useId();
  const [open, setOpen] = useState(false);
  const [focus, setFocus] = useState<CalendarDate>(() => value.dataInicio ? parseDate(value.dataInicio) : today(getLocalTimeZone()));
  const [availability, setAvailability] = useState<Record<string, boolean>>({});
  const [status, setStatus] = useState<'idle' | 'loading' | 'checking' | 'error'>('idle');
  const [message, setMessage] = useState('');
  const [retry, setRetry] = useState(0);
  const root = useRef<HTMLDivElement>(null);
  const trigger = useRef<HTMLButtonElement | null>(null);
  const request = useRef(0);
  const currentDay = today(getLocalTimeZone());
  const month = focus.toString().slice(0, 7);
  const range: DateRange | null = value.dataInicio && value.dataFim
    ? { start: parseDate(value.dataInicio), end: parseDate(value.dataFim) }
    : null;

  function close() {
    request.current++;
    setOpen(false);
    trigger.current?.focus();
  }

  useEffect(() => {
    if (!open) return;
    function dismiss(event: MouseEvent) { if (!root.current?.contains(event.target as Node)) { request.current++; setOpen(false); } }
    function escape(event: KeyboardEvent) { if (event.key === 'Escape') { event.stopPropagation(); request.current++; setOpen(false); trigger.current?.focus(); } }
    document.addEventListener('mousedown', dismiss);
    document.addEventListener('keydown', escape);
    return () => { document.removeEventListener('mousedown', dismiss); document.removeEventListener('keydown', escape); };
  }, [open]);

  useEffect(() => {
    if (!open || !vehicleId) return;
    const controller = new AbortController();
    const dates = monthDays(month).days.filter(day => day >= currentDay.toString());
    setAvailability({});
    setStatus('loading');
    if (!dates.length) { setStatus('idle'); return () => controller.abort(); }
    const query = new URLSearchParams({ dataInicio: dates[0], dataFim: addDays(dates[dates.length - 1], 1) });
    fetch('/api/veiculos/' + vehicleId + '/periodos-ocupados?' + query, { signal: controller.signal })
      .then(async response => {
        if (!response.ok) throw new Error('availability');
        const periods: unknown = await response.json();
        if (!Array.isArray(periods) || periods.some(p => typeof p.dataInicio !== 'string' || typeof p.dataFim !== 'string')) throw new Error('availability');
        setAvailability(Object.fromEntries(dates.map(day => [day, !periods.some(p => p.dataInicio <= day && day < p.dataFim)])));
        setStatus('idle');
      })
      .catch(() => { if (!controller.signal.aborted) setStatus('error'); });
    return () => controller.abort();
  }, [open, vehicleId, month, retry, currentDay.toString()]);

  async function selectRange(selected: DateRange | null) {
    if (!selected) return;
    const dataInicio = selected.start.toString();
    const dataFim = selected.end.toString();
    if (dataInicio >= dataFim) { setMessage('Escolha uma devolução posterior à retirada.'); return; }
    setMessage('');
    const serial = ++request.current;
    if (vehicleId) {
      setStatus('checking');
      try {
        const query = new URLSearchParams({ dataInicio, dataFim });
        const response = await fetch('/api/veiculos/' + vehicleId + '/disponibilidade?' + query);
        if (!response.ok) throw new Error('availability');
        const available: unknown = await response.json();
        if (serial !== request.current) return;
        if (typeof available !== 'boolean') throw new Error('availability');
        if (!available) { setStatus('idle'); setMessage('O período inclui dias ocupados. Escolha outras datas.'); return; }
      } catch {
        if (serial !== request.current) return;
        setStatus('idle');
        setMessage('Não foi possível verificar o período. Tente novamente.');
        return;
      }
    }
    if (serial !== request.current) return;
    setStatus('idle');
    onChange({ dataInicio, dataFim });
    close();
  }

  const openCalendar = (element: HTMLButtonElement) => {
    trigger.current = element;
    if (open) { close(); return; }
    setMessage('');
    setFocus(value.dataInicio ? parseDate(value.dataInicio) : today(getLocalTimeZone()));
    setOpen(true);
  };

  return <div className="date-picker range-picker" ref={root}>
    {([['Retirada', value.dataInicio], ['Devolução', value.dataFim]] as const).map(([label, day]) =>
      <button key={label} type="button" className="date-trigger" aria-expanded={open} aria-controls={open ? id : undefined} onClick={event => openCalendar(event.currentTarget)}>
        <span><strong>{label}</strong><span className={day ? 'date-value' : 'date-placeholder'}>{day ? formatDate(day) : 'Selecione uma data'}</span></span>
        <svg width="21" height="21" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" aria-hidden="true"><rect x="3.5" y="5.5" width="17" height="15" rx="2"/><path d="M7.5 3v5M16.5 3v5M3.5 10h17"/></svg>
      </button>
    )}
    {open && <div className="calendar range-calendar" id={id}>
      <I18nProvider locale="pt-BR">
        <RangeCalendar aria-label="Selecione a retirada e a devolução" minValue={currentDay}
          value={range} onChange={selectRange} focusedValue={focus} onFocusChange={setFocus}
          isDisabled={status !== 'idle'}>
          <div className="calendar-heading"><Button slot="previous" aria-label="Mês anterior">‹</Button><Heading/><Button slot="next" aria-label="Próximo mês">›</Button></div>
          <CalendarGrid className="rac-grid">
            <CalendarGridHeader>{day => <CalendarHeaderCell>{day}</CalendarHeaderCell>}</CalendarGridHeader>
            <CalendarGridBody>{day => <CalendarCell date={day} className={'calendar-day' + (availability[day.toString()] === false ? ' occupied' : '')} aria-describedby={availability[day.toString()] === false ? id + '-occupied' : undefined} aria-label={formatDate(day.toString()) + (availability[day.toString()] === false ? ', diária ocupada' : vehicleId && availability[day.toString()] === true ? ', diária disponível' : '')}/>}</CalendarGridBody>
          </CalendarGrid>
        </RangeCalendar>
      </I18nProvider>
      <span id={id + '-occupied'} className="sr-only">Diária ocupada</span>
      <div className="calendar-foot" aria-live="polite">
        {status === 'loading' ? 'Consultando disponibilidade…' : status === 'checking' ? 'Verificando o período…' : status === 'error' ? <span>Não foi possível consultar as datas. <button type="button" onClick={() => setRetry(retry + 1)}>Tentar novamente</button></span> : message || (vehicleId ? <span><i className="available-dot"/> Disponível <i className="unavailable-dot"/> Diária ocupada<br/>Selecione a retirada e depois a devolução.</span> : 'Selecione a retirada e depois a devolução.')}
      </div>
    </div>}
  </div>;
}
