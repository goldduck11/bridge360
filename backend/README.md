# Bridge360 Backend

Нужны JDK 21, Maven и запущенный PostgreSQL. Команды ниже выполняются в PowerShell 7 из каталога `backend`.

## Подготовка PostgreSQL

Если утилиты PostgreSQL не добавлены в PATH, укажите путь к установленной версии.

```powershell
$env:PATH = "C:\Program Files\PostgreSQL\18\bin;$env:PATH"
```

Для новой локальной базы создайте роль и базу данных. Команда `createuser` запросит пароль новой роли. Если роль и база уже есть, пропустите этот шаг.

```powershell
createuser -h localhost -U postgres --pwprompt bridge360
createdb -h localhost -U postgres -O bridge360 -E UTF8 bridge360
```

Создайте таблицы от имени владельца базы.

```powershell
$env:PGCLIENTENCODING = "UTF8"
psql -h localhost -U bridge360 -d bridge360 -v ON_ERROR_STOP=1 -1 -f src/main/resources/db/schema.sql
```

При желании загрузите две синтетические вакансии. Скрипт пропустит загрузку, если в базе уже есть компании.

```powershell
psql -h localhost -U bridge360 -d bridge360 -v ON_ERROR_STOP=1 -f src/main/resources/db/seed.sql
```

## Настройки и запуск

| Переменная окружения | По умолчанию |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/bridge360` |
| `DB_USER` | `bridge360` |
| `DB_PASSWORD` | Обязательна, укажите пароль роли PostgreSQL |
| `PORT` | `8080` |

Пример запуска с локальными настройками по умолчанию

```powershell
$env:DB_PASSWORD = Read-Host "Пароль роли bridge360" -MaskInput
mvn clean package
java -jar target/bridge360.jar
```

HikariCP открывает пул до пяти соединений. Hibernate через Jakarta Persistence проверяет схему при запуске в режиме `validate`. Если БД недоступна или таблицы не соответствуют моделям, сервер не стартует. Приложение не изменяет структуру таблиц автоматически.

Встроенный Tomcat слушает `127.0.0.1:8080`. Порт можно изменить через переменную окружения `PORT`. Для остановки нажмите Ctrl+C.

## Проверка API

Во втором терминале PowerShell выполните

```powershell
curl.exe -H "X-Role: RECRUITER" http://127.0.0.1:8080/api/v1/vacancies
curl.exe -H "X-Role: COMPANY" -H "X-Company-Id: 2" http://127.0.0.1:8080/api/v1/vacancies
```

