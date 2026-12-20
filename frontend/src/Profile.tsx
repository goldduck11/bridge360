import { useQuery } from '@tanstack/react-query';
import { Check, ChevronRight, Mail, Send, X } from 'lucide-react';
import { api } from './api';
import { actions, labels, minimum, money, verbs, years, type Action, type Row } from './domain';
import type { Match, Vacancy } from './model';
import { Tracking } from './tracking/Tracking';

export function Avatar({person}: {person:Row}) {
  const text = person.name.trim().split(/\s+/).slice(0,2).map(w => w[0]).join('');
  return <span aria-hidden="true" className={'avatar color'+person.candidateId%4}>{text}</span>;
}

function Criteria({match, vacancy:v}: {match:Match; vacancy:Vacancy}) {
  const specs = {
    specialization:['Специализация', match.specialization + (match.specialization.toLowerCase() === v.specialization.toLowerCase() ? '' : `, требуется ${v.specialization}`)],
    experience:['Опыт работы', `${years(match.experienceYears)}, ${v.minExperienceYears ? 'нужно '+minimum(v.minExperienceYears).toLowerCase() : 'опыт не требуется'}`],
    salary:['Зарплатные ожидания', `${money(match.salaryExpectation)} при бюджете до ${money(v.salaryBudgetMax)}`],
  };
  return <div className="checks">{match.criteria.map(c => {
    const [label, value] = specs[c.name] ?? [c.name,c.explanation];
    return <div className="criterion" key={c.name}>
      <span className={c.passed ? 'pass':'fail'} role="img" aria-label={c.passed ? 'Соответствует':'Не соответствует'}>
        {c.passed ? <Check size={16}/> : <X size={16}/>}
      </span>
      <div><strong>{label}</strong><small>{value}</small></div>
    </div>;
  })}</div>;
}

interface Props {
  person:Row; company:number; vacancy:Vacancy;
  act:(action:Action)=>void; openDetails:()=>void;
}
export function Profile({person:p, company, vacancy, act, openDetails}:Props) {
  const { match, application } = p;
  const allowed = actions(company, vacancy.status, application?.status);
  const contact = useQuery({queryKey:[company,'candidate',p.candidateId],
    queryFn:({signal}) => api(company).candidate(p.candidateId,signal)});
  return <>
    <div className="summary">
      <Avatar person={p}/>
      <div><h2>{p.name}</h2><small>{p.specialization} · {years(p.experienceYears)}{!match && ` · ${money(p.salaryExpectation)}`}</small></div>
      {match && <span className={'ring s'+match.score} aria-label={`Совпало ${match.score} из 3`}>
        <svg viewBox="0 0 48 48" aria-hidden="true">
          <circle cx="24" cy="24" r="21"/><circle cx="24" cy="24" r="21" pathLength="3" strokeDasharray={`${match.score} 3`}/>
        </svg><strong>{match.score}</strong>/3
      </span>}
    </div>
    {contact.data?.email && <p className="contact"><Mail size={16}/>{contact.data.email}</p>}
    {contact.isError && <button className="link" onClick={() => contact.refetch()}>Повторить загрузку контакта</button>}
    {match && <Criteria match={match} vacancy={vacancy}/>}
    {application && <div className="progress">
      <span className={'status '+application.status}>{labels[application.status]}</span>
      {match && <button className="link" onClick={openDetails}>Подробнее <ChevronRight size={16}/></button>}
    </div>}
    {!!allowed.length && <div className="buttons">{allowed.map(action =>
      <button key={action} className={'btn '+(action === 'reject' ? 'btn-secondary':'btn-primary')} onClick={() => act(action)}>
        {action === 'propose' && <Send size={17}/>}{verbs[action]}
      </button>)}</div>}
    {application && !match && <Tracking key={application.applicationId} company={company} application={application}/>}
  </>;
}
