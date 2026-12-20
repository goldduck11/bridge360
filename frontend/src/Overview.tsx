import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { ChevronRight, BriefcaseBusiness } from 'lucide-react';
import { api } from './api';
import { budget, companyName, labels, minimum } from './domain';
import type { Vacancy } from './model';
import { Failure, Loading, SearchBox } from './ui';

export function Directory({ company, vacancies }: { company:number; vacancies:Vacancy[] }) {
  const [text,setText] = useState('');
  const [status,setStatus] = useState('');
  const visible = vacancies.filter(v => (!status || status === v.status) &&
    `${v.title} ${v.specialization} ${companyName(v.companyId)}`.toLowerCase().includes(text.trim().toLowerCase()));
  const openCount = vacancies.filter(v => v.status === 'open').length;
  return <>
    <section className="banner">
      <div className="overline">{company ? companyName(company) : 'Все компании'}</div>
      <h1>Вакансии</h1><p className="specs">Открыто: {openCount} · Закрыто: {vacancies.length - openCount}</p>
    </section>
    <section className="surface directory" aria-label="Все вакансии">
      <div className="toolbar">
        <SearchBox label="Поиск вакансий" value={text} change={setText}/>
        <select aria-label="Статус вакансии" value={status} onChange={e => setStatus(e.target.value)}>
          <option value="">Все статусы</option><option value="open">Открытые</option><option value="closed">Закрытые</option>
        </select>
      </div>
      {visible.map(v => <Link className="job" key={v.id} to={`/vacancies/${v.id}${company ? `?company=${company}`:''}`}>
        <span className="profile-icon"><BriefcaseBusiness/></span>
        <span><strong>{v.title}</strong><small>{companyName(v.companyId)} · {v.specialization}</small></span>
        <span>{minimum(v.minExperienceYears)}<small>Опыт работы</small></span>
        <span>{budget(v.salaryMin,v.salaryBudgetMax)}<small>Бюджет</small></span>
        <span className={'status '+v.status}>{v.status === 'open' ? 'Открыта' : 'Закрыта'}</span><ChevronRight/>
      </Link>)}
      {visible.length === 0 && <div className="feedback"><h2>{vacancies.length ? 'Ничего не найдено' : 'Пока нет вакансий'}</h2>
        {vacancies.length ? <button className="btn btn-secondary" onClick={() => {setText(''); setStatus('');}}>Сбросить фильтры</button>
          : <p>{company ? 'Нажмите «Создать вакансию», чтобы начать подбор.' : 'Новые вакансии появятся здесь после публикации компанией.'}</p>}
      </div>}
    </section>
  </>;
}

export function Analytics({ company }: {company:number}) {
  const stats = useQuery({queryKey:[company,'stats'], queryFn:({signal}) =>
    Promise.all([api(company).summary(signal), api(company).stats(signal)])});
  if (stats.isPending) return <Loading/>;
  if (stats.isError) return <Failure error={stats.error} retry={stats.refetch}/>;
  const [{vacancies, applications}, byVacancy] = stats.data;
  const counts = { ...applications, offer_confirmed:applications.offerConfirmed };
  const total = Object.values(applications).reduce((a,b) => a+b, 0);
  return <>
    <section className="banner"><div className="overline">{company ? companyName(company) : 'Все компании'}</div>
      <h1>Аналитика</h1><p className="specs">Открыто вакансий: {vacancies.open} · Закрыто: {vacancies.closed}</p>
    </section>
    <div className="layout">
      <section className="surface stats"><h2>Предложения по вакансиям</h2>
        {byVacancy.map(v => <Link key={v.vacancyId} to={`/vacancies/${v.vacancyId}?tab=sent${company ? `&company=${company}` : ''}`}>
          {v.title}<strong>{v.proposals}</strong><ChevronRight/>
        </Link>)}
        {!byVacancy.length && <p>Пока нет вакансий.</p>}
      </section>
      <section className="surface stats"><h2>Текущие статусы</h2>
        {(Object.keys(labels) as Array<keyof typeof labels>).map(key => <div key={key}>
          <p>{labels[key]}<strong>{counts[key]}</strong></p>
          <progress aria-label={labels[key]} value={counts[key]} max={total || 1}/>
        </div>)}
      </section>
    </div>
  </>;
}
