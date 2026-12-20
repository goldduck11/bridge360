import { useRef, useState } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { api, ApiError } from './api';
import { companyName, verbs, type Action, type Row } from './domain';
import type { Vacancy } from './model';
import { Modal } from './ui';

const messages: Record<Action,string> = {
  propose:'Кандидатура отправлена компании', accept:'Кандидатура одобрена', reject:'Отказ сохранён',
  'confirm-offer':'Оффер подтверждён', start:'Выход на работу отмечен', close:'Вакансия закрыта',
};
export interface Selection {action:Action; person?:Row}
interface Props {
  selection:Selection; company:number; vacancy:Vacancy;
  cancel:()=>void; complete:(text:string, showSent:boolean)=>void;
}
export function DecisionDialog({selection, company, vacancy, cancel, complete}: Props) {
  const { action, person } = selection;
  const client = useQueryClient();
  const [reason,setReason] = useState('');
  const [error,setError] = useState('');
  const [pending,setPending] = useState(false);
  const locked = useRef(false);

  async function submit() {
    if (locked.current) return;
    if (action === 'reject' && (!reason.trim() || reason.length > 500)) {
      setError('Укажите причину отказа: от 1 до 500 символов.');
      return;
    }
    const bridge = api(company);
    locked.current = true;
    setPending(true);
    setError('');
    try {
      if (action === 'close') {
        const closed = await bridge.close(vacancy.id);
        client.setQueryData<Vacancy[]>([company,'vacancies'], list => list?.map(v => v.id === closed.id ? closed : v));
      } else if (action === 'propose' && person) {
        await bridge.propose(vacancy.id,person.candidateId);
      } else if (action !== 'propose' && person?.application) {
        await bridge.decide(person.application.applicationId, action, reason.trim());
      } else throw new Error('Выберите кандидата заново.');
      // После закрытия API перестаёт отдавать подбор — не запрашиваем его повторно.
      await client.invalidateQueries({predicate:q => q.queryKey[0] === company && q.queryKey[1] !== 'matches'});
      complete(messages[action], true);
    } catch (e) {
      if (e instanceof ApiError && e.status === 409) {
        await client.invalidateQueries({queryKey:[company]});
        complete(e.message, false);
      } else {
        setError(e instanceof Error ? e.message : 'Не удалось сохранить решение.');
        locked.current = false;
        setPending(false);
      }
    }
  }
  return <Modal title={`${verbs[action]}?`} busy={pending} onClose={cancel}>
    <form className="decision" onSubmit={e => { e.preventDefault(); void submit(); }}>
      <p>{person && `${person.name} · `}{vacancy.title} · {companyName(vacancy.companyId)}</p>
      {action === 'close' && <p>Новые предложения и изменения статуса станут недоступны. История и чек-лист сохранятся. Открыть вакансию повторно нельзя.</p>}
      {action === 'reject' && <label>Причина отказа<textarea value={reason} onChange={e => setReason(e.target.value)}
        rows={3} maxLength={500} required disabled={pending}/><small>{reason.length} / 500</small></label>}
      {error && <p className="error" role="alert">{error}</p>}
      <div className="buttons">
        <button type="button" className="btn btn-secondary" disabled={pending} onClick={cancel}>Отмена</button>
        <button className={'btn '+(['close','reject'].includes(action) ? 'btn-danger':'btn-primary')} disabled={pending}>
          {pending ? 'Сохраняем…' : verbs[action]}
        </button>
      </div>
    </form>
  </Modal>;
}
