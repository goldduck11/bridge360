import { useRef, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowDown, ArrowUp, ArrowUpDown, Banknote, BriefcaseBusiness, Check, ChevronRight, CodeXml, Download, RefreshCw, UsersRound } from 'lucide-react';
import { api } from './api';
import { budget, canClose, combined, companyName, filterRows, labels, minimum, money, years, type Row } from './domain';
import type { Vacancy } from './model';
import { Dropdown, Failure, Loading, SearchBox } from './ui';
import { Avatar, Profile } from './Profile';
import { DecisionDialog, type Selection } from './DecisionDialog';

type Context = { company:number; vacancy:Vacancy; vacancies:Vacancy[] };

function Banner({company, vacancy:v, vacancies}: Context) {
  const suffix = company ? `?company=${company}` : '';
  return <section className="banner">
    <div className="overline"><span className={'state '+v.status}>{v.status === 'open' ? 'Открыта' : 'Закрыта'}</span>
      {companyName(v.companyId)}
    </div>
    <div className="position-title">
      <h1>{v.title}</h1>
      <Dropdown title="Сменить вакансию" label={<span className="sr">Сменить вакансию</span>}>
        {vacancies.map(job => <Link key={job.id} aria-current={v.id === job.id ? 'true':undefined} to={`/vacancies/${job.id}${suffix}`}>
          <span>{job.title}<small>{companyName(job.companyId)} · {job.status === 'open' ? 'Открыта':'Закрыта'}</small></span>
          {v.id === job.id && <Check size={18}/>}
        </Link>)}
        <Link to={'/vacancies'+suffix}>Все вакансии <ChevronRight size={17}/></Link>
      </Dropdown>
    </div>
    <div className="specs"><span><CodeXml/>{v.specialization}</span><span><BriefcaseBusiness/>{minimum(v.minExperienceYears)}</span>
      <span><Banknote/>Бюджет: {budget(v.salaryMin, v.salaryBudgetMax)}</span>
    </div>
  </section>;
}

function Person({ row, selected, pick }: { row:Row; selected:boolean; pick:()=>void }) {
  const {match, application} = row;
  return <button className="row person" aria-pressed={selected} onClick={pick}>
    <span className="identity"><Avatar person={row}/><span><strong>{row.name}</strong>
      <small>{row.specialization} · {years(row.experienceYears)}</small></span></span>
    <span className="salary">{money(row.salaryExpectation)}</span>
    {match ? <span className={'score s'+match.score}>
      <span className="segments" aria-hidden="true"><i/><i/><i/></span>{match.score} из 3
    </span> : application && <span className={'status '+application.status}>{labels[application.status]}</span>}
    <ChevronRight size={16}/>
  </button>;
}

function ExportCsv({company, id}:{company:number; id:number}) {
  const [busy,setBusy] = useState(false);
  const [error,setError] = useState('');
  const button = useRef<HTMLButtonElement>(null);
  async function download() {
    setBusy(true);
    setError('');
    try {
      const file = await api(company).csv(id);
      if (!button.current) return;
      const link = document.createElement('a');
      link.href = URL.createObjectURL(file);
      link.download = `bridge360-${id}.csv`;
      link.click();
      window.setTimeout(() => URL.revokeObjectURL(link.href), 5000);
    } catch (e) { setError(e instanceof Error ? e.message : 'Ошибка выгрузки'); }
    finally { setBusy(false); }
  }
  return <div><button ref={button} className="link" disabled={busy} onClick={download}>
    <Download size={17}/>{busy ? 'Выгружаем…':'Скачать CSV'}
  </button>{error && <p role="alert" className="error">{error}</p>}</div>;
}

interface Props extends Context { notify:(msg:string)=>void }
export function Workspace({company, vacancy, vacancies, notify}:Props) {
  const [params, setParams] = useSearchParams();
  const client = useQueryClient();
  const [selection,setSelection] = useState<Selection | null>(null);
  const detail = useRef<HTMLElement>(null);
  const {id} = vacancy;
  const available = !company && vacancy.status === 'open';
  const sent = !available || params.get('tab') === 'sent';
  const bridge = api(company);
  const applications = useQuery({queryKey:[company,'applications',id], queryFn:({signal}) => bridge.applications(id,signal)});
  const matches = useQuery({queryKey:[company,'matches',id], queryFn:({signal}) => bridge.matches(id,signal), enabled:available});
  const allRows = combined(matches.data ?? [],applications.data ?? [],sent);
  const text = params.get('q') ?? '';
  const filter = params.get('filter') ?? 'all';
  const order = params.get('sort') ?? '';
  const rows = filterRows(allRows,text,filter,order);
  const selected = rows.find(row => row.candidateId === Number(params.get('candidate'))) ?? rows[0];
  const busy = applications.isFetching || matches.isFetching;
  const error = applications.error ?? (!sent && matches.error);
  const pageSize = 10;
  const pageCount = Math.ceil(rows.length/pageSize);
  const page = Math.max(0, Math.floor(rows.indexOf(selected)/pageSize));

  function update(patch: Record<string,string>, replace = false) {
    const next = new URLSearchParams(params);
    for (const [key,value] of Object.entries(patch)) {
      if (value) next.set(key,value); else next.delete(key);
    }
    setParams(next, {replace});
  }
  function showTab(nextSent:boolean, keep = false) {
    update({tab:nextSent ? 'sent':'',candidate:keep && selected ? String(selected.candidateId) : '',q:'',filter:'',sort:''});
  }
  function sortButton(field:string, label:string) {
    const asc = order === field;
    const desc = order === '-'+field;
    const Arrow = asc ? ArrowUp : desc ? ArrowDown : ArrowUpDown;
    const sort = asc ? '-'+field : desc ? '' : field;
    return <button className={field === 'salary' ? 'salary' : undefined} aria-label={`${label}: ${asc ? 'по убыванию' : desc ? 'сбросить сортировку' : 'по возрастанию'}`}
      onClick={() => update({sort,candidate:''})}>{label} <Arrow size={13}/></button>;
  }
  function refresh() { void client.invalidateQueries({queryKey:[company]}); }
  function pick(person:Row) {
    update({candidate:String(person.candidateId)});
    if (window.matchMedia?.('(max-width: 840px)').matches) {
      requestAnimationFrame(() => detail.current?.focus());
    }
  }

  return <>
    <Banner company={company} vacancy={vacancy} vacancies={vacancies}/>
    <div className="layout">
      <section className="surface people" aria-label="Кандидаты">
        <div className="tabs">
          {available && <button aria-pressed={!sent} onClick={() => showTab(false)}>Подбор <b>{matches.data?.length ?? '…'}</b></button>}
          <button aria-pressed={sent} onClick={() => showTab(true)}>{company ? 'Кандидатуры':'Предложенные'} <b>{applications.data?.length ?? '…'}</b></button>
          <button aria-label="Обновить" className="icon-btn" disabled={busy} onClick={refresh}><RefreshCw size={17}/></button>
        </div>
        {error ? <Failure error={error} retry={refresh}/> : applications.isPending || (!sent && matches.isPending) ? <Loading/> : <>
          {allRows.length > 0 && <div className="toolbar">
            <SearchBox label="Имя или специализация" value={text} change={q => update({q,candidate:''},true)}/>
            <select aria-label="Фильтр кандидатов" value={filter} onChange={e => update({filter:e.target.value,candidate:''})}>
              <option value="all">{sent ? 'Все статусы':'Все совпадения'}</option>
              {sent ? Object.entries(labels).map(([key,title]) => <option key={key} value={key}>{title}</option>) : <>
                <option value="perfect">Совпало 3 из 3</option><option value="fresh">Ещё не предложены</option>
              </>}
            </select>
          </div>}
          {rows.length ? <>
            <div className="row labels">
              {sortButton('name','Кандидат')}{sortButton('salary','Ожидания')}
              {sent ? <span>Статус</span> : sortButton('score','Совпадение')}
            </div>
            {rows.slice(page*pageSize,(page+1)*pageSize).map(p =>
              <Person key={p.candidateId} row={p} selected={p === selected} pick={() => pick(p)}/>)}
            {pageCount > 1 && <div className="tools">
              <button className="link" disabled={!page} onClick={() => pick(rows[(page-1)*pageSize])}>Назад</button>
              {page+1} из {pageCount}
              <button className="link" disabled={page+1 === pageCount} onClick={() => pick(rows[(page+1)*pageSize])}>Далее</button>
            </div>}
          </> : <div className="feedback">
            <UsersRound/>
            {allRows.length ? <><h2>Ничего не найдено</h2><button className="link" onClick={() => update({q:'',filter:''})}>Сбросить фильтры</button></>
              : <><h2>{sent ? 'Пока нет предложений':'Пока нет кандидатов'}</h2>
                <p>{company ? 'Здесь появятся кандидаты, которых предложит рекрутер.' : !available ? 'По этой вакансии не было предложений.' :
                  sent ? 'Выберите кандидата во вкладке «Подбор» и предложите его компании.' : 'Добавьте кандидата в базу, чтобы увидеть совпадения.'}</p></>}
          </div>}
          {sent && !!applications.data?.length && <div className="tools">
            <ExportCsv company={company} id={id}/>
            {canClose(company, vacancy.status, applications.data) &&
              <button className="link" onClick={() => setSelection({action:'close'})}>Закрыть вакансию</button>}
          </div>}
        </>}
      </section>
      {!error && !applications.isPending && selected && <aside className="surface profile-card" tabIndex={-1} ref={detail} aria-label="Карточка кандидата">
        <Profile person={selected} company={company} vacancy={vacancy} openDetails={() => showTab(true,true)}
          act={action => setSelection({action,person:selected})}/>
      </aside>}
    </div>
    {selection && <DecisionDialog company={company} vacancy={vacancy} selection={selection} cancel={() => setSelection(null)}
      complete={(message, showSent) => {
        setSelection(null);
        if (showSent) update({tab:'sent',candidate:selection.person ? String(selection.person.candidateId):'',q:'',filter:'',sort:''});
        notify(message);
      }}/>}
  </>;
}
