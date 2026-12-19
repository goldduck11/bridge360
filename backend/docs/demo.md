# Демонстрация

Все команды выполняются из корня репозитория, если не указано иное. Для скрипта нужен `python3`.

1. Поднять PostgreSQL:

~~~bash
docker compose up -d db
# ждём, пока PostgreSQL в контейнере начнёт принимать подключения
until docker compose exec -T db pg_isready -U bridge360 -h 127.0.0.1 -d bridge360 >/dev/null 2>&1; do sleep 1; done
export DB_PASSWORD=bridge360
export PGPASSWORD=bridge360
psql -h localhost -U bridge360 -d bridge360 -v ON_ERROR_STOP=1 -1 -f backend/src/main/resources/db/schema.sql
psql -h localhost -U bridge360 -d bridge360 -v ON_ERROR_STOP=1 -f backend/src/main/resources/db/seed.sql
~~~

2. Запустить backend в терминале 1:

~~~bash
cd backend
mvn clean package
DB_PASSWORD=bridge360 java -jar target/bridge360.jar
~~~

3. Выполнить demo в терминале 2:

~~~bash
cd backend
./scripts/demo.sh
~~~

Скрипт создаёт собственные V1/V2/K1-K3. Если перед этим выполнен `seed.sql`, в выводе `matches` будут и seed-кандидаты, и созданные demo; это нормально.

4. Что показывает скрипт:

- `health` - сервис запущен, GET /health возвращает `{"status":"UP"}`.
- `matches V1` - подбор кандидатов на созданную вакансию V1: оценки 3, 2, 0 и пояснения по трём критериям.
- `propose K1` - рекрутер предлагает кандидата K1 на вакансию V1, создаётся кандидатура A1.
- `accept` - компания-владелец принимает предложение.
- `confirm offer` - компания подтверждает офер, после чего создаётся чек-лист релокации.
- `relocation` - чек-лист из 4 пунктов: разрешение на работу, виза, жильё, первичное обустройство.
- `start` - рекрутер фиксирует выход кандидата на работу.
- `close vacancy` - рекрутер закрывает вакансию.
- `history` - история переходов кандидатуры с ролями и временем.
- `analytics` - сводка по открытым и закрытым вакансиям и статусам кандидатур.