import { useEffect, useId, useState, type KeyboardEvent, type Ref } from 'react';
import { Check, ChevronDown } from 'lucide-react';

interface Props {
  ref: Ref<HTMLInputElement>;
  name: string;
  value: string;
  onChange: (value: string) => void;
  onBlur: () => void;
  options?: string[];
  unavailable?: boolean;
  error?: string;
}

export function SpecializationField({ ref, name, value, onChange, onBlur, options, unavailable, error }: Props) {
  const id = useId();
  // При открытии показываем весь список, даже если вакансия уже подставила значение.
  const [filter, setFilter] = useState<string | null>(null);
  const [active, setActive] = useState(-1);
  const visible = filter === null ? [] : options?.filter(s => s.toLowerCase().includes(filter)) ?? [];
  const expanded = visible.length > 0;
  const activeId = visible[active] ? `${id}-${active}` : undefined;
  useEffect(() => {
    if (activeId) document.getElementById(activeId)?.scrollIntoView?.({block:'nearest'});
  }, [activeId]);
  const hint = unavailable ? 'Подсказки недоступны. Введите специализацию вручную.'
    : !options ? 'Загружаем специализации…'
    : !options.length ? 'Нет открытых вакансий. Введите специализацию вручную.'
    : 'Выберите из открытых вакансий или введите свою специализацию.';

  function show(query: string | null) {
    setFilter(query);
    setActive(-1);
  }
  function choose(option: string) {
    onChange(option);
    show(null);
  }
  function keyDown(event: KeyboardEvent<HTMLInputElement>) {
    if (event.nativeEvent.isComposing) return;
    if (event.key === 'Escape' && expanded) {
      event.preventDefault();
      show(null);
    } else if (event.key === 'Enter' && visible[active]) {
      event.preventDefault();
      choose(visible[active]);
    } else if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
      if (!options?.length) return;
      event.preventDefault();
      if (!expanded) show('');
      const count = expanded ? visible.length : options.length;
      const next = event.key === 'ArrowDown' ? (active + 1) % count : active <= 0 ? count - 1 : active - 1;
      setActive(next);
    }
  }

  return <div className="b360-field">
    <label className="b360-field__label" htmlFor={id}>Специализация</label>
    <div className="specialization">
      <input id={id} ref={ref} name={name} value={value} required autoComplete="off" placeholder="Например, Java"
        role="combobox" aria-autocomplete="list" aria-expanded={expanded} aria-controls={expanded ? `${id}-list` : undefined}
        aria-activedescendant={activeId}
        aria-invalid={Boolean(error)} aria-describedby={`${id}-hint`}
        onFocus={() => show('')} onClick={() => { if (!expanded) show(''); }}
        onChange={event => { onChange(event.target.value); show(event.target.value.trim().toLowerCase()); }}
        onBlur={() => { show(null); onBlur(); }} onKeyDown={keyDown} />
      {!!options?.length && <button type="button" className="icon-btn" tabIndex={-1}
        aria-label={expanded ? 'Скрыть специализации' : 'Показать специализации'} aria-expanded={expanded}
        onMouseDown={event => event.preventDefault()} onClick={() => {
          document.getElementById(id)?.focus();
          show(expanded ? null : '');
        }}>
        <ChevronDown size={18} aria-hidden="true" />
      </button>}
      {expanded && <div className="choices" id={`${id}-list`} role="listbox" aria-label="Специализации открытых вакансий">
        {visible.map((option, index) => <div key={option} id={`${id}-${index}`} role="option"
          aria-selected={value === option} className={index === active ? 'active' : undefined}
          onMouseDown={event => event.preventDefault()} onClick={() => choose(option)}>
          {option}{value === option && <Check size={16} aria-hidden="true" />}
        </div>)}
      </div>}
    </div>
    <span id={`${id}-hint`} role={error ? 'alert' : 'status'} className={error ? 'b360-field__error' : 'b360-field__hint'}>
      {error || hint}
    </span>
  </div>;
}
