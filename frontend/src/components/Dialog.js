import { useEffect, useRef } from 'react';
import Icon from './Icon';

/**
 * Accessible modal built on the native <dialog> element: it traps focus, closes on Escape
 * and restores focus to the previously focused control. Content is mounted only while open.
 */
export default function Dialog({ open, title, onClose, children, footer }) {
  const ref = useRef(null);

  useEffect(() => {
    const dialog = ref.current;
    if (!dialog) return undefined;
    if (open && !dialog.open) dialog.showModal();
    if (!open && dialog.open) dialog.close();
    return undefined;
  }, [open]);

  return (
    <dialog
      ref={ref}
      className="dialog"
      aria-labelledby="dialog-title"
      onCancel={(e) => { e.preventDefault(); onClose(); }}
      onClick={(e) => { if (e.target === ref.current) onClose(); }}
    >
      {open && (
        <>
          <div className="dialog__header">
            <h2 id="dialog-title" className="dialog__title">{title}</h2>
            <button type="button" className="icon-btn" onClick={onClose} aria-label="Fechar">
              <Icon name="close" />
            </button>
          </div>
          {children}
          {footer}
        </>
      )}
    </dialog>
  );
}
