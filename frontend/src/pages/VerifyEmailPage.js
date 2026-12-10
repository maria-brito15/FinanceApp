import { useEffect, useRef, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import AuthLayout from './AuthLayout';
import Icon from '../components/Icon';
import { PageLoading } from '../components/Spinner';
import { useAuth } from '../context/AuthContext';
import { authApi } from '../services/finance';
import { parseError } from '../services/api';

/** Opened from the e-mail link; redeems the token once and reports the result. */
export default function VerifyEmailPage() {
  const [params] = useSearchParams();
  const token = params.get('token') || '';
  const { status, user, setUser } = useAuth();
  const [state, setState] = useState({ phase: 'loading', message: '' });
  const started = useRef(false);

  useEffect(() => {
    if (started.current) return; // StrictMode runs effects twice; the token is single-use
    started.current = true;
    if (!token) {
      setState({ phase: 'error', message: 'Link inválido.' });
      return;
    }
    authApi.verifyEmail(token)
      .then(() => {
        setState({ phase: 'ok', message: '' });
        if (user) setUser({ ...user, emailVerified: true });
      })
      .catch((err) => setState({ phase: 'error', message: parseError(err).message }));
  }, [token, user, setUser]);

  const back = status === 'authenticated' ? <Link to="/dashboard">Ir para o painel</Link> : <Link to="/login">Ir para o login</Link>;

  return (
    <AuthLayout title="Confirmação de e-mail" lead="" footer={back}>
      {state.phase === 'loading' && <PageLoading />}
      {state.phase === 'ok' && (
        <div className="alert alert--info" role="status"><Icon name="alert" />E-mail confirmado com sucesso!</div>
      )}
      {state.phase === 'error' && (
        <div className="alert alert--error" role="alert"><Icon name="alert" />{state.message}</div>
      )}
    </AuthLayout>
  );
}
