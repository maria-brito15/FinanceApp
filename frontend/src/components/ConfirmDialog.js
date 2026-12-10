import Dialog from './Dialog';

export default function ConfirmDialog({ open, title, message, confirmLabel, busy, onConfirm, onCancel }) {
  return (
    <Dialog
      open={open}
      title={title}
      onClose={onCancel}
      footer={
        <div className="dialog__footer">
          <button type="button" className="btn btn--secondary" onClick={onCancel} disabled={busy}>Cancelar</button>
          <button type="button" className="btn btn--danger" onClick={onConfirm} disabled={busy}>{confirmLabel}</button>
        </div>
      }
    >
      <div className="dialog__body"><p>{message}</p></div>
    </Dialog>
  );
}
