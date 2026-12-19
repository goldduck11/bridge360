# Модель данных

## Таблицы

- companies: id, name.
- candidates: id, full_name, email (nullable), specialization, experience_years, expected_salary.
- vacancies: id, company_id, title, specialization, required_experience, salary_min, salary_max, status.
- applications: id, vacancy_id, candidate_id, status, created_at, updated_at; UNIQUE (vacancy_id, candidate_id).
- application_history: id, application_id, from_status, to_status, role, reason, created_at.
- relocation_items: id, application_id, item_name, completed, completed_at; UNIQUE (application_id, item_name).

## Связи и ограничения

Внешние ключи:

- `applications.vacancy_id` ссылается на `vacancies.id`: кандидатура не может ссылаться на несуществующую вакансию.
- `applications.candidate_id` ссылается на `candidates.id`: кандидатура не может ссылаться на несуществующего кандидата.
- `application_history.application_id` ссылается на `applications.id`: запись истории принадлежит существующей кандидатуре.
- `relocation_items.application_id` ссылается на `applications.id`: пункт чек-листа принадлежит существующей кандидатуре.

Проверки значений:

- `experience_years >= 0`.
- `expected_salary > 0` и `salary_min > 0`, а также `salary_max >= salary_min`.
- Статус вакансии может быть только `OPEN` или `CLOSED`.
- Статус кандидатуры может быть только `PROPOSED`, `ACCEPTED`, `REJECTED`, `OFFER_CONFIRMED` или `STARTED`.
- Пара `(vacancy_id, candidate_id)` в `applications` уникальна: одного кандидата нельзя предложить на одну вакансию дважды.
- Пара `(application_id, item_name)` в `relocation_items` уникальна: пункт чек-листа не дублируется.

## Изменения для существующей БД

Файл update_v2.sql:
- снимает NOT NULL с candidates.email;
- создаёт applications, application_history, relocation_items;
- добавляет кандидатов K1/K2/K3, если их нет.

## Индексы

Индексы нужны для ускорения поиска и соединения таблиц. На данные они не влияют, но помогают базе быстрее находить нужные строки:

- `vacancies(company_id)` - вакансии конкретной компании.
- `applications(vacancy_id)` - кандидатуры по вакансии.
- `applications(candidate_id)` - кандидатуры по кандидату.
- `applications(status)` - подсчёт кандидатур по статусам для аналитики.
- `application_history(application_id)` - история конкретной кандидатуры.
- `relocation_items(application_id)` - чек-лист конкретной кандидатуры.