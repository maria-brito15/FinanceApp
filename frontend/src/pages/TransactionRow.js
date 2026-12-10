import Icon from '../components/Icon';
import { formatCurrency, formatDate } from '../utils/format';

/** Compact list item used by the dashboard's "recent transactions". */
export function TransactionRow({ tx }) {
  const income = tx.type === 'income';
  return (
    <li className="tx-item">
      <span className={`tx-item__icon tx-item__icon--${tx.type}`}>
        <Icon name={income ? 'arrowDown' : 'arrowUp'} />
      </span>
      <div className="tx-item__main">
        <div className="tx-item__title">{tx.title}</div>
        <div className="tx-item__meta">{tx.categoryName} · {formatDate(tx.dateTime)}</div>
      </div>
      <span className={`money ${income ? 'money--income' : 'money--expense'}`}>
        <span className="sr-only">{income ? 'Entrada de ' : 'Saída de '}</span>
        {income ? '+' : '−'} {formatCurrency(tx.amount)}
      </span>
    </li>
  );
}
