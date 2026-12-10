export default function Spinner({ large = false, label = 'Carregando…' }) {
  return <span className={`spinner${large ? ' spinner--lg' : ''}`} role="status" aria-label={label} />;
}

export function PageLoading() {
  return <div className="page-loading"><Spinner large /></div>;
}
