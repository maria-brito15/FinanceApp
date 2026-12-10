import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import AuthLayout from './AuthLayout';
import Icon from '../components/Icon';
import PasswordInput from '../components/PasswordInput';
import Spinner from '../components/Spinner';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { authApi } from '../services/finance';
import { parseError } from '../services/api';

export default function RegisterPage() {
  const { login } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const [form, setForm] = useState({ username: '', email: '', password: '', confirm: '' });
  const [errors, setErrors] = useState({});
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const set = (name) => (e) => {
    setForm((f) => ({ ...f, [name]: e.target.value }));
    setErrors((prev) => ({ ...prev, [name]: undefined }));
  };

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    const found = {};
    if (form.password.length < 8) found.password = 'A senha deve ter pelo menos 8 caracteres.';
    if (form.password !== form.confirm) found.confirm = 'As senhas não coincidem.';
    setErrors(found);
    if (Object.keys(found).length > 0) return;

    setLoading(true);
    try {
      await authApi.register(form.username.trim(), form.email.trim(), form.password);
      await login(form.email.trim(), form.password);
      toast.success('Conta criada com sucesso!');
      navigate('/dashboard', { replace: true });
    } catch (err) {
      const parsed = parseError(err);
      setErrors(parsed.fieldErrors);
      setError(parsed.message);
    } finally {
      setLoading(false);
    }
  };

  const invalid = (name) => ({
    'aria-invalid': errors[name] ? 'true' : undefined,
    'aria-describedby': errors[name] ? `err-${name}` : undefined,
  });
  const Err = ({ name }) => (errors[name] ? <span id={`err-${name}`} className="field__error">{errors[name]}</span> : null);

  return (
    <AuthLayout
      title="Criar conta"
      lead="Comece a organizar seu dinheiro em poucos minutos."
      footer={<>Já tem uma conta? <Link to="/login">Entrar</Link></>}
    >
      <form onSubmit={submit} className="form-grid" noValidate>
        {error && !Object.values(errors).some(Boolean) && (
          <div className="alert alert--error" role="alert"><Icon name="alert" />{error}</div>
        )}
        <div className="field">
          <label className="field__label" htmlFor="username">Nome de usuário</label>
          <input id="username" className="input" autoComplete="username" required maxLength={50} autoFocus
            value={form.username} onChange={set('username')} {...invalid('username')} />
          <Err name="username" />
        </div>
        <div className="field">
          <label className="field__label" htmlFor="email">E-mail</label>
          <input id="email" className="input" type="email" autoComplete="email" required maxLength={100}
            placeholder="voce@exemplo.com" value={form.email} onChange={set('email')} {...invalid('email')} />
          <Err name="email" />
        </div>
        <div className="field">
          <label className="field__label" htmlFor="password">Senha</label>
          <PasswordInput id="password" autoComplete="new-password" required
            value={form.password} onChange={set('password')} {...invalid('password')} />
          <span className="field__hint">Mínimo de 8 caracteres.</span>
          <Err name="password" />
        </div>
        <div className="field">
          <label className="field__label" htmlFor="confirm">Confirmar senha</label>
          <PasswordInput id="confirm" autoComplete="new-password" required
            value={form.confirm} onChange={set('confirm')} {...invalid('confirm')} />
          <Err name="confirm" />
        </div>
        <button type="submit" className="btn btn--primary btn--block" disabled={loading}>
          {loading && <Spinner label="Criando conta…" />}Criar conta
        </button>
      </form>
    </AuthLayout>
  );
}
