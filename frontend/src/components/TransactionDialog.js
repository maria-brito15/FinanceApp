import { useEffect, useMemo, useState } from 'react';
import Dialog from './Dialog';
import Spinner from './Spinner';
import { transactionApi } from '../services/finance';
import { parseError } from '../services/api';
import {
  buildDateTime, parseAmount, toDateInputValue, todayInputValue,
} from '../utils/format';

const emptyForm = () => ({ type: 'expense', title: '', amount: '', categoryId: '', date: todayInputValue() });

/**
 * Create / edit form for a transaction.
 *
 * @param transaction existing transaction to edit, or null to create a new one
 * @param categories  every category from the API (each has id, name and type)
 * @param onSaved     called with the saved transaction after the API confirms it
 */
export default function TransactionDialog({ open, transaction, categories, onClose, onSaved }) {
  const [form, setForm] = useState(emptyForm);
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [saving, setSaving] = useState(false);
  const editing = Boolean(transaction);

  useEffect(() => {
    if (!open) return;
    setErrors({});
    setFormError('');
    setForm(
      transaction
        ? {
            type: transaction.type,
            title: transaction.title,
            amount: String(transaction.amount).replace('.', ','),
            categoryId: String(transaction.categoryId),
            date: toDateInputValue(transaction.dateTime),
          }
        : emptyForm()
    );
  }, [open, transaction]);

  const options = useMemo(() => categories.filter((c) => c.type === form.type), [categories, form.type]);

  const change = (name, value) => {
    setForm((f) => ({ ...f, [name]: value, ...(name === 'type' ? { categoryId: '' } : {}) }));
    setErrors((e) => ({ ...e, [name === 'type' ? 'categoryId' : name]: undefined }));
  };

  const validate = () => {
    const found = {};
    if (!form.title.trim()) found.title = 'Informe uma descrição.';
    if (parseAmount(form.amount) === null) found.amount = 'Informe um valor maior que zero (até 2 casas decimais).';
    if (!form.categoryId) found.categoryId = 'Selecione uma categoria.';
    if (!form.date) found.date = 'Informe a data.';
    return found;
  };

  const submit = async (e) => {
    e.preventDefault();
    const found = validate();
    setErrors(found);
    setFormError('');
    if (Object.keys(found).length > 0) return;

    const unchangedDate = editing && form.date === toDateInputValue(transaction.dateTime);
    const payload = {
      categoryId: Number(form.categoryId),
      title: form.title.trim(),
      amount: parseAmount(form.amount),
      dateTime: unchangedDate ? transaction.dateTime : buildDateTime(form.date),
    };

    setSaving(true);
    try {
      const saved = editing
        ? await transactionApi.update(transaction.id, payload)
        : await transactionApi.create(payload);
      onSaved(saved, editing);
    } catch (err) {
      const { message, fieldErrors } = parseError(err);
      setErrors(fieldErrors);
      setFormError(message);
    } finally {
      setSaving(false);
    }
  };

  const fieldProps = (name) => ({
    'aria-invalid': errors[name] ? 'true' : undefined,
    'aria-describedby': errors[name] ? `err-${name}` : undefined,
  });
  const FieldError = ({ name }) =>
    errors[name] ? <span id={`err-${name}`} className="field__error">{errors[name]}</span> : null;

  return (
    <Dialog open={open} title={editing ? 'Editar transação' : 'Nova transação'} onClose={onClose}>
      <form onSubmit={submit} noValidate>
        <div className="dialog__body">
          {formError && !Object.values(errors).some(Boolean) && (
            <div className="alert alert--error" role="alert">{formError}</div>
          )}

          <div role="radiogroup" aria-label="Tipo" className="segmented segmented--full">
            {[['expense', 'Saída'], ['income', 'Entrada']].map(([value, label]) => (
              <label key={value} className="segmented__option">
                <input type="radio" name="type" value={value} checked={form.type === value}
                  onChange={() => change('type', value)} />
                <span>{label}</span>
              </label>
            ))}
          </div>

          <div className="field">
            <label className="field__label" htmlFor="tx-title">Descrição</label>
            <input id="tx-title" className="input" value={form.title} maxLength={100} autoFocus
              placeholder="Ex.: Supermercado" onChange={(e) => change('title', e.target.value)} {...fieldProps('title')} />
            <FieldError name="title" />
          </div>

          <div className="form-grid form-grid--2">
            <div className="field">
              <label className="field__label" htmlFor="tx-amount">Valor</label>
              <div className="input-group">
                <span className="input-group__prefix" aria-hidden="true">R$</span>
                <input id="tx-amount" className="input input--prefixed" inputMode="decimal" placeholder="0,00"
                  value={form.amount} onChange={(e) => change('amount', e.target.value)} {...fieldProps('amount')} />
              </div>
              <FieldError name="amount" />
            </div>
            <div className="field">
              <label className="field__label" htmlFor="tx-date">Data</label>
              <input id="tx-date" type="date" className="input" value={form.date}
                onChange={(e) => change('date', e.target.value)} {...fieldProps('date')} />
              <FieldError name="date" />
            </div>
          </div>

          <div className="field">
            <label className="field__label" htmlFor="tx-category">Categoria</label>
            <select id="tx-category" className="select" value={form.categoryId}
              onChange={(e) => change('categoryId', e.target.value)} {...fieldProps('categoryId')}>
              <option value="">Selecione uma categoria</option>
              {options.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
            </select>
            <FieldError name="categoryId" />
          </div>
        </div>

        <div className="dialog__footer">
          <button type="button" className="btn btn--secondary" onClick={onClose} disabled={saving}>Cancelar</button>
          <button type="submit" className="btn btn--primary" disabled={saving}>
            {saving && <Spinner label="Salvando…" />}
            {editing ? 'Salvar alterações' : 'Adicionar'}
          </button>
        </div>
      </form>
    </Dialog>
  );
}
