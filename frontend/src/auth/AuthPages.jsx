import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from './AuthContext';
import { authRequest } from './authApi';

function AuthShell({ eyebrow, title, description, children, footer }) {
  return (
    <main className="auth-page">
      <section className="auth-card" aria-labelledby="auth-title">
        <aside className="auth-aside" aria-label="About Posteroids">
          <Link className="auth-brand" to="/" aria-label="Posteroids home">POSTEROIDS<span>.</span></Link>
          <div className="auth-art" aria-hidden="true">
            <span className="auth-art-card auth-art-card-back">MAKE IT YOURS</span>
            <span className="auth-art-card auth-art-card-front"><i>YOUR SPACE.</i><b>YOUR<br />STORY.</b></span>
            <span className="auth-art-star">✳</span>
          </div>
          <p className="auth-aside-kicker">PRINTS THAT FEEL PERSONAL</p>
          <p className="auth-aside-copy">Find the little things that make a space feel like yours.</p>
          <div className="auth-aside-meta"><span>WALL ART</span><span>POLAROIDS</span><span>GOOD TASTE</span></div>
        </aside>
        <div className="auth-panel">
          <p className="auth-eyebrow">{eyebrow}</p>
          <h1 id="auth-title">{title}</h1>
          <p className="auth-description">{description}</p>
          {children}
          {footer && <div className="auth-footer">{footer}</div>}
          <p className="auth-session-note"><span aria-hidden="true">●</span> Your account is protected with a secure sign-in session.</p>
        </div>
      </section>
    </main>
  );
}

function FormError({ children }) {
  return children ? <p className="auth-error" role="alert">{children}</p> : null;
}

export function LoginPage() {
  const location = useLocation();
  const navigate = useNavigate();
  const { saveSession } = useAuth();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  async function handleSubmit(event) {
    event.preventDefault();
    setError('');
    setBusy(true);
    try {
      saveSession(await authRequest('/auth/login', { email, password }));
      navigate(location.state?.from || '/', { replace: true });
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <AuthShell eyebrow="WELCOME BACK" title="Good to see you." description="Sign in with the email and password you used to create your account." footer={<>New to Posteroids? <Link to="/register">Create an account</Link></>}>
      <form className="auth-form" onSubmit={handleSubmit}>
        <label htmlFor="login-email">Email address</label>
        <input id="login-email" type="email" autoComplete="email" required value={email} onChange={(event) => setEmail(event.target.value)} />
        <div className="auth-label-row">
          <label htmlFor="login-password">Password</label>
          <button className="auth-text-button" type="button" onClick={() => setShowPassword((value) => !value)}>{showPassword ? 'Hide' : 'Show'}</button>
        </div>
        <input id="login-password" type={showPassword ? 'text' : 'password'} autoComplete="current-password" required value={password} onChange={(event) => setPassword(event.target.value)} />
        <FormError>{error}</FormError>
        <button className="auth-submit" type="submit" disabled={busy}>{busy ? 'Signing in…' : 'Sign in'}</button>
      </form>
    </AuthShell>
  );
}

export function RegisterPage() {
  const location = useLocation();
  const navigate = useNavigate();
  const { saveSession } = useAuth();
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setError('');
    if (password !== confirmPassword) return setError('Your passwords do not match.');
    if (password.length < 8) return setError('Use at least 8 characters for your password.');
    setBusy(true);
    try {
      saveSession(await authRequest('/auth/register', { name, email, password }));
      navigate(location.state?.from || '/', { replace: true });
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <AuthShell eyebrow="JOIN THE COMMUNITY" title="Make it yours." description="Create your account with your name, email and password. You’ll be signed in as soon as it’s created." footer={<>Already have an account? <Link to="/login">Sign in</Link></>}>
      <form className="auth-form" onSubmit={handleSubmit}>
        <label htmlFor="register-name">Name</label>
        <input id="register-name" type="text" autoComplete="name" maxLength={100} required value={name} onChange={(event) => setName(event.target.value)} />
        <label htmlFor="register-email">Email address</label>
        <input id="register-email" type="email" autoComplete="email" required value={email} onChange={(event) => setEmail(event.target.value)} />
        <div className="auth-label-row">
          <label htmlFor="register-password">Password</label>
          <button className="auth-text-button" type="button" onClick={() => setShowPassword((value) => !value)}>{showPassword ? 'Hide' : 'Show'}</button>
        </div>
        <input id="register-password" type={showPassword ? 'text' : 'password'} autoComplete="new-password" minLength={8} maxLength={72} required value={password} onChange={(event) => setPassword(event.target.value)} />
        <p className="auth-field-hint">Use 8–72 characters. Your password is stored as a secure hash.</p>
        <label htmlFor="confirm-password">Confirm password</label>
        <input id="confirm-password" type={showPassword ? 'text' : 'password'} autoComplete="new-password" minLength={8} maxLength={72} required value={confirmPassword} onChange={(event) => setConfirmPassword(event.target.value)} />
        <FormError>{error}</FormError>
        <button className="auth-submit" type="submit" disabled={busy}>{busy ? 'Creating account…' : 'Create account'}</button>
      </form>
    </AuthShell>
  );
}
