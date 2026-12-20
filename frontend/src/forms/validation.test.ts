// @vitest-environment jsdom
import { createElement } from 'react'
import { act, cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { CandidateForm, VacancyForm } from './CreateForms'
import { candidateSchema, vacancySchema } from './validation'

const candidate = {
  name: '  Анна Миронова ', specialization: ' Java ',
  experienceYears: '0', salaryExpectation: '180 000,50',
}
const vacancy = {
  title: '  Разработчик Java ', specialization: ' Java ',
  minExperienceYears: ' 3 ', salaryBudgetMax: '200000.25',
}

describe('Карточка кандидата', () => {
  it('очищает края строк, принимает нулевой стаж, преобразует локальную сумму и опускает пустую почту', () => {
    expect(candidateSchema.parse({ ...candidate, email: '  ' })).toStrictEqual({
      name: 'Анна Миронова', specialization: 'Java', experienceYears: 0, salaryExpectation: 180000.5,
    })
  })

  it('сохраняет непустую почту без пробелов по краям', () => {
    expect(candidateSchema.parse({ ...candidate, email: ' anna+qa@example.org ' }).email).toBe('anna+qa@example.org')
  })

  it.each(['anna', 'test @example.org', 'a'.repeat(250) + '@mail.ru'])('отклоняет некорректный адрес %s', email => {
    expect(candidateSchema.safeParse({ ...candidate, email }).success).toBe(false)
  })

  it.each(['', '   ', '-1', '1.5', '2,5', '1e3', '2147483648'])('не подменяет неверный стаж «%s» нулём', experienceYears => {
    expect(candidateSchema.safeParse({ ...candidate, experienceYears }).success).toBe(false)
  })

  it.each(['', '0', '0,00', '-1', '0.001', '1e5', '12 34', '10,000.50', '1000000000000'])('проверяет сумму «%s» до записи NUMERIC(14,2)', salaryExpectation => {
    expect(candidateSchema.safeParse({ ...candidate, salaryExpectation }).success).toBe(false)
  })

  it('принимает границы типов PostgreSQL и неразрывные пробелы', () => {
    const data = candidateSchema.parse({
      ...candidate, experienceYears: '2147483647', salaryExpectation: '999\u00a0999\u202f999 999,99',
    })
    expect(data.experienceYears).toBe(2147483647)
    expect(data.salaryExpectation).toBe(999999999999.99)
  })
})

describe('Вакансия', () => {
  it('передаёт числа и оставляет расчёт незаданного минимума серверу', () => {
    expect(vacancySchema.parse({ ...vacancy, salaryMin: '  ' })).toStrictEqual({
      title: 'Разработчик Java', specialization: 'Java', minExperienceYears: 3, salaryBudgetMax: 200000.25,
    })
  })

  it('принимает фиксированную зарплату и нулевой минимальный опыт', () => {
    expect(vacancySchema.parse({ ...vacancy, minExperienceYears: '0', salaryMin: '200 000,25' })).toMatchObject({
      minExperienceYears: 0, salaryMin: 200000.25,
    })
  })

  it('привязывает ошибку диапазона к нижней границе', () => {
    const result = vacancySchema.safeParse({ ...vacancy, salaryMin: '200 000,26' })
    expect(result.error?.issues[0]?.path).toEqual(['salaryMin'])
  })

  it.each([{ salaryMin: '0' }, { salaryBudgetMax: '' }, { minExperienceYears: '-1' }])('отклоняет %j', invalid => {
    expect(vacancySchema.safeParse({ ...vacancy, ...invalid }).success).toBe(false)
  })
})

it.each([' \t ', 'я'.repeat(256)])('проверяет обязательные названия обеих форм и лимит VARCHAR(255)', value => {
  expect(candidateSchema.safeParse({ ...candidate, name: value }).success).toBe(false)
  expect(candidateSchema.safeParse({ ...candidate, specialization: value }).success).toBe(false)
  expect(vacancySchema.safeParse({ ...vacancy, title: value }).success).toBe(false)
  expect(vacancySchema.safeParse({ ...vacancy, specialization: value }).success).toBe(false)
})

describe('Отправка формы', () => {
  afterEach(cleanup)
  const fill = (name: string, value: string) => fireEvent.change(screen.getByLabelText(name), { target: { value } })

  it('подставляет специализацию, не дублирует запрос и не теряет данные после ошибки сервера', async () => {
    let reject!: (error: Error) => void
    const pending = new Promise<void>((_, fail) => { reject = fail })
    const onSave = vi.fn().mockReturnValueOnce(pending).mockResolvedValue(undefined)
    const onCancel = vi.fn()
    render(createElement(CandidateForm, { specialization: 'Java', onSave, onCancel }))
    const form = screen.getByRole('form')
    fill('Имя и фамилия', ' Алексей ')
    fill('Опыт, лет', '2')
    fill('Ожидаемая зарплата', '170 000,50')
    fireEvent.submit(form)
    fireEvent.submit(form)
    await waitFor(() => expect(form.getAttribute('aria-busy')).toBe('true'))
    expect(onSave).toHaveBeenCalledTimes(1)
    expect(onSave).toHaveBeenCalledWith({ name: 'Алексей', specialization: 'Java', experienceYears: 2, salaryExpectation: 170000.5 })
    expect(screen.getByRole('button', { name: 'Отмена' }).matches(':disabled')).toBe(true)
    await act(async () => reject(new Error('Не удалось сохранить кандидата')))
    expect(screen.getByRole('alert').textContent).toBe('Не удалось сохранить кандидата')
    expect(screen.getByDisplayValue('170 000,50')).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: 'Добавить кандидата' }))
    await waitFor(() => expect(onSave).toHaveBeenCalledTimes(2))
    expect(screen.queryByRole('alert')).toBeNull()
    fireEvent.click(screen.getByRole('button', { name: 'Отмена' }))
    expect(onCancel).toHaveBeenCalledTimes(1)
  })

  it('связывает ошибку с полем минимума и снимает её при исправлении максимума', async () => {
    const onSave = vi.fn().mockResolvedValue(undefined)
    render(createElement(VacancyForm, { onSave, onCancel: vi.fn() }))
    fill('Название вакансии', 'Инженер')
    fill('Специализация', 'QA')
    fill('Минимальный опыт, лет', '1')
    fill('Зарплата от', '5000')
    fill('Зарплата до', '4999')
    const submit = screen.getByRole('button', { name: 'Создать вакансию' })
    fireEvent.click(submit)
    const message = await screen.findByRole('alert')
    const min = screen.getByLabelText('Зарплата от')
    expect(min.getAttribute('aria-describedby')).toContain(message.id)
    expect(min.getAttribute('aria-invalid')).toBe('true')
    expect(onSave).not.toHaveBeenCalled()
    fill('Зарплата до', '6000')
    await waitFor(() => expect(screen.queryByRole('alert')).toBeNull())
    fireEvent.click(submit)
    await waitFor(() => expect(onSave).toHaveBeenCalledWith({
      title: 'Инженер', specialization: 'QA', minExperienceYears: 1, salaryMin: 5000, salaryBudgetMax: 6000,
    }))
  })
})
