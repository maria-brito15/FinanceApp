import { formatCurrency, monthLabel } from '../utils/format';

/**
 * Grouped income/expense columns per month, drawn as SVG. A visually hidden table repeats the
 * values so the chart is available to assistive technology.
 */
export function MonthlyChart({ data }) {
  const width = 420;
  const height = 210;
  const pad = { top: 12, right: 8, bottom: 28, left: 8 };
  const innerW = width - pad.left - pad.right;
  const innerH = height - pad.top - pad.bottom;
  const max = Math.max(1, ...data.flatMap((d) => [Number(d.income), Number(d.expense)]));
  const slot = innerW / data.length;
  const barW = Math.min(20, slot / 3);
  const y = (v) => pad.top + innerH - (Number(v) / max) * innerH;

  return (
    <>
      <svg className="chart" viewBox={`0 0 ${width} ${height}`} role="img"
        aria-label="Entradas e saídas dos últimos meses">
        {[0, 0.5, 1].map((t) => (
          <line key={t} className="chart__grid" x1={pad.left} x2={width - pad.right}
            y1={pad.top + innerH * t} y2={pad.top + innerH * t} />
        ))}
        {data.map((d, i) => {
          const cx = pad.left + slot * i + slot / 2;
          return (
            <g key={d.month}>
              <rect className="chart__bar--income" x={cx - barW - 2} y={y(d.income)} width={barW}
                height={Math.max(0, pad.top + innerH - y(d.income))} rx="4">
                <title>{`${monthLabel(d.month)}: entradas ${formatCurrency(d.income)}`}</title>
              </rect>
              <rect className="chart__bar--expense" x={cx + 2} y={y(d.expense)} width={barW}
                height={Math.max(0, pad.top + innerH - y(d.expense))} rx="4">
                <title>{`${monthLabel(d.month)}: saídas ${formatCurrency(d.expense)}`}</title>
              </rect>
              <text x={cx} y={height - 8} textAnchor="middle">{monthLabel(d.month)}</text>
            </g>
          );
        })}
      </svg>
      <table className="sr-only">
        <caption>Entradas e saídas por mês</caption>
        <thead><tr><th>Mês</th><th>Entradas</th><th>Saídas</th></tr></thead>
        <tbody>
          {data.map((d) => (
            <tr key={d.month}><td>{d.month}</td><td>{formatCurrency(d.income)}</td><td>{formatCurrency(d.expense)}</td></tr>
          ))}
        </tbody>
      </table>
    </>
  );
}

/** Horizontal share-of-total bars for this month's expenses by category. */
export function CategoryBreakdown({ data }) {
  const total = data.reduce((sum, c) => sum + Number(c.total), 0);
  return (
    <ul className="breakdown">
      {data.map((c) => {
        const share = total > 0 ? (Number(c.total) / total) * 100 : 0;
        return (
          <li key={c.categoryId} className="breakdown__row">
            <div className="breakdown__head">
              <span className="breakdown__name">{c.categoryName}</span>
              <span className="money">{formatCurrency(c.total)} · {share > 0 && share < 1 ? '<1' : Math.round(share)}%</span>
            </div>
            <div className="breakdown__track" aria-hidden="true">
              <div className="breakdown__fill" style={{ width: `${share}%` }} />
            </div>
          </li>
        );
      })}
    </ul>
  );
}
