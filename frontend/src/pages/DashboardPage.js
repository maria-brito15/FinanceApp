import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import PageHeader from '../components/PageHeader';
import Icon from '../components/Icon';
import EmptyState from '../components/EmptyState';
import { PageLoading } from '../components/Spinner';
import TransactionDialog from '../components/TransactionDialog';
import { CategoryBreakdown, MonthlyChart } from '../components/charts';
import { TransactionRow } from './TransactionRow';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { categoryApi, transactionApi } from '../services/finance';
import { parseError } from '../services/api';
import { formatCurrency, monthLabel } from '../utils/format';

const RECENT_COUNT = 5;

export default function DashboardPage() {
  const { user } = useAuth();
  const toast = useToast();
  const [summary, setSummary] = useState(null);
  const [recent, setRecent] = useState([]);
  const [categories, setCategories] = useState([]);
  const [error, setError] = useState('');
  const [dialogOpen, setDialogOpen] = useState(false);

  const load = useCallback(async () => {
    try {
      const [s, txs, cats] = await Promise.all([
        transactionApi.summary(), transactionApi.list(), categoryApi.list(),
      ]);
      setSummary(s);
      setRecent(txs.slice(0, RECENT_COUNT));
      setCategories(cats);
      setError('');
    } catch (err) {
      setError(parseError(err, 'Falha ao carregar os dados financeiros.').message);
    }
  }, []);

  useEffect(() => { load(); }, [load]);

  const handleSaved = () => {
    setDialogOpen(false);
    toast.success('Transação adicionada.');
    load();
  };

  const addButton = (
    <button type="button" className="btn btn--primary" onClick={() => setDialogOpen(true)} disabled={!categories.length}>
      <Icon name="plus" />Nova transação
    </button>
  );

  if (error && !summary) {
    return (
      <>
        <PageHeader title="Painel" />
        <div className="alert alert--error" role="alert"><Icon name="alert" />{error}</div>
        <div><button type="button" className="btn btn--secondary" onClick={load}>Tentar novamente</button></div>
      </>
    );
  }
  if (!summary) return <PageLoading />;

  const currentMonth = summary.monthly[summary.monthly.length - 1];
  const monthResult = Number(currentMonth.income) - Number(currentMonth.expense);
  const hasActivity = Number(summary.totalIncome) > 0 || Number(summary.totalExpense) > 0;
  const balanceNegative = Number(summary.balance) < 0;

  return (
    <>
      <PageHeader title={`Olá, ${user.username}`} subtitle="Veja como estão suas finanças.">
        {addButton}
      </PageHeader>

      <section className="grid grid--stats" aria-label="Resumo financeiro">
        <div className="card stat stat--hero">
          <span className="stat__label"><span className="stat__badge stat__badge--neutral"><Icon name="wallet" className="icon" /></span>Saldo atual</span>
          <span className={`stat__value money ${balanceNegative ? 'money--expense' : ''}`}>{formatCurrency(summary.balance)}</span>
          <span className="stat__hint">Todas as entradas menos todas as saídas</span>
        </div>
        <div className="card stat">
          <span className="stat__label"><span className="stat__badge stat__badge--income"><Icon name="arrowDown" /></span>Entradas · 7 dias</span>
          <span className="stat__value money money--income">{formatCurrency(summary.weekIncome)}</span>
        </div>
        <div className="card stat">
          <span className="stat__label"><span className="stat__badge stat__badge--expense"><Icon name="arrowUp" /></span>Saídas · 7 dias</span>
          <span className="stat__value money money--expense">{formatCurrency(summary.weekExpense)}</span>
        </div>
      </section>

      {!hasActivity ? (
        <div className="card">
          <EmptyState icon="wallet" title="Nenhuma transação ainda" action={addButton}>
            Registre sua primeira entrada ou saída para ver gráficos e resumos aqui.
          </EmptyState>
        </div>
      ) : (
        <>
          <section className="grid grid--split">
            <div className="card">
              <div className="card__header">
                <div>
                  <h2 className="card__title">Entradas e saídas por mês</h2>
                  <p className="card__subtitle">
                    {monthLabel(currentMonth.month)}: resultado {formatCurrency(monthResult)}
                  </p>
                </div>
                <div className="legend" aria-hidden="true">
                  <span className="legend__item"><span className="legend__swatch" style={{ background: 'var(--color-income)' }} />Entradas</span>
                  <span className="legend__item"><span className="legend__swatch" style={{ background: 'var(--color-expense)' }} />Saídas</span>
                </div>
              </div>
              <div className="card__body"><MonthlyChart data={summary.monthly} /></div>
            </div>

            <div className="card">
              <div className="card__header">
                <div>
                  <h2 className="card__title">Saídas do mês por categoria</h2>
                  <p className="card__subtitle">Mês atual</p>
                </div>
              </div>
              <div className="card__body">
                {summary.expensesThisMonth.length === 0
                  ? <p className="card__subtitle">Nenhuma saída registrada neste mês.</p>
                  : <CategoryBreakdown data={summary.expensesThisMonth} />}
              </div>
            </div>
          </section>

          <section className="card">
            <div className="card__header">
              <h2 className="card__title">Transações recentes</h2>
              <Link to="/history" className="btn btn--ghost btn--sm">Ver todas</Link>
            </div>
            <ul className="tx-list" style={{ marginTop: 'var(--space-3)' }}>
              {recent.map((tx) => <TransactionRow key={tx.id} tx={tx} />)}
            </ul>
          </section>
        </>
      )}

      <TransactionDialog open={dialogOpen} transaction={null} categories={categories}
        onClose={() => setDialogOpen(false)} onSaved={handleSaved} />
    </>
  );
}
