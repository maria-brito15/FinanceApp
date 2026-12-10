import { useEffect, useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import Brand from './Brand';
import Icon from './Icon';
import { initials } from '../utils/format';

const NAV = [
  { to: '/dashboard', label: 'Painel', icon: 'dashboard' },
  { to: '/history', label: 'Transações', icon: 'list' },
  { to: '/profile', label: 'Perfil', icon: 'user' },
];

/** Authenticated layout: persistent sidebar on laptops, slide-in drawer on smaller screens. */
export default function AppShell() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [menuOpen, setMenuOpen] = useState(false);

  useEffect(() => { setMenuOpen(false); }, [location.pathname]);

  useEffect(() => {
    if (!menuOpen) return undefined;
    const onKey = (e) => e.key === 'Escape' && setMenuOpen(false);
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  }, [menuOpen]);

  const handleLogout = async () => {
    await logout();
    navigate('/login', { replace: true });
  };

  return (
    <div className="shell">
      <a className="skip-link" href="#main">Pular para o conteúdo</a>
      {menuOpen && <div className="scrim" onClick={() => setMenuOpen(false)} aria-hidden="true" />}

      <aside id="sidebar" className="sidebar" data-open={menuOpen}>
        <Brand />
        <nav className="nav" aria-label="Principal">
          {NAV.map((item) => (
            <NavLink key={item.to} to={item.to} className="nav__link">
              <Icon name={item.icon} />
              {item.label}
            </NavLink>
          ))}
        </nav>
        <div className="account">
          <span className="avatar" aria-hidden="true">{initials(user?.username)}</span>
          <div className="account__text">
            <div className="account__name">{user?.username}</div>
            <div className="account__email">{user?.email}</div>
          </div>
          <button type="button" className="icon-btn" onClick={handleLogout} aria-label="Sair da conta" title="Sair da conta">
            <Icon name="logout" />
          </button>
        </div>
      </aside>

      <div className="shell__main">
        <header className="topbar">
          <button
            type="button" className="icon-btn" aria-label="Abrir menu"
            aria-expanded={menuOpen} aria-controls="sidebar" onClick={() => setMenuOpen(true)}
          >
            <Icon name="menu" />
          </button>
          <Brand />
        </header>
        <main id="main" className="content" tabIndex={-1}>
          <Outlet />
        </main>
      </div>
    </div>
  );
}
