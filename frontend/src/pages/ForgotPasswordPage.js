import { useState } from 'react';
import { Link } from 'react-router-dom';
import AuthLayout from './AuthLayout';
import Icon from '../components/Icon';
import Spinner from '../components/Spinner';
import { authApi } from '../services/finance';
import { parseError } from '../services/api';

export default function ForgotPasswordPage() {
  const [email, setEmail] = useState('');
  const [sent, setSent] = useState(false);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const submit = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError('');
    try {
      await authApi.forgotPassword(email.trim());
      setSent(true);
    } catch (err) {
      setError(parseError(err).message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <AuthLayout
      title="Recuperar senha"
      lead="Informe seu e-mail e enviaremos um link para criar uma nova senha."
      footer={<Link to="/login">Voltar para o login</Link>}
    >
      {sent ? (
        <div className="alert alert--info" role="status">
          <Icon name="alert" />
          Se o e-mail estiver cadastrado, você receberá o link em instantes. O link vale por 1 hora.
        </div>
      ) : (
        <form onSubmit={submit} className="form-grid">
          {error && <div className="alert alert--error" role="alert"><Icon name="alert" />{error}</div>}
          <div className="field">
            <label className="field__label" htmlFor="email">E-mail</label>
            <input id="email" className="input" type="email" autoComplete="email" required autoFocus
              value={email} onChange={(e) => setEmail(e.target.value)} />
          </div>
          <button type="submit" className="btn btn--primary btn--block" disabled={loading}>
            {loading && <Spinner label="Enviando…" />}Enviar link
          </button>
        </form>
      )}
    </AuthLayout>
  );
}
