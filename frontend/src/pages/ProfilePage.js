import { useEffect, useState } from 'react';
import PageHeader from '../components/PageHeader';
import Icon from '../components/Icon';
import Spinner from '../components/Spinner';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { userApi } from '../services/finance';
import { parseError } from '../services/api';
import { initials } from '../utils/format';

export default function ProfilePage() {
  const { user, setUser } = useAuth();
  const toast = useToast();
  const [form, setForm] = useState({ username: '', email: '' });
  const [errors, setErrors] = useState({});
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (user) setForm({ username: user.username, email: user.email });
  }, [user]);

  const set = (name) => (e) => {
    setForm((f) => ({ ...f, [name]: e.target.value }));
    setErrors((prev) => ({ ...prev, [name]: undefined }));
  };

  const dirty = form.username !== user.username || form.email !== user.email;

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    setSaving(true);
    try {
      const updated = await userApi.update({ username: form.username, email: form.email });
      setUser(updated);
      setErrors({});
      toast.success('Perfil atualizado.');
    } catch (err) {
      const parsed = parseError(err);
      setErrors(parsed.fieldErrors);
      setError(parsed.message);
    } finally {
      setSaving(false);
    }
  };

  const invalid = (name) => ({
    'aria-invalid': errors[name] ? 'true' : undefined,
    'aria-describedby': errors[name] ? `err-${name}` : undefined,
  });

  return (
    <>
      <PageHeader title="Perfil" subtitle="Gerencie as informações da sua conta." />
      <div className="card" style={{ maxWidth: 560 }}>
        <div className="card__header">
          <div style={{ display: 'flex', alignItems: 'center', gap: 'var(--space-3)' }}>
            <span className="avatar" aria-hidden="true">{initials(user.username)}</span>
            <div>
              <h2 className="card__title">{user.username}</h2>
              <p className="card__subtitle">{user.email}</p>
            </div>
          </div>
        </div>
        <form className="card__body form-grid" onSubmit={submit} noValidate>
          {error && !Object.values(errors).some(Boolean) && (
            <div className="alert alert--error" role="alert"><Icon name="alert" />{error}</div>
          )}
          <div className="field">
            <label className="field__label" htmlFor="username">Nome de usuário</label>
            <input id="username" className="input" required maxLength={50} value={form.username}
              onChange={set('username')} {...invalid('username')} />
            {errors.username && <span id="err-username" className="field__error">{errors.username}</span>}
          </div>
          <div className="field">
            <label className="field__label" htmlFor="email">E-mail</label>
            <input id="email" className="input" type="email" required maxLength={100} value={form.email}
              onChange={set('email')} {...invalid('email')} />
            {errors.email && <span id="err-email" className="field__error">{errors.email}</span>}
          </div>
          <div>
            <button type="submit" className="btn btn--primary" disabled={saving || !dirty}>
              {saving && <Spinner label="Salvando…" />}Salvar alterações
            </button>
          </div>
        </form>
      </div>
    </>
  );
}
