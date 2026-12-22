import { useId, useRef, useState, type ComponentPropsWithRef, type ReactNode } from 'react';
import { Controller, useForm, type FieldValues, type UseFormHandleSubmit } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import type { NewCandidate, NewVacancy } from '../model';
import { candidateSchema, vacancySchema } from './validation';
import { SpecializationField } from './SpecializationField';
import './forms.css';

type FormProps<T> = {
  onSave: (values: T) => Promise<void>;
  onCancel: () => void;
};

type FieldProps = ComponentPropsWithRef<'input'> & {
  label: string;
  error?: string;
  hint?: string;
};

function Field({ label, hint, error, required = true, ...input }: FieldProps) {
  const id = useId();
  const descriptions = [!required && `${id}-optional`, hint && `${id}-hint`, error && `${id}-error`];
  return (
    <div className="b360-field">
      <div className="b360-field__label">
        <label htmlFor={id}>{label}</label>
        {!required && <span id={`${id}-optional`}>Необязательно</span>}
      </div>
      <input {...input} id={id} required={required} aria-invalid={Boolean(error)}
        aria-describedby={descriptions.filter(Boolean).join(' ') || undefined} />
      {hint && <span id={`${id}-hint`} className="b360-field__hint">{hint}</span>}
      {error && <span id={`${id}-error`} className="b360-field__error" role="alert">{error}</span>}
    </div>
  );
}

type FrameProps<Fields extends FieldValues, Values> = FormProps<Values> & {
  label: string;
  submitLabel: string;
  handleSubmit: UseFormHandleSubmit<Fields, Values>;
  children: ReactNode;
};

function FormFrame<Fields extends FieldValues, Values>({
  label, submitLabel, handleSubmit, onSave, onCancel, children,
}: FrameProps<Fields, Values>) {
  const inFlight = useRef(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  async function submit(values: Values) {
    // Два события submit могут прийти до того, как React отключит кнопки.
    if (inFlight.current) return;
    inFlight.current = true;
    setSaving(true);
    setError('');
    try {
      await onSave(values);
    } catch (reason) {
      setError(reason instanceof Error && reason.message.trim()
        ? reason.message : 'Не удалось сохранить данные. Попробуйте ещё раз.');
    } finally {
      inFlight.current = false;
      setSaving(false);
    }
  }

  return (
    <form className="b360-form" aria-label={label} aria-busy={saving} noValidate
      onSubmit={handleSubmit(submit)} onChange={() => setError('')}>
      <fieldset className="b360-form__fields" disabled={saving}>{children}</fieldset>
      {error && <p className="b360-form__error" role="alert">{error}</p>}
      <div className="b360-form__actions">
        <button type="button" className="btn btn-secondary" disabled={saving} onClick={onCancel}>Отмена</button>
        <button type="submit" className="btn btn-primary" disabled={saving}>
          {saving ? 'Сохраняем…' : submitLabel}
        </button>
      </div>
    </form>
  );
}

type CandidateFormProps = FormProps<NewCandidate> & {
  specialization?: string;
  options?: string[];
  unavailable?: boolean;
};

export function CandidateForm({ specialization = '', options, unavailable, onSave, onCancel }: CandidateFormProps) {
  const { register, control, handleSubmit, formState: { errors } } = useForm({
    resolver: zodResolver(candidateSchema),
    defaultValues: { specialization },
  });
  return (
    <FormFrame label="Новый кандидат" submitLabel="Добавить кандидата"
      handleSubmit={handleSubmit} onSave={onSave} onCancel={onCancel}>
      <Field label="Имя и фамилия" {...register('name')} error={errors.name?.message}
        autoComplete="off" placeholder="Анна Миронова" />
      <Field label="Электронная почта" {...register('email')} error={errors.email?.message}
        type="email" autoComplete="off" placeholder="anna@example.org" required={false} />
      <Controller name="specialization" control={control} render={({ field, fieldState }) => (
        <SpecializationField {...field} options={options} unavailable={unavailable} error={fieldState.error?.message} />
      )} />
      <div className="b360-form__pair">
        <Field label="Опыт, лет" {...register('experienceYears')} error={errors.experienceYears?.message}
          inputMode="numeric" placeholder="0" />
        <Field label="Ожидаемая зарплата" {...register('salaryExpectation')} error={errors.salaryExpectation?.message}
          inputMode="decimal" placeholder="180 000" />
      </div>
    </FormFrame>
  );
}

export function VacancyForm({ onSave, onCancel }: FormProps<NewVacancy>) {
  const { register, handleSubmit, formState: { errors } } = useForm({ resolver: zodResolver(vacancySchema) });
  return (
    <FormFrame label="Новая вакансия" submitLabel="Создать вакансию"
      handleSubmit={handleSubmit} onSave={onSave} onCancel={onCancel}>
      <Field label="Название вакансии" {...register('title')} error={errors.title?.message}
        placeholder="Инженер по тестированию" />
      <div className="b360-form__pair">
        <Field label="Специализация" {...register('specialization')} error={errors.specialization?.message}
          placeholder="Например, QA" />
        <Field label="Минимальный опыт, лет" {...register('minExperienceYears')}
          error={errors.minExperienceYears?.message} inputMode="numeric" placeholder="0" />
      </div>
      <div className="b360-form__pair">
        <Field label="Зарплата от" {...register('salaryMin')} error={errors.salaryMin?.message}
          inputMode="decimal" placeholder="100 000" required={false}
          hint="Для фиксированной зарплаты заполните только поле «Зарплата до»." />
        <Field label="Зарплата до" {...register('salaryBudgetMax', { deps: 'salaryMin' })}
          error={errors.salaryBudgetMax?.message} inputMode="decimal" placeholder="150 000" />
      </div>
    </FormFrame>
  );
}
