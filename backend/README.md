# Bridge360 Backend

Бэкенд-сервис для сопровождения международного найма: вакансии, кандидаты, подбор, согласование, офер, релокация и аналитика.

Стек: Java 21, Maven, embedded Tomcat 11, Hibernate 7 (Jakarta Persistence), PostgreSQL, HikariCP, Jackson, Logback.

## Запуск через Docker Compose

Команды ниже выполняются из корня репозитория.

Нужны JDK 21+, Maven, Docker, клиент PostgreSQL (`psql`) и `curl`. Для demo-скрипта также нужен `python3`. Команды приведены для bash-совместимого терминала (Linux, macOS или WSL).

~~~bash
docker compose up -d db
# ждём, пока PostgreSQL в контейнере начнёт принимать подключения
until docker compose exec -T db pg_isready -U bridge360 -h 127.0.0.1 -d bridge360 >/dev/null 2>&1; do sleep 1; done
export DB_URL=jdbc:postgresql://localhost:5432/bridge360
export DB_USER=bridge360
export DB_PASSWORD=bridge360
export PGPASSWORD=bridge360

psql -h localhost -U bridge360 -d bridge360 -v ON_ERROR_STOP=1 -1 -f backend/src/main/resources/db/schema.sql
psql -h localhost -U bridge360 -d bridge360 -v ON_ERROR_STOP=1 -f backend/src/main/resources/db/seed.sql

cd backend
mvn clean package
java -jar target/bridge360.jar
~~~

Сервис поднимется на http://127.0.0.1:8080. Для остановки нажмите `Ctrl+C` в терминале с приложением, затем выполните `docker compose down`.

Для существующей базы, созданной до появления кандидатур и чек-листа, выполните:

~~~bash
PGPASSWORD=bridge360 psql -h localhost -U bridge360 -d bridge360 -v ON_ERROR_STOP=1 -f backend/src/main/resources/db/update_v2.sql
~~~

## Запуск с локальным PostgreSQL

Если PostgreSQL установлен локально, создайте роль и базу:

~~~bash
createuser -h localhost -U postgres --pwprompt bridge360
createdb -h localhost -U postgres -O bridge360 -E UTF8 bridge360
~~~

Затем из корня репозитория выполните команды (вместо `<пароль>` укажите пароль роли bridge360):

~~~bash
export DB_URL=jdbc:postgresql://localhost:5432/bridge360
export DB_USER=bridge360
export DB_PASSWORD=<пароль>
export PGPASSWORD=<пароль>
psql -h localhost -U bridge360 -d bridge360 -v ON_ERROR_STOP=1 -1 -f backend/src/main/resources/db/schema.sql
psql -h localhost -U bridge360 -d bridge360 -v ON_ERROR_STOP=1 -f backend/src/main/resources/db/seed.sql
cd backend
mvn clean package
java -jar target/bridge360.jar
~~~

## Переменные окружения

| Переменная | По умолчанию |
|---|---|
| DB_URL | jdbc:postgresql://localhost:5432/bridge360 |
| DB_USER | bridge360 |
| DB_PASSWORD | обязательна |
| PORT | 8080 |

## Проверка

~~~bash
curl http://127.0.0.1:8080/health
curl -H "X-Role: RECRUITER" http://127.0.0.1:8080/api/v1/vacancies
curl -H "X-Role: COMPANY" -H "X-Company-Id: 1" http://127.0.0.1:8080/api/v1/vacancies
~~~

Полное описание API: [docs/api.md](docs/api.md).

## Тестовые данные

После выполнения `backend/src/main/resources/db/seed.sql` в чистой базе есть:

| Объект | ID | Данные |
|---|---|---|
| Компания C1 | 1 | Демо Java |
| Компания C2 | 2 | Демо QA |
| Вакансия V1 | 1 | Компания C1, Java-разработчик, specialization Java, minExperienceYears 3, salaryBudgetMax 200000, open |
| Вакансия V2 | 2 | Компания C2, Инженер по тестированию, specialization QA, minExperienceYears 2, salaryBudgetMax 150000, open |
| Кандидат K1 | 1 | Иван, Java, experienceYears 4, salaryExpectation 180000 |
| Кандидат K2 | 2 | Анна, Java, experienceYears 1, salaryExpectation 190000 |
| Кандидат K3 | 3 | Олег, QA, experienceYears 1, salaryExpectation 230000 |

Ожидаемые оценки подбора: для V1 - K1 = 3, K2 = 2, K3 = 0; для V2 - K1 = 1, K3 = 1, K2 = 0. Сценарий с запросами и ответами: [docs/api.md](docs/api.md).

## Тесты

~~~bash
cd backend
mvn test
~~~

Тесты используют H2 в режиме PostgreSQL, не требуют запущенного PostgreSQL и сервиса. Ожидаемо: 16 тестов, 0 ошибок.

## Документация

- [docs/architecture.md](docs/architecture.md) - архитектура;
- [docs/database.md](docs/database.md) - схема данных;
- [docs/api.md](docs/api.md) - API и примеры;
- [docs/test-scenarios.md](docs/test-scenarios.md) - проверочные сценарии;
- [docs/test-results.md](docs/test-results.md) - результаты тестирования;
- [docs/demo.md](docs/demo.md) - демонстрация.

## Ограничения

- Роли и принадлежность компании передаются заголовками X-Role и X-Company-Id, полноценной аутентификации нет.
- Данные синтетические, внешние интеграции не используются.