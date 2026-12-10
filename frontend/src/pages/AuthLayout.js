import Brand from '../components/Brand';

/** Split-screen layout shared by login and registration. */
export default function AuthLayout({ title, lead, children, footer }) {
  return (
    <div className="auth">
      <section className="auth__brand" aria-hidden="true">
        <Brand />
        <div className="auth__pitch">
          <h2>Suas finanças, num só lugar.</h2>
          <p>Registre entradas e saídas, acompanhe o saldo e entenda para onde vai o seu dinheiro.</p>
        </div>
        <span />
      </section>
      <main className="auth__panel">
        <div className="auth__form">
          <Brand />
          <div>
            <h1 className="auth__title">{title}</h1>
            <p className="auth__lead">{lead}</p>
          </div>
          {children}
          <p className="auth__switch">{footer}</p>
        </div>
      </main>
    </div>
  );
}
