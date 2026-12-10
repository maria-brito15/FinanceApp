import Icon from './Icon';

export default function EmptyState({ icon = 'list', title, children, action }) {
  return (
    <div className="empty">
      <span className="empty__icon"><Icon name={icon} /></span>
      <p className="empty__title">{title}</p>
      {children && <p>{children}</p>}
      {action}
    </div>
  );
}
