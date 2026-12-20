# API Bridge360

Базовый URL: http://127.0.0.1:8080.

## Заголовки

| Заголовок | Обязательность | Значение |
|---|---|---|
| X-Role | Всегда | RECRUITER или COMPANY |
| X-Company-Id | Для COMPANY | ID существующей компании, например 1 |
| Content-Type | Для запросов с телом | application/json |

Ошибки возвращаются в формате:

~~~json
{
  "code": "CONFLICT",
  "message": "Vacancy is closed",
  "details": null
}
~~~

Коды: 400 - некорректный ввод, 403 - нет прав, 404 - объект не найден, 409 - конфликт статуса или повторная операция.

## Операции

| Метод | Путь | Роль | Назначение |
|---|---|---|---|
| GET | /health | публичный | Проверка живости |
| POST | /api/v1/vacancies | COMPANY | Создать вакансию |
| GET | /api/v1/vacancies | COMPANY, RECRUITER | Список доступных вакансий |
| GET | /api/v1/vacancies/specializations | RECRUITER | Специализации открытых вакансий для формы создания кандидата |
| GET | /api/v1/vacancies/{id} | COMPANY, RECRUITER | Карточка вакансии |
| POST | /api/v1/vacancies/{id}/close | RECRUITER | Закрыть вакансию |
| POST | /api/v1/candidates | RECRUITER | Создать кандидата |
| GET | /api/v1/candidates/{id} | RECRUITER, COMPANY | Карточка кандидата |
| GET | /api/v1/vacancies/{id}/matches | RECRUITER | Подбор по вакансии |
| POST | /api/v1/applications | RECRUITER | Предложить кандидата |
| GET | /api/v1/vacancies/{id}/applications | COMPANY, RECRUITER | Кандидатуры по вакансии |
| POST | /api/v1/applications/{id}/accept | COMPANY | Принять предложение |
| POST | /api/v1/applications/{id}/reject | COMPANY | Отклонить предложение |
| POST | /api/v1/applications/{id}/confirm-offer | COMPANY | Подтвердить офер |
| POST | /api/v1/applications/{id}/start | RECRUITER | Зафиксировать выход |
| GET | /api/v1/applications/{id}/history | COMPANY, RECRUITER | История решений |
| GET | /api/v1/applications/{id}/relocation | RECRUITER | Чек-лист релокации |
| PATCH | /api/v1/relocation-items/{id} | RECRUITER | Отметить пункт чек-листа |
| GET | /api/v1/analytics/summary | COMPANY, RECRUITER | Сводная аналитика |
| GET | /api/v1/vacancies/{id}/applications.csv | COMPANY, RECRUITER | CSV-выгрузка |
| GET | /api/v1/analytics/vacancies | COMPANY, RECRUITER | Предложения по вакансиям |

## Сквозной сценарий

Ниже пример для чистой базы после выполнения `schema.sql` и `seed.sql`. ID в вашей базе могут отличаться, если вы уже создавали записи.

### 1. Проверка сервиса

~~~bash
curl -s http://127.0.0.1:8080/health
~~~

~~~json
{"status":"UP"}
~~~

### 2. Вакансии

~~~bash
curl -s -H "X-Role: RECRUITER" http://127.0.0.1:8080/api/v1/vacancies
~~~

~~~json
[
  {"id":1,"companyId":1,"title":"Java-разработчик","specialization":"Java","minExperienceYears":3,"salaryBudgetMax":200000.00,"salaryMin":150000.00,"status":"open"},
  {"id":2,"companyId":2,"title":"Инженер по тестированию","specialization":"QA","minExperienceYears":2,"salaryBudgetMax":150000.00,"salaryMin":100000.00,"status":"open"}
]
~~~

~~~bash
curl -s -H "X-Role: COMPANY" -H "X-Company-Id: 1" http://127.0.0.1:8080/api/v1/vacancies
~~~

Компания 1 видит только свою вакансию V1.

#### Специализации для создания кандидата

~~~bash
curl -s -H "X-Role: RECRUITER" http://127.0.0.1:8080/api/v1/vacancies/specializations
~~~

~~~json
["Java", "QA"]
~~~

В список попадают специализации открытых вакансий всех компаний в алфавитном порядке. Регистр и пробелы по краям при сравнении игнорируются. Если открытых вакансий нет, ответ будет `[]`. Для роли `COMPANY` запрос вернёт 403.

Выбранную строку передайте в поле `specialization` при `POST /api/v1/candidates`.

### 3. Подбор по V1

~~~bash
curl -s -H "X-Role: RECRUITER" http://127.0.0.1:8080/api/v1/vacancies/1/matches
~~~

~~~json
[
  {
    "candidateId":1,"name":"Иван","specialization":"Java","experienceYears":4,"salaryExpectation":180000.00,"score":3,
    "criteria":[
      {"name":"specialization","passed":true,"explanation":"Специализация совпадает"},
      {"name":"experience","passed":true,"explanation":"Опыт достаточен"},
      {"name":"salary","passed":true,"explanation":"Ожидания в пределах бюджета"}
    ]
  },
  {
    "candidateId":2,"name":"Анна","specialization":"Java","experienceYears":1,"salaryExpectation":190000.00,"score":2,
    "criteria":[
      {"name":"specialization","passed":true,"explanation":"Специализация совпадает"},
      {"name":"experience","passed":false,"explanation":"Опыта недостаточно: 1 < 3"},
      {"name":"salary","passed":true,"explanation":"Ожидания в пределах бюджета"}
    ]
  },
  {
    "candidateId":3,"name":"Олег","specialization":"QA","experienceYears":1,"salaryExpectation":230000.00,"score":0,
    "criteria":[
      {"name":"specialization","passed":false,"explanation":"Специализация не совпадает: QA != Java"},
      {"name":"experience","passed":false,"explanation":"Опыта недостаточно: 1 < 3"},
      {"name":"salary","passed":false,"explanation":"Ожидания превышают бюджет: 230000.00 > 200000.00"}
    ]
  }
]
~~~

### 4. Предложение кандидатур

~~~bash
curl -s -X POST http://127.0.0.1:8080/api/v1/applications \
  -H "Content-Type: application/json" \
  -H "X-Role: RECRUITER" \
  -d '{"vacancyId":1,"candidateId":1}'
~~~

~~~json
{"id":1,"vacancyId":1,"candidateId":1,"status":"proposed"}
~~~

Аналогично создаётся вторая кандидатура на K2:

~~~bash
curl -s -X POST http://127.0.0.1:8080/api/v1/applications \
  -H "Content-Type: application/json" \
  -H "X-Role: RECRUITER" \
  -d '{"vacancyId":1,"candidateId":2}'
~~~

~~~json
{"id":2,"vacancyId":1,"candidateId":2,"status":"proposed"}
~~~

Повторное предложение той же пары возвращает 409:

~~~json
{"code":"DUPLICATE_APPLICATION","message":"Candidate already proposed to this vacancy","details":null}
~~~

### 5. Кандидатуры по вакансии

~~~bash
curl -s -H "X-Role: COMPANY" -H "X-Company-Id: 1" \
  http://127.0.0.1:8080/api/v1/vacancies/1/applications
~~~

~~~json
[
  {"applicationId":1,"candidateId":1,"candidateName":"Иван","specialization":"Java","experienceYears":4,"salaryExpectation":180000.00,"status":"proposed"},
  {"applicationId":2,"candidateId":2,"candidateName":"Анна","specialization":"Java","experienceYears":1,"salaryExpectation":190000.00,"status":"proposed"}
]
~~~

### 6. Отклонение предложения

~~~bash
curl -s -X POST http://127.0.0.1:8080/api/v1/applications/2/reject \
  -H "Content-Type: application/json" \
  -H "X-Role: COMPANY" -H "X-Company-Id: 1" \
  -d '{"reason":"Недостаточно опыта"}'
~~~

~~~json
{"id":2,"vacancyId":1,"candidateId":2,"status":"rejected"}
~~~

Пустая причина возвращает 400:

~~~json
{"code":"VALIDATION_ERROR","message":"Rejection reason must not be blank","details":null}
~~~

### 7. Принятие и подтверждение офера

~~~bash
curl -s -X POST http://127.0.0.1:8080/api/v1/applications/1/accept \
  -H "X-Role: COMPANY" -H "X-Company-Id: 1"
~~~

~~~json
{"id":1,"vacancyId":1,"candidateId":1,"status":"accepted"}
~~~

~~~bash
curl -s -X POST http://127.0.0.1:8080/api/v1/applications/1/confirm-offer \
  -H "X-Role: COMPANY" -H "X-Company-Id: 1"
~~~

~~~json
{"id":1,"vacancyId":1,"candidateId":1,"status":"offer_confirmed"}
~~~

Недопустимый переход возвращает 409:

~~~json
{"code":"INVALID_STATUS","message":"Offer can be confirmed only for accepted application","details":null}
~~~

Повторный `confirm-offer` возвращает 409 `ALREADY_CONFIRMED` и не создаёт новые пункты чек-листа.

### 8. Чек-лист релокации

~~~bash
curl -s -H "X-Role: RECRUITER" http://127.0.0.1:8080/api/v1/applications/1/relocation
~~~

~~~json
[
  {"id":1,"itemName":"Разрешение на работу","completed":false},
  {"id":2,"itemName":"Виза","completed":false},
  {"id":3,"itemName":"Жильё","completed":false},
  {"id":4,"itemName":"Первичное обустройство","completed":false}
]
~~~

~~~bash
curl -s -X PATCH http://127.0.0.1:8080/api/v1/relocation-items/1 \
  -H "Content-Type: application/json" \
  -H "X-Role: RECRUITER" \
  -d '{"completed":true}'
~~~

~~~json
{"id":1,"itemName":"Разрешение на работу","completed":true}
~~~

Повторная отметка возвращает 200 и не создаёт новую запись. Чек-лист доступен после выхода на работу и закрытия вакансии.

### 9. Выход на работу и закрытие вакансии

~~~bash
curl -s -X POST http://127.0.0.1:8080/api/v1/applications/1/start \
  -H "X-Role: RECRUITER"
~~~

~~~json
{"id":1,"vacancyId":1,"candidateId":1,"status":"started"}
~~~

~~~bash
curl -s -X POST http://127.0.0.1:8080/api/v1/vacancies/1/close \
  -H "X-Role: RECRUITER"
~~~

~~~json
{"id":1,"companyId":1,"title":"Java-разработчик","specialization":"Java","minExperienceYears":3,"salaryBudgetMax":200000.00,"salaryMin":150000.00,"status":"closed"}
~~~

После закрытия вакансии новые предложения и переходы по её кандидатурам возвращают 409 `VACANCY_CLOSED`, а чек-лист остаётся доступным рекрутеру.

### 10. История решений

~~~bash
curl -s -H "X-Role: RECRUITER" http://127.0.0.1:8080/api/v1/applications/1/history
~~~

~~~json
[
  {"fromStatus":null,"toStatus":"proposed","role":"recruiter","reason":null,"createdAt":"2026-12-19T19:08:41.111218"},
  {"fromStatus":"proposed","toStatus":"accepted","role":"company","reason":null,"createdAt":"2026-12-19T19:08:41.127566"},
  {"fromStatus":"accepted","toStatus":"offer_confirmed","role":"company","reason":null,"createdAt":"2026-12-19T19:08:41.176722"},
  {"fromStatus":"offer_confirmed","toStatus":"started","role":"recruiter","reason":null,"createdAt":"2026-12-19T19:08:41.207290"}
]
~~~

Для отклонённой кандидатуры в истории будет запись с `toStatus: "rejected"` и сохранённой причиной в поле `reason`.

### 11. Сводная аналитика

~~~bash
curl -s -H "X-Role: RECRUITER" http://127.0.0.1:8080/api/v1/analytics/summary
~~~

~~~json
{"vacancies":{"open":1,"closed":1},"applications":{"proposed":0,"accepted":0,"rejected":1,"offerConfirmed":0,"started":1}}
~~~

~~~bash
curl -s -H "X-Role: COMPANY" -H "X-Company-Id: 1" http://127.0.0.1:8080/api/v1/analytics/summary
~~~

~~~json
{"vacancies":{"open":0,"closed":1},"applications":{"proposed":0,"accepted":0,"rejected":1,"offerConfirmed":0,"started":1}}
~~~

Компания 2 видит только свои данные: одна открытая вакансия и нулевые счётчики кандидатур.

### 12. CSV и аналитика по вакансиям

~~~bash
curl -s -H "X-Role: RECRUITER" http://127.0.0.1:8080/api/v1/vacancies/1/applications.csv
~~~

~~~text
application_id,candidate_id,candidate_name,specialization,experience_years,salary_expectation,status
1,1,Иван,Java,4,180000.00,started
2,2,Анна,Java,1,190000.00,rejected
~~~

~~~bash
curl -s -H "X-Role: RECRUITER" http://127.0.0.1:8080/api/v1/analytics/vacancies
~~~

~~~json
[
  {"vacancyId":1,"title":"Java-разработчик","proposals":2},
  {"vacancyId":2,"title":"Инженер по тестированию","proposals":0}
]
~~~

### 13. Проверка доступа и ошибок

| Ситуация | Ответ |
|---|---|
| Компания 2 запрашивает вакансию или кандидатуры компании 1 | 403 `FORBIDDEN` |
| Компания 2 запрашивает историю кандидатуры по вакансии компании 1 | 403 `FORBIDDEN` |
| Рекрутер вызывает `accept`, `reject` или `confirm-offer` | 403 `FORBIDDEN` |
| Компания вызывает `start` или изменяет чек-лист | 403 `FORBIDDEN` |
| Компания запрашивает карточку кандидата, не предложенного на её вакансии | 403 `FORBIDDEN` |
| Нет заголовка `X-Role` | 400 `MISSING_ROLE` |
| Неизвестная роль | 400 `INVALID_ROLE` |
| `COMPANY` без `X-Company-Id` | 400 `MISSING_COMPANY` |
| Неизвестная вакансия или кандидат | 404 |
| Некорректные обязательные поля | 400 `VALIDATION_ERROR` |
| Недопустимый переход статуса | 409 `INVALID_STATUS` |
| Закрытая вакансия | 409 `VACANCY_CLOSED` |
| Повторное предложение пары | 409 `DUPLICATE_APPLICATION` |
