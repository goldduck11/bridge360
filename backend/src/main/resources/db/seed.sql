DO $$
DECLARE
    java_company BIGINT;
    qa_company BIGINT;
BEGIN
    IF EXISTS (SELECT 1 FROM companies) THEN
        RAISE NOTICE 'В базе уже есть компании. Демоданные пропущены.';
        RETURN;
    END IF;

    INSERT INTO companies (name) VALUES ('Демо Java') RETURNING id INTO java_company;
    INSERT INTO companies (name) VALUES ('Демо QA') RETURNING id INTO qa_company;

    INSERT INTO vacancies (company_id, title, specialization, required_experience, salary_min, salary_max)
    VALUES (java_company, 'Java-разработчик', 'Java', 3, 150000, 200000),
           (qa_company, 'Инженер по тестированию', 'QA', 2, 100000, 150000);

    INSERT INTO candidates (full_name, email, specialization, experience_years, expected_salary)
    VALUES ('Иван', NULL, 'Java', 4, 180000),
           ('Анна', NULL, 'Java', 1, 190000),
           ('Олег', NULL, 'QA', 1, 230000);
END $$;
