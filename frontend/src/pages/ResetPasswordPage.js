import { useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import AuthLayout from './AuthLayout';
import Icon from '../components/Icon';
import PasswordInput from '../components/PasswordInput';
import Spinner from '../components/Spinner';
import { useToast } from '../context/ToastContext';
import { authApi } from '../services/finance';
import { parseError } from '../services/api';

export default function ResetPasswordPage() {
  const [params] = useSearchParams();
  const token = params.get('token') || '';
  const navigate = useNavigate();
  const toast = useToast();
  const [password, setPassword] = useState('');
  const [confirm, setConfirm] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    if (password.length < 8) return setError('A senha deve ter pelo menos 8 caracteres.');
    if (password !== confirm) return setError('As senhas não coincidem.');
    setLoading(true);
    try {
      await authApi.resetPassword(token, password);
      toast.success('Senha redefinida. Entre com a nova senha.');
      navigate('/login', { replace: true });
    } catch (err) {
      setError(parseError(err).message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <AuthLayout title="Nova senha" lead="Escolha uma nova senha para a sua conta."
      footer={<Link to="/login">Voltar para o login</Link>}>
      {!token ? (
        <div className="alert alert--error" role="alert"><Icon name="alert" />Link inválido. Peça um novo link.</div>
      ) : (
        <form onSubmit={submit} className="form-grid" noValidate>
          {error && <div className="alert alert--error" role="alert"><Icon name="alert" />{error}</div>}
          <div className="field">
            <label className="field__label" htmlFor="password">Nova senha</label>
            <PasswordInput id="password" autoComplete="new-password" required autoFocus
              value={password} onChange={(e) => setPassword(e.target.value)} />
            <span className="field__hint">Mínimo de 8 caracteres.</span>
          </div>
          <div className="field">
            <label className="field__label" htmlFor="confirm">Confirmar senha</label>
            <PasswordInput id="confirm" autoComplete="new-password" required
              value={confirm} onChange={(e) => setConfirm(e.target.value)} />
          </div>
          <button type="submit" className="btn btn--primary btn--block" disabled={loading}>
            {loading && <Spinner label="Salvando…" />}Redefinir senha
          </button>
        </form>
      )}
    </AuthLayout>
  );
}
