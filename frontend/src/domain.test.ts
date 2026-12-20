import { expect, it } from 'vitest';
import { actions, canClose, combined, filterRows, roleId, years, minimum, budget } from './domain';
import type { Application, Match } from './model';

const candidate = { candidateId: 7, specialization: 'Java', experienceYears: 4, salaryExpectation: 150000 };
const match: Match = { ...candidate, name: 'Иван', score: 3, criteria: [] };
const record: Application = { ...candidate, candidateName: 'Иван', applicationId: 18, status:'proposed' };

it('не берёт неизвестную компанию из URL за рекрутера', () => {
  expect(roleId(null)).toBe(0);
  expect(roleId('2')).toBe(2);
  for (const bad of ['0','5','', '2.1','-1','abc']) expect(roleId(bad)).toBeNull();
});

it('руководствуется ролью и текущим статусом, не только баллом', () => {
  expect(actions(0, 'open')).toEqual(['propose']);
  expect(actions(1, 'open')).toEqual([]);
  expect(actions(0, 'open', 'proposed')).toEqual([]);
  expect(actions(1, 'open', 'proposed')).toEqual(['accept','reject']);
  expect(actions(1, 'open', 'accepted')).toEqual(['confirm-offer']);
  expect(actions(0, 'open', 'offer_confirmed')).toEqual(['start']);
  expect(actions(0, 'closed', 'offer_confirmed')).toEqual([]);
  expect(actions(1, 'closed', 'proposed')).toEqual([]);
  expect(actions(0, 'open', 'rejected')).toEqual([]);
  expect(canClose(0, 'open', [record])).toBe(false);
  const started = [{...record, status:'started' as const}];
  expect(canClose(0, 'open', started)).toBe(true);
  expect(canClose(2, 'open', started)).toBe(false);
  expect(canClose(0, 'closed', started)).toBe(false);
});

it('связывает профили по id, фильтрует без изменения исходных данных', () => {
  const pool = [match,{...match, candidateId:5, score:1}];
  const rows = combined(pool,[record],false);
  expect(rows[0].application).toEqual(record);
  expect(rows[1].application).toBeUndefined();
  expect(filterRows(rows, ' ивАН ', 'fresh').map(r => r.candidateId)).toEqual([5]);
  expect(filterRows(rows, 'JAVA', 'perfect')).toEqual([rows[0]]);
  expect(filterRows(combined([], [record], true), '', 'proposed')[0].name).toBe('Иван');
  expect(filterRows(rows,'нет','all')).toEqual([]);
  expect(pool).toHaveLength(2);
});

it('склоняет опыт и не подставляет валюту или диапазон при фиксированной ставке', () => {
  expect([1, 2, 11, 21].map(years)).toEqual(['1 год', '2 года','11 лет','21 год']);
  expect([0, 1, 5].map(minimum)).toEqual(['Без опыта','От 1 года','От 5 лет']);
  expect(budget(100,100)).toBe('100');
  expect(budget(100,200)).toBe('100 – 200');
});

it('сортирует отфильтрованных кандидатов, сохраняя исходный порядок API отдельно', () => {
  const rows = combined([match,{...match,name:'Анна',candidateId:8,score:1,salaryExpectation:90000}],[],false);
  const ids = (order:string) => filterRows(rows,'','all',order).map(r => r.candidateId);
  expect(ids('salary')).toEqual([8,7]);
  expect(ids('name')).toEqual([8,7]);
  expect(ids('-name')).toEqual([7,8]);
  expect(ids('score')).toEqual([8,7]);
  expect(ids('-score')).toEqual([7,8]);
  expect(ids('')).toEqual([7,8]);
});
