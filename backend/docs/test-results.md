# Результаты тестирования

Команды выполняются из корня репозитория.

~~~bash
cd backend
mvn clean test
~~~

Результат:

~~~text
Tests run: 18, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
~~~

Состав проверок:

- unit-тесты: MatchingServiceTest (4), ApplicationStatusTest (1);
- интеграционные тесты: MatchingApiTest (1), ApplicationFlowApiTest (3), AccessControlApiTest (1), AnalyticsApiTest (1), PersistenceRestartTest (1), CsvExportApiTest (1), PerVacancyAnalyticsApiTest (1), ValidationApiTest (2), SpecializationsApiTest (2).

Тесты используют H2 в режиме PostgreSQL и не требуют установленного PostgreSQL. Они проверяют основные сценарии, некорректные поля, запрещённые переходы, права доступа, повторные операции и сохранность данных после перезапуска.
