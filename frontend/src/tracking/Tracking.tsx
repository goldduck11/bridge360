import { useId } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Clock } from 'lucide-react';
import { api } from '../api';
import type { Application, RelocationItem, Status } from '../model';
import './tracking.css';

interface TrackingProps {
  company: number;
  application: Application;
}

const events: Record<Status, string> = {
  proposed: 'Кандидатура отправлена',
  accepted: 'Компания одобрила кандидатуру',
  rejected: 'Компания отклонила кандидатуру',
  offer_confirmed: 'Компания подтвердила оффер',
  started: 'Выход на работу зафиксирован',
};

const dateFormat = new Intl.DateTimeFormat('ru-RU', { dateStyle: 'medium', timeStyle: 'short' });

function EventTime({ value }: { value: string }) {
  const date = new Date(value);
  return Number.isNaN(date.getTime())
    ? <span>Дата неизвестна</span>
    : <time dateTime={value}>{dateFormat.format(date)}</time>;
}

interface RetryProps {
  message: string;
  label: string;
  retry: () => void;
}

function Retry({ message, label, retry }: RetryProps) {
  return (
    <div className="tracking-error" role="alert">
      {message}
      <button type="button" aria-label={label} onClick={retry}>Повторить</button>
    </div>
  );
}

function Relocation({ applicationId }: { applicationId: number }) {
  const heading = useId();
  const client = useQueryClient();
  const queryKey = [0, 'relocation', applicationId] as const;
  const list = useQuery({
    queryKey,
    queryFn: ({ signal }) => api(0).relocation(applicationId, signal),
  });
  const mark = useMutation({
    mutationFn: ({ id, completed }: RelocationItem) => api(0).mark(id, completed),
    retry: false,
    onSuccess: async updated => {
      // Не позволяем начатому до PATCH фоновому запросу вернуть старую отметку.
      await client.cancelQueries({ queryKey, exact: true });
      client.setQueryData<RelocationItem[]>(queryKey, items =>
        items?.map(item => item.id === updated.id ? updated : item),
      );
    },
  });

  return (
    <section className="tracking-section" aria-labelledby={heading}>
      <div className="tracking-header">
        <h3 id={heading}>Релокация</h3>
        {list.data && list.data.length > 0 && (
          <span className="tracking-count" aria-live="polite" aria-atomic="true">
            {list.data.filter(item => item.completed).length} из {list.data.length}
          </span>
        )}
      </div>
      {list.isPending && <p role="status">Загружаем чек-лист…</p>}
      {list.isError && <Retry message="Не удалось загрузить чек-лист." label="Повторить загрузку чек-листа"
        retry={() => void list.refetch()} />}
      {list.data?.length === 0 && <p>Пунктов для релокации пока нет.</p>}
      {list.data?.map(item => (
        <label key={item.id} className="tracking-item">
          <input type="checkbox" checked={item.completed} disabled={mark.isPending}
            onChange={event => mark.mutate({ ...item, completed: event.currentTarget.checked })} />
          <span>{item.itemName}</span>
        </label>
      ))}
      {mark.isPending && <p role="status">Сохраняем отметку…</p>}
      {mark.isError && <Retry message={`Не удалось сохранить пункт «${mark.variables.itemName}».`}
        label="Повторить сохранение" retry={() => mark.mutate(mark.variables)} />}
    </section>
  );
}

export function Tracking({ company, application }: TrackingProps) {
  const heading = useId();
  const { applicationId, status } = application;
  const showRelocation = company === 0 && (status === 'offer_confirmed' || status === 'started');
  const history = useQuery({
    queryKey: [company, 'history', applicationId],
    queryFn: ({ signal }) => api(company).history(applicationId, signal),
    placeholderData: undefined,
  });

  return (
    <>
      {showRelocation && <Relocation applicationId={applicationId} />}
      <section className="tracking-section" aria-labelledby={heading}>
        <div className="tracking-header">
          <h3 id={heading}><Clock size={17} aria-hidden="true" />История решений</h3>
        </div>
        {history.isPending && <p role="status">Загружаем историю…</p>}
        {history.isError && <Retry message="Не удалось загрузить историю решений."
          label="Повторить загрузку истории" retry={() => void history.refetch()} />}
        {history.data?.length === 0 && <p>Решений пока нет.</p>}
        {history.data && history.data.length > 0 && (
          <ol className="tracking-history">
            {history.data.map(entry => (
              <li key={`${entry.createdAt}-${entry.toStatus}`}>
                <span>{events[entry.toStatus]}</span>
                {entry.reason && <p className="tracking-reason">{entry.reason}</p>}
                <EventTime value={entry.createdAt} />
              </li>
            ))}
          </ol>
        )}
      </section>
    </>
  );
}
