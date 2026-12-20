import { afterEach, expect, it, vi } from 'vitest';
import { api } from './api';

afterEach(() => { vi.unstubAllGlobals(); });

it('передаёт роль и ID компании только для компании', async () => {
  const fetcher = vi.fn(async (_url: string, _init: RequestInit) => Response.json([]));
  vi.stubGlobal('fetch', fetcher);
  await api(2).vacancies();
  await api(0).vacancies();
  const headers = fetcher.mock.calls.map(([, options]) => new Headers(options.headers));
  expect(headers[0].get('X-Role')).toBe('COMPANY');
  expect(headers[0].get('X-Company-Id')).toBe('2');
  expect(headers[1].get('X-Role')).toBe('RECRUITER');
  expect(headers[1].has('X-Company-Id')).toBe(false);
});

it('использует пути и JSON контроллеров для отправки, отказа, оффера и релокации', async () => {
  const fetcher = vi.fn(async (_url: string, _init: RequestInit) => Response.json({}));
  vi.stubGlobal('fetch', fetcher);
  await api(0).propose(12, 21);
  await api(2).decide(31, 'reject', 'Стаж');
  await api(2).decide(32, 'confirm-offer');
  await api(0).mark(41, false);
  expect(fetcher.mock.calls.map(([url, init]) => [url, init.method, init.body])).toEqual([
    ['/api/v1/applications', 'POST', '{"vacancyId":12,"candidateId":21}'],
    ['/api/v1/applications/31/reject', 'POST', '{"reason":"Стаж"}'],
    ['/api/v1/applications/32/confirm-offer', 'POST', undefined],
    ['/api/v1/relocation-items/41', 'PATCH', '{"completed":false}'],
  ]);
});

it('не скрывает конфликт, запрет доступа и не-JSON при сбое прокси', async () => {
  vi.stubGlobal('fetch', vi.fn()
    .mockResolvedValueOnce(Response.json({code:'DUPLICATE_APPLICATION'}, {status:409}))
    .mockResolvedValueOnce(Response.json({code:'FORBIDDEN'}, {status:403}))
    .mockResolvedValueOnce(new Response('<p>proxy error</p>', {status:502})));
  await expect(api(0).propose(1,2)).rejects.toMatchObject({status:409, message: expect.stringMatching(/уже/)});
  await expect(api(2).applications(1)).rejects.toMatchObject({status:403});
  await expect(api(0).matches(1)).rejects.toMatchObject({status:502});
});

it('сохраняет кириллицу, кавычки и запятые в CSV и добавляет UTF-8 BOM', async () => {
  const text = 'name\r\n"Анна, ""QA"""\r\n';
  vi.stubGlobal('fetch', vi.fn().mockResolvedValueOnce(new Response(text, {headers:{'content-type':'text/csv; charset=UTF-8'}}))
    .mockResolvedValueOnce(new Response('<html></html>')));
  const csv = await api(1).csv(1);
  expect(await csv.text()).toBe(text);
  expect(new Uint8Array(await csv.slice(0,3).arrayBuffer())).toEqual(new Uint8Array([239,187,191]));
  await expect(api(1).csv(1)).rejects.toMatchObject({status:502});
});
