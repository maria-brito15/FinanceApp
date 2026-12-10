import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import AuthLayout from './AuthLayout';
import Icon from '../components/Icon';
import PasswordInput from '../components/PasswordInput';
import Spinner from '../components/Spinner';
import { useAuth } from '../context/AuthContext';
import { parseError } from '../services/api';

export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const submit = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError('');
    try {
      await login(email, password);
      navigate('/dashboard', { replace: true });
    } catch (err) {
      setError(parseError(err).message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <AuthLayout
      title="Entrar"
      lead="Bem-vindo de volta! Acesse sua conta para continuar."
      footer={<>Ainda não tem conta? <Link to="/register">Cadastre-se</Link></>}
    >
      <form onSubmit={submit} className="form-grid">
        {error && (
          <div className="alert alert--error" role="alert"><Icon name="alert" />{error}</div>
        )}
        <div className="field">
          <label className="field__label" htmlFor="email">E-mail</label>
          <input id="email" className="input" type="email" autoComplete="email" required autoFocus
            placeholder="voce@exemplo.com" value={email} onChange={(e) => setEmail(e.target.value)} />
        </div>
        <div className="field">
          <label className="field__label" htmlFor="password">Senha</label>
          <PasswordInput id="password" autoComplete="current-password" required
            value={password} onChange={(e) => setPassword(e.target.value)} />
          <Link to="/forgot-password" className="field__hint">Esqueci minha senha</Link>
        </div>
        <button type="submit" className="btn btn--primary btn--block" disabled={loading}>
          {loading && <Spinner label="Entrando…" />}Entrar
        </button>
      </form>
    </AuthLayout>
  );
}
