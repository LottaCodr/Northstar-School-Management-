import { useState } from 'react';
import { LogIn, ShieldCheck } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

const DEMO_ACCOUNTS = [
  { username: 'admin', password: 'admin123', label: 'Administrator' },
  { username: 'teacher', password: 'teacher123', label: 'Teacher' },
  { username: 'finance', password: 'finance123', label: 'Finance' },
  { username: 'parent', password: 'parent123', label: 'Parent' },
  { username: 'student', password: 'student123', label: 'Student' },
];

export default function Login() {
  const { login, completeMfa } = useAuth();
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [mfaToken, setMfaToken] = useState(null);
  const [code, setCode] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const submitCredentials = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError('');
    try {
      const result = await login(username.trim(), password);
      if (result?.mfaRequired) {
        setMfaToken(result.mfaToken);
        setBusy(false);
      }
    } catch (err) {
      setError(err.message || 'Sign-in failed');
      setBusy(false);
    }
  };

  const submitCode = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError('');
    try {
      await completeMfa(mfaToken, code.trim());
    } catch (err) {
      setError(err.message || 'Invalid authenticator code');
      setBusy(false);
    }
  };

  return (
    <div className="login-wrap">
      <div className="login-card">
        <div className="login-brand">
          <div className="brand-mark">
            <span />
            <span />
            <span />
          </div>
          <div>
            <strong style={{ font: '800 20px Manrope, sans-serif', letterSpacing: '-1px' }}>northstar</strong>
          </div>
        </div>

        {mfaToken ? (
          <>
            <h1>Two-factor check</h1>
            <p>Enter the 6-digit code from your authenticator app.</p>
            {error && (
              <div className="login-error" role="alert">
                {error}
              </div>
            )}
            <form onSubmit={submitCode}>
              <label>
                Authenticator code
                <input
                  value={code}
                  onChange={(e) => setCode(e.target.value.replaceAll(/\D/g, '').slice(0, 6))}
                  inputMode="numeric"
                  autoComplete="one-time-code"
                  placeholder="123456"
                  autoFocus
                  required
                />
              </label>
              <button className="primary-btn login-submit" type="submit" disabled={busy || code.length !== 6}>
                <ShieldCheck size={15} />
                {busy ? 'Verifying…' : 'Verify & sign in'}
              </button>
              <button
                type="button"
                className="text-button"
                style={{ marginTop: 10 }}
                onClick={() => {
                  setMfaToken(null);
                  setCode('');
                  setError('');
                }}
              >
                ← Back to sign-in
              </button>
            </form>
          </>
        ) : (
          <>
            <h1>Sign in</h1>
            <p>Northstar School Management — staff and family access.</p>
            {error && (
              <div className="login-error" role="alert">
                {error}
              </div>
            )}
            <form onSubmit={submitCredentials}>
              <label>
                Username
                <input
                  value={username}
                  onChange={(e) => setUsername(e.target.value)}
                  autoComplete="username"
                  autoFocus
                  required
                />
              </label>
              <label>
                Password
                <input
                  type="password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  autoComplete="current-password"
                  required
                />
              </label>
              <button className="primary-btn login-submit" type="submit" disabled={busy}>
                <LogIn size={15} />
                {busy ? 'Signing in…' : 'Sign in'}
              </button>
            </form>
            <div className="demo-accounts">
              <p>Demo accounts (click to fill). If the API is offline you’ll continue in demo mode with sample data.</p>
              <div className="demo-chips">
                {DEMO_ACCOUNTS.map((account) => (
                  <button
                    key={account.username}
                    type="button"
                    className="demo-chip"
                    onClick={() => {
                      setUsername(account.username);
                      setPassword(account.password);
                    }}
                  >
                    {account.label}
                  </button>
                ))}
              </div>
            </div>
          </>
        )}
      </div>
    </div>
  );
}
