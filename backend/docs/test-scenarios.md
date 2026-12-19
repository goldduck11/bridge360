# Проверочные сценарии

| № | Сценарий | Где проверяется |
|---|---|---|
| 1 | Создание вакансии и кандидата | ApplicationFlowApiTest, MatchingApiTest |
| 2 | Подбор по V1 и V2 | MatchingApiTest, MatchingServiceTest |
| 3 | Предложение кандидатуры | ApplicationFlowApiTest |
| 4 | Отклонение с причиной | ApplicationFlowApiTest |
| 5 | Недопустимый переход | ApplicationFlowApiTest, ApplicationStatusTest |
| 6 | Принятие и подтверждение офера, чек-лист | ApplicationFlowApiTest |
| 7 | Повторная отметка чек-листа | ApplicationFlowApiTest |
| 8 | Выход на работу и закрытие вакансии | ApplicationFlowApiTest, ValidationApiTest |
| 9 | Раннее закрытие вакансии | ApplicationFlowApiTest |
| 10 | Доступ другой компании | AccessControlApiTest |
| 11 | Ошибочные и повторные запросы | ApplicationFlowApiTest, AccessControlApiTest, ValidationApiTest |
| 12 | Аналитика и сохранность после перезапуска | AnalyticsApiTest, PersistenceRestartTest |

Дополнительно: CsvExportApiTest, PerVacancyAnalyticsApiTest.