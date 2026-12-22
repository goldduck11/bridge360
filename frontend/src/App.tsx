import { useEffect, useState } from 'react';
import { Link, Navigate, Route, Routes, useLocation, useMatch, useNavigate, useSearchParams } from 'react-router-dom';
import { QueryClient, QueryClientProvider, useQuery, useQueryClient } from '@tanstack/react-query';
import { BriefcaseBusiness, Building2, ChartColumn, Check, Plus, UserRound } from 'lucide-react';
import { api } from './api';
import { companyName, demoCompanies, roleId } from './domain';
import type { NewCandidate, NewVacancy } from './model';
import { CandidateForm, VacancyForm } from './forms/CreateForms';
import { Dropdown, Failure, Loading, Modal } from './ui';
import { Directory, Analytics } from './Overview';
import { Workspace } from './Workspace';

export function App() {
  const [query] = useSearchParams();
  const company = roleId(query.get('company'));
  if (company === null) return <main className="wrap feedback"><h1>Неизвестная демороль</h1>
    <Link to="/">Вернуться к подбору</Link></main>;
  return <Session key={company} company={company} />;
}

// На каждой смене роли создаётся свой клиент: старая выдача не попадёт в другой кабинет.
function Session({company}: {company:number}) {
  const [client] = useState(() => new QueryClient({defaultOptions:{
    queries:{ retry:false, staleTime:0, refetchOnWindowFocus:true }, mutations:{retry:false},
  }}));
  useEffect(() => () => { client.clear(); }, [client]);
  return <QueryClientProvider client={client}><Cabinet company={company}/></QueryClientProvider>;
}

function Cabinet({company}: {company:number}) {
  const client = useQueryClient();
  const navigate = useNavigate();
  const { pathname, search } = useLocation();
  const [current] = useSearchParams();
  const id = Number(useMatch('/vacancies/:id')?.params.id);
  const [creating, setCreating] = useState(false);
  const [saving, setSaving] = useState(false);
  const [message,setMessage] = useState('');
  const suffix = company ? `?company=${company}` : '';
  const isStats = pathname === '/analytics';
  const list = useQuery({queryKey:[company,'vacancies'], queryFn:({signal}) => api(company).vacancies(signal)});
  const specializations = useQuery({
    queryKey: [company, 'specializations'],
    queryFn: ({signal}) => api(company).specializations(signal),
    enabled: creating && !company,
  });
  const vacancies = list.data ?? [];
  const vacancy = vacancies.find(v => v.id === id);
  const firstOpen = vacancies.find(v => v.status === 'open');
  const first = firstOpen ?? vacancies[0];
  const title = company ? 'Создать вакансию' : 'Добавить кандидата';

  useEffect(() => {
    document.title = `${isStats ? 'Аналитика' : vacancy?.title ?? 'Вакансии'} · Bridge360`;
  }, [isStats, vacancy?.title]);
  useEffect(() => {
    if (!message) return;
    const timer = window.setTimeout(() => setMessage(''), 5500);
    return () => window.clearTimeout(timer);
  }, [message]);

  async function create(values: NewCandidate | NewVacancy) {
    setSaving(true);
    try {
      if ('title' in values) {
        const result = await api(company).createVacancy(values);
        client.setQueryData([company, 'vacancies'], [...vacancies.filter(v => v.id !== result.id),result]);
        setMessage('Вакансия создана');
        navigate(`/vacancies/${result.id}${suffix}`);
      } else {
        const result = await api(company).createCandidate(values);
        const target = vacancy?.status === 'open' ? vacancy : firstOpen;
        setMessage(target ? 'Кандидат добавлен в базу' : `Кандидат №${result.id} добавлен. Подбор доступен в открытых вакансиях.`);
        if (target) navigate(`/vacancies/${target.id}?candidate=${result.id}`);
      }
      setCreating(false);
      await client.invalidateQueries({queryKey:[company]});
    } finally { setSaving(false); }
  }

  const notFound = <section className="surface feedback"><h1>Вакансия недоступна</h1>
    <p>Проверьте ссылку и выбранную демороль.</p><Link to={'/vacancies'+suffix}>Все вакансии</Link></section>;
  return <>
    <a className="skip" href="#workspace">К содержанию</a>
    <header className="topbar"><div className="wrap top">
      <Link to={'/'+suffix} className="brand"><img src="/mark.svg" width="36" height="36" alt=""/>Bridge<span>360</span></Link>
      <nav aria-label="Разделы">
        <Link aria-current={!isStats ? 'page':undefined} to={'/vacancies'+suffix}><BriefcaseBusiness/>Вакансии</Link>
        <Link aria-current={isStats ? 'page':undefined} to={'/analytics'+suffix}><ChartColumn/>Аналитика</Link>
      </nav>
      <button className="btn btn-primary new" onClick={() => setCreating(true)} aria-label={title} disabled={saving}>
        <Plus size={18}/><span>{title}</span>
      </button>
      <div className="profile"><Dropdown title="Сменить демороль" label={<>
        <span className="profile-icon">{company ? <Building2/> : <UserRound/>}</span>
        <span><small>Демороль</small>{company ? companyName(company) : 'Рекрутер'}</span>
      </>}>
        {[0, ...demoCompanies.keys()].map(next => {
          const sameVacancy = vacancy && (!next || next === vacancy.companyId);
          const path = isStats || sameVacancy || pathname === '/vacancies' ? pathname : '/';
          const params = new URLSearchParams();
          if (next) params.set('company', String(next));
          if (sameVacancy && (company || current.get('tab') === 'sent')) {
            if (!next) params.set('tab','sent');
            const candidate = current.get('candidate');
            if (candidate) params.set('candidate',candidate);
          }
          const to = next === company ? {pathname,search} : {pathname:path,search:params.toString()};
          return <Link key={next} to={to} aria-current={next === company ? 'true':undefined}>
            {next ? `Компания: ${companyName(next)}` : 'Рекрутер'}{next === company && <Check size={17}/>}
          </Link>;
        })}
      </Dropdown></div>
    </div></header>
    <main id="workspace" className="wrap" tabIndex={-1}>
      {list.isPending ? <Loading/> : list.isError ? <Failure error={list.error} retry={list.refetch}/> :
        <Routes>
          <Route path="/" element={<Navigate replace to={(first ? `/vacancies/${first.id}` : '/vacancies')+suffix}/>}/>
          <Route path="/vacancies" element={<Directory company={company} vacancies={vacancies}/>}/>
          <Route path="/vacancies/:id" element={vacancy
            ? <Workspace key={vacancy.id} vacancy={vacancy} vacancies={vacancies} company={company} notify={setMessage}/>
            : notFound}/>
          <Route path="/analytics" element={<Analytics company={company}/>}/>
          <Route path="*" element={<section className="surface feedback"><h1>Страница не найдена</h1><Link to={'/'+suffix}>На главную</Link></section>}/>
        </Routes>}
    </main>
    {creating && <Modal title={title} busy={saving} onClose={() => setCreating(false)}>
      {company ? <VacancyForm onCancel={() => setCreating(false)} onSave={create}/> :
        <CandidateForm specialization={vacancy?.status === 'open' ? vacancy.specialization : undefined}
          options={specializations.data} unavailable={specializations.isError}
          onCancel={() => setCreating(false)} onSave={create}/>}
    </Modal>}
    <div className="toast" role="status">{message}</div>
  </>;
}
