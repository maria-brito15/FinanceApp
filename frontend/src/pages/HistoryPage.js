import { useCallback, useEffect, useMemo, useState } from 'react';
import PageHeader from '../components/PageHeader';
import Icon from '../components/Icon';
import EmptyState from '../components/EmptyState';
import ConfirmDialog from '../components/ConfirmDialog';
import TransactionDialog from '../components/TransactionDialog';
import { PageLoading } from '../components/Spinner';
import { useToast } from '../context/ToastContext';
import { categoryApi, transactionApi } from '../services/finance';
import { parseError } from '../services/api';
import { formatCurrency, formatDate, toCents, toDateInputValue } from '../utils/format';

const PAGE_SIZE = 50;
const TYPE_FILTERS = [['all', 'Todas'], ['income', 'Entradas'], ['expense', 'Saídas']];

export default function HistoryPage() {
  const toast = useToast();
  const [transactions, setTransactions] = useState(null);
  const [categories, setCategories] = useState([]);
  const [error, setError] = useState('');
  const [filters, setFilters] = useState({ search: '', type: 'all', categoryId: '', from: '', to: '' });
  const [visible, setVisible] = useState(PAGE_SIZE);
  const [editing, setEditing] = useState(null);
  const [dialogOpen, setDialogOpen] = useState(false);
  const [pendingDelete, setPendingDelete] = useState(null);
  const [deleting, setDeleting] = useState(false);

  const load = useCallback(async () => {
    try {
      const [txs, cats] = await Promise.all([transactionApi.list(), categoryApi.list()]);
      setTransactions(txs);
      setCategories(cats);
      setError('');
    } catch (err) {
      setError(parseError(err, 'Falha ao carregar as transações.').message);
    }
  }, []);

  useEffect(() => { load(); }, [load]);
  useEffect(() => { setVisible(PAGE_SIZE); }, [filters]);

  const filtered = useMemo(() => {
    if (!transactions) return [];
    const term = filters.search.trim().toLowerCase();
    return transactions.filter((tx) => {
      const day = toDateInputValue(tx.dateTime);
      return (!term || tx.title.toLowerCase().includes(term))
        && (filters.type === 'all' || tx.type === filters.type)
        && (!filters.categoryId || String(tx.categoryId) === filters.categoryId)
        && (!filters.from || day >= filters.from)
        && (!filters.to || day <= filters.to);
    });
  }, [transactions, filters]);

  const totals = useMemo(() => {
    let income = 0;
    let expense = 0;
    filtered.forEach((tx) => {
      if (tx.type === 'income') income += toCents(tx.amount); else expense += toCents(tx.amount);
    });
    return { income: income / 100, expense: expense / 100, net: (income - expense) / 100 };
  }, [filtered]);

  const setFilter = (name) => (e) => setFilters((f) => ({ ...f, [name]: e.target.value }));
  const hasFilters = filters.search || filters.type !== 'all' || filters.categoryId || filters.from || filters.to;
  const categoryOptions = categories.filter((c) => filters.type === 'all' || c.type === filters.type);

  const openCreate = () => { setEditing(null); setDialogOpen(true); };
  const openEdit = (tx) => { setEditing(tx); setDialogOpen(true); };

  const handleSaved = (_saved, wasEdit) => {
    setDialogOpen(false);
    toast.success(wasEdit ? 'Transação atualizada.' : 'Transação adicionada.');
    load();
  };

  const confirmDelete = async () => {
    setDeleting(true);
    try {
      await transactionApi.remove(pendingDelete.id);
      toast.success('Transação excluída.');
      setPendingDelete(null);
      load();
    } catch (err) {
      toast.error(parseError(err).message);
    } finally {
      setDeleting(false);
    }
  };

  const newButton = (
    <button type="button" className="btn btn--primary" onClick={openCreate} disabled={!categories.length}>
      <Icon name="plus" />Nova transação
    </button>
  );

  if (error && !transactions) {
    return (
      <>
        <PageHeader title="Transações" />
        <div className="alert alert--error" role="alert"><Icon name="alert" />{error}</div>
        <div><button type="button" className="btn btn--secondary" onClick={load}>Tentar novamente</button></div>
      </>
    );
  }
  if (!transactions) return <PageLoading />;

  const shown = filtered.slice(0, visible);

  return (
    <>
      <PageHeader title="Transações" subtitle="Todas as suas entradas e saídas.">{newButton}</PageHeader>

      <div className="card">
        <form className="toolbar" role="search" onSubmit={(e) => e.preventDefault()}>
          <div className="field toolbar__search">
            <label className="field__label" htmlFor="f-search">Buscar</label>
            <input id="f-search" className="input" type="search" placeholder="Descrição da transação"
              value={filters.search} onChange={setFilter('search')} />
          </div>
          <div className="field toolbar__type">
            <span className="field__label" id="f-type-label">Tipo</span>
            <div className="segmented" role="radiogroup" aria-labelledby="f-type-label">
              {TYPE_FILTERS.map(([value, label]) => (
                <label key={value} className="segmented__option">
                  <input type="radio" name="f-type" value={value} checked={filters.type === value}
                    onChange={() => setFilters((f) => ({ ...f, type: value, categoryId: '' }))} />
                  <span>{label}</span>
                </label>
              ))}
            </div>
          </div>
          <div className="field">
            <label className="field__label" htmlFor="f-category">Categoria</label>
            <select id="f-category" className="select" value={filters.categoryId} onChange={setFilter('categoryId')}>
              <option value="">Todas</option>
              {categoryOptions.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
            </select>
          </div>
          <div className="field">
            <label className="field__label" htmlFor="f-from">De</label>
            <input id="f-from" className="input" type="date" value={filters.from} max={filters.to || undefined} onChange={setFilter('from')} />
          </div>
          <div className="field">
            <label className="field__label" htmlFor="f-to">Até</label>
            <input id="f-to" className="input" type="date" value={filters.to} min={filters.from || undefined} onChange={setFilter('to')} />
          </div>
          {hasFilters && (
            <button type="button" className="btn btn--ghost btn--sm"
              onClick={() => setFilters({ search: '', type: 'all', categoryId: '', from: '', to: '' })}>
              Limpar filtros
            </button>
          )}
        </form>

        {transactions.length === 0 ? (
          <EmptyState icon="list" title="Nenhuma transação registrada" action={newButton}>
            Adicione sua primeira entrada ou saída para começar.
          </EmptyState>
        ) : filtered.length === 0 ? (
          <EmptyState icon="search" title="Nada encontrado">
            Nenhuma transação corresponde aos filtros selecionados.
          </EmptyState>
        ) : (
          <>
            <table className="tx-table">
              <caption className="sr-only">Lista de transações</caption>
              <thead>
                <tr>
                  <th scope="col">Descrição</th>
                  <th scope="col">Categoria</th>
                  <th scope="col">Data</th>
                  <th scope="col" className="num">Valor</th>
                  <th scope="col"><span className="sr-only">Ações</span></th>
                </tr>
              </thead>
              <tbody>
                {shown.map((tx) => {
                  const income = tx.type === 'income';
                  return (
                    <tr key={tx.id}>
                      <td data-col="title" className="tx-title">{tx.title}</td>
                      <td data-col="category"><span className={`badge badge--${tx.type}`}>{tx.categoryName}</span></td>
                      <td data-col="date" className="tx-date">{formatDate(tx.dateTime)}</td>
                      <td data-col="amount" className={`num money ${income ? 'money--income' : 'money--expense'}`}>
                        <span className="sr-only">{income ? 'Entrada de ' : 'Saída de '}</span>
                        {income ? '+' : '−'} {formatCurrency(tx.amount)}
                      </td>
                      <td data-col="actions">
                        <div className="tx-actions">
                          <button type="button" className="icon-btn" onClick={() => openEdit(tx)}
                            aria-label={`Editar ${tx.title}`} title="Editar"><Icon name="edit" /></button>
                          <button type="button" className="icon-btn icon-btn--danger" onClick={() => setPendingDelete(tx)}
                            aria-label={`Excluir ${tx.title}`} title="Excluir"><Icon name="trash" /></button>
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
            {filtered.length > visible && (
              <div style={{ padding: 'var(--space-4)', textAlign: 'center' }}>
                <button type="button" className="btn btn--secondary" onClick={() => setVisible((v) => v + PAGE_SIZE)}>
                  Mostrar mais ({filtered.length - visible} restantes)
                </button>
              </div>
            )}
            <div className="totals-bar" aria-live="polite">
              <div><span>{filtered.length} transações · Entradas </span><strong className="money money--income">{formatCurrency(totals.income)}</strong></div>
              <div><span>Saídas </span><strong className="money money--expense">{formatCurrency(totals.expense)}</strong></div>
              <div><span>Resultado </span><strong className="money">{formatCurrency(totals.net)}</strong></div>
            </div>
          </>
        )}
      </div>

      <TransactionDialog open={dialogOpen} transaction={editing} categories={categories}
        onClose={() => setDialogOpen(false)} onSaved={handleSaved} />
      <ConfirmDialog open={Boolean(pendingDelete)} title="Excluir transação?"
        message={pendingDelete ? `“${pendingDelete.title}” (${formatCurrency(pendingDelete.amount)}) será removida permanentemente.` : ''}
        confirmLabel="Excluir" busy={deleting} onConfirm={confirmDelete} onCancel={() => setPendingDelete(null)} />
    </>
  );
}
