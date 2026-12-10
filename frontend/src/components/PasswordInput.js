import { useState } from 'react';
import Icon from './Icon';

/** Password field with a show/hide toggle. Extra props are forwarded to the <input>. */
export default function PasswordInput(props) {
  const [visible, setVisible] = useState(false);
  return (
    <div className="input-group">
      <input {...props} className="input input--suffixed" type={visible ? 'text' : 'password'} />
      <button type="button" className="icon-btn input-group__action" onClick={() => setVisible((v) => !v)}
        aria-label={visible ? 'Ocultar senha' : 'Mostrar senha'} aria-pressed={visible}>
        <Icon name={visible ? 'eyeOff' : 'eye'} />
      </button>
    </div>
  );
}
