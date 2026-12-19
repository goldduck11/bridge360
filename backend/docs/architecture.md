# Архитектура Bridge360

## Схема

~~~text
HTTP -> Tomcat 11 -> ApiServlet -> Router -> Handler -> Service -> Repository -> Hibernate/JPA -> PostgreSQL
~~~

Приложение - модульный монолит: embedded Tomcat, Hibernate 7, PostgreSQL, HikariCP, Jackson.

## Слои

| Слой | Пакет | Ответственность |
|---|---|---|
| HTTP | server | ApiServlet, Router, Request, Response, RequestContext, ErrorHandler |
| Common | common | ApiException, ErrorResponse, Validator |
| Module | module | Регистрация маршрутов фичи |
| Controller | */controller | Handler-ы, разбор path и body |
| Service | */service | Бизнес-правила, проверки, транзакции |
| Repository | */repository | JPQL, EntityManagerFactory.callInTransaction |
| Model | */model | JPA-сущности и enum-статусы |
| DTO | */dto | Запросы и ответы API |

## Ключевые решения

- Один ApiServlet на /api/v1/*, маршруты регистрируются модулями.
- Транзакции через EntityManagerFactory.callInTransaction.
- Сущности не отдаются наружу, только DTO.
- Статусы в API в нижнем регистре, в БД - имена enum.
- Для существующей БД используется update_v2.sql.
- Hibernate validate в основном режиме, create-drop/update в тестах на H2.
- Java 21, как в исходном проекте; версии Tomcat 11, Hibernate 7 и PostgreSQL не меняются.

## Модули

- VacancyModule: /api/v1/vacancies
- CandidateModule: /api/v1/candidates
- MatchingModule: /api/v1/vacancies/{id}/matches
- ApplicationModule: /api/v1/applications, /api/v1/vacancies/{id}/applications, history, csv
- RelocationModule: /api/v1/applications/{id}/relocation, /api/v1/relocation-items/{id}
- AnalyticsModule: /api/v1/analytics/summary, /api/v1/analytics/vacancies