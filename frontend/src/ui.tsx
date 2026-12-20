import { useEffect, useRef, useState, type ReactNode } from 'react';
import { AlertCircle, ChevronDown, Search, X } from 'lucide-react';

export function Loading() {
  return <div className="surface feedback" role="status">Загружаем данные…</div>;
}

export function Failure({ error, retry }: { error: Error; retry: () => void }) {
  return <div className="surface feedback" role="alert">
    <AlertCircle /><p>{error.message}</p><button className="btn btn-secondary" onClick={retry}>Повторить</button>
  </div>;
}

export function SearchBox({ value, change, label }: { value:string; change:(text:string)=>void; label:string }) {
  return <label className="search"><Search size={17} />
    <input type="search" value={value} onChange={e => change(e.target.value)} aria-label={label} placeholder={label} />
  </label>;
}

export function Dropdown({label, children, title}: { label:ReactNode; children:ReactNode; title:string }) {
  const [open,setOpen] = useState(false);
  const root = useRef<HTMLDivElement>(null);
  const trigger = useRef<HTMLButtonElement>(null);
  useEffect(() => {
    if (!open) return;
    function dismiss(e: Event) {
      if (!root.current?.contains(e.target as Node)) setOpen(false);
    }
    document.addEventListener('pointerdown', dismiss);
    document.addEventListener('focusin', dismiss);
    return () => {
      document.removeEventListener('pointerdown', dismiss);
      document.removeEventListener('focusin', dismiss);
    };
  }, [open]);
  return <div className="dropdown" ref={root} onKeyDown={e => {
    if (e.key === 'Escape') { setOpen(false); trigger.current?.focus(); }
  }}>
    <button className="trigger" ref={trigger} title={title} aria-expanded={open} onClick={() => setOpen(!open)}>
      {label}<ChevronDown size={18}/>
    </button>
    {open && <div className="choices" onClick={() => setOpen(false)}>{children}</div>}
  </div>;
}

interface ModalProps { title:string; children:ReactNode; onClose:()=>void; busy:boolean }
export function Modal({ title, children, onClose, busy }: ModalProps) {
  const ref = useRef<HTMLDialogElement>(null);
  useEffect(() => {
    const dialog = ref.current!;
    dialog.showModal();
    return () => dialog.close();
  }, []);
  return <dialog ref={ref} aria-labelledby="dialog-title" onCancel={e => {
    e.preventDefault();
    if (!busy) onClose();
  }}>
    <div className="dialog-head"><h2 id="dialog-title">{title}</h2>
      <button className="icon-btn" type="button" aria-label="Закрыть окно" disabled={busy} onClick={onClose}><X size={20}/></button>
    </div>
    {children}
  </dialog>;
}
