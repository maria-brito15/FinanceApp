import Icon from './Icon';

export default function Brand({ as: Tag = 'div', ...props }) {
  return (
    <Tag className="brand" {...props}>
      <span className="brand__mark"><Icon name="wallet" /></span>
      FinanceApp
    </Tag>
  );
}
