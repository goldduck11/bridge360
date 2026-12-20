import { z } from 'zod';
import type { NewCandidate, NewVacancy } from '../model';

const text = (required: string) => z.string().trim().min(1, required).max(255, 'Не более 255 символов');
const specialization = text('Укажите специализацию');
const experience = z.string().trim()
  .regex(/^\d+$/, 'Укажите целое число лет, для кандидата без опыта — 0')
  .transform(Number)
  .refine(n => n <= 2_147_483_647, 'Слишком большое число лет');

// В PostgreSQL суммы имеют тип NUMERIC(14, 2). Не округляем значение за пользователя.
const amount = z.string().trim()
  .regex(/^(?:\d+|\d{1,3}(?:[ \u00a0\u202f]\d{3})+)(?:[.,]\d{1,2})?$/,
    'Введите сумму, например 150 000 или 150 000,50')
  .transform(raw => Number(raw.replace(/[ \u00a0\u202f]/g, '').replace(',', '.')))
  .refine(n => n > 0, 'Сумма должна быть больше нуля')
  .refine(n => n < 1_000_000_000_000, 'Максимальная сумма — 999 999 999 999,99');

const optionalText = z.string().trim().optional().transform(value => value || undefined);
const email = z.email('Проверьте адрес электронной почты').max(255, 'Не более 255 символов');

export const candidateSchema = z.object({
  name: text('Укажите имя кандидата'),
  specialization,
  experienceYears: experience,
  salaryExpectation: amount,
  email: optionalText.pipe(email.optional()),
}).transform(({ email, ...data }): NewCandidate => email ? { ...data, email } : data);

export const vacancySchema = z.object({
  title: text('Укажите название вакансии'),
  specialization,
  minExperienceYears: experience,
  salaryMin: optionalText.pipe(amount.optional()),
  salaryBudgetMax: amount,
}).refine(data => data.salaryMin === undefined || data.salaryMin <= data.salaryBudgetMax, {
  path: ['salaryMin'], message: 'Минимальная зарплата не может превышать максимальную',
}).transform(({ salaryMin, ...data }): NewVacancy => salaryMin === undefined ? data : { ...data, salaryMin });
