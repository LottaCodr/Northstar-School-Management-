import { useEffect, useState } from 'react';
import { LogOut, ShieldCheck, UserRound, KeyRound, Database, Smartphone, Trash2 } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../lib/useToast';
import Toast from '../components/Toast';
import { apiFetch, apiMfaDisable, apiMfaEnable, apiMfaSetup } from '../lib/api';

const ROLE_MATRIX = [
  { role: 'ADMIN', scope: 'Full access: students, staff, finance, academics, timetable, announcements, audit log, data rights' },
  { role: 'TEACHER', scope: 'Read directory; take attendance; record grades' },
  { role: 'FINANCE', scope: 'Manage invoices, payments and online checkout; read directory' },
  { role: 'PARENT', scope: 'Family portal: own children’s attendance, grades, fees + online payment, data export' },
  { role: 'STUDENT', scope: 'Family portal: own attendance, grades, and fee status' },
];

export default function Settings() {
  const { user, logout } = useAuth();
  const { toast, notify } = useToast();
  const [mfaEnabled, setMfaEnabled] = useState(null);
  const [setup, setSetup] = useState(null); // {secret, otpauthUri}
  const [code, setCode] = useState('');
  const [mfaError, setMfaError] = useState('');

  useEffect(() => {
    let cancelled = false;
    apiFetch('/api/v1/auth/me')
      .then((me) => {
        if (!cancelled) setMfaEnabled(me.mfaEnabled);
      })
      .catch(() => {});
    return () => {
      cancelled = true;
    };
  }, []);

  const startSetup = async () => {
    setMfaError('');
    try {
      setSetup(await apiMfaSetup());
    } catch (e) {
      setMfaError(e.network ? 'MFA setup needs the live API (unavailable in demo mode).' : e.message);
    }
  };

  const confirmEnable = async (e) => {
    e.preventDefault();
    setMfaError('');
    try {
      await apiMfaEnable(code.trim());
      setMfaEnabled(true);
      setSetup(null);
      setCode('');
      notify('Two-factor authentication enabled');
    } catch (err) {
      setMfaError(err.message);
    }
  };

  const confirmDisable = async (e) => {
    e.preventDefault();
    setMfaError('');
    try {
      await apiMfaDisable(code.trim());
      setMfaEnabled(false);
      setCode('');
      notify('Two-factor authentication disabled');
    } catch (err) {
      setMfaError(err.message);
    }
  };

  const purgeAudit = async () => {
    try {
      const result = await apiFetch('/api/v1/audit/purge', { method: 'POST' });
      notify(`Retention purge complete — ${result.deleted} old audit entries removed`);
    } catch (e) {
      notify(e.network ? 'Demo mode — connect the API to purge' : e.message);
    }
  };

  return (
    <>
      <div className="welcome-row">
        <div>
          <div className="eyebrow">MORE</div>
          <h1>Settings</h1>
          <p className="welcome-sub">Your account, security, and data protection posture.</p>
        </div>
        <button className="outline-btn" onClick={logout}>
          <LogOut size={15} /> Sign out
        </button>
      </div>

      <div className="settings-grid">
        <section className="panel settings-panel">
          <div className="panel-heading">
            <div>
              <h2>
                <UserRound size={13} className="panel-h2-icon" />
                Account
              </h2>
              <p>Your signed-in identity</p>
            </div>
          </div>
          <div className="settings-list">
            <div>
              <b >Name:</b> {user?.displayName}
            </div>
            <div>
              <b >Username:</b> {user?.username}
            </div>
            <div>
              <b >Role:</b> {user?.role}
            </div>
            <div>
              <b >Session:</b> {user?.demo ? 'Demo mode (offline, sample data)' : 'Live API token (12h expiry)'}
            </div>
          </div>
        </section>

        <section className="panel settings-panel">
          <div className="panel-heading">
            <div>
              <h2>
                <Smartphone size={13} className="panel-h2-icon" />
                Two-factor authentication (MFA)
              </h2>
              <p>TOTP — works with Google Authenticator, Authy, 1Password…</p>
            </div>
            {mfaEnabled !== null && (
              <span className={`status-badge ${mfaEnabled ? 'published' : 'draft'}`}>
                <i />
                {mfaEnabled ? 'Enabled' : 'Not enabled'}
              </span>
            )}
          </div>
          <div className="settings-list">
            {mfaError && (
              <div className="login-error" role="alert" className="mfa-error-gap">
                {mfaError}
              </div>
            )}
            {mfaEnabled === false && !setup && (
              <>
                <p style={{ margin: '0 0 10px' }}>Protect this account with a six-digit authenticator code at sign-in.</p>
                <button className="outline-btn" onClick={startSetup}>
                  <ShieldCheck size={14} /> Set up MFA
                </button>
              </>
            )}
            {setup && (
              <form onSubmit={confirmEnable}>
                <p style={{ margin: '0 0 8px' }}>Add this key to your authenticator app, then enter the code it shows:</p>
                <div className="mfa-secret">{setup.secret}</div>
                <p className="mfa-uri">{setup.otpauthUri}</p>
                <label className="mfa-code-label">
                  Code from app
                  <input
                    value={code}
                    onChange={(e) => setCode(e.target.value.replaceAll(/\D/g, '').slice(0, 6))}
                    inputMode="numeric"
                    placeholder="123456"
                    className="mfa-code-input"
                    required
                  />
                </label>
                <div className="mfa-actions">
                  <button className="primary-btn" type="submit" disabled={code.length !== 6}>
                    Enable MFA
                  </button>
                  <button className="outline-btn" type="button" onClick={() => setSetup(null)}>
                    Cancel
                  </button>
                </div>
              </form>
            )}
            {mfaEnabled === true && (
              <form onSubmit={confirmDisable}>
                <p style={{ margin: '0 0 8px' }}>MFA is active. Enter a current code to disable it.</p>
                <label className="mfa-code-label">
                  Code from app
                  <input
                    value={code}
                    onChange={(e) => setCode(e.target.value.replaceAll(/\D/g, '').slice(0, 6))}
                    inputMode="numeric"
                    placeholder="123456"
                    className="mfa-code-input"
                    required
                  />
                </label>
                <button className="outline-btn" type="submit" className="mfa-disable-btn" disabled={code.length !== 6}>
                  Disable MFA
                </button>
              </form>
            )}
            {mfaEnabled === null && <p style={{ margin: 0 }}>Demo mode — connect the live API to manage MFA.</p>}
          </div>
        </section>

        <section className="panel settings-panel">
          <div className="panel-heading">
            <div>
              <h2>
                <KeyRound size={13} className="panel-h2-icon" />
                Role permissions
              </h2>
              <p>Enforced server-side on every endpoint</p>
            </div>
          </div>
          <div className="settings-roles">
            {ROLE_MATRIX.map((row) => (
              <div key={row.role} className="settings-role-row">
                <b >{row.role}</b> — {row.scope}
              </div>
            ))}
          </div>
        </section>

        <section className="panel settings-panel">
          <div className="panel-heading">
            <div>
              <h2>
                <ShieldCheck size={13} className="panel-h2-icon" />
                Data protection (GDPR/FERPA)
              </h2>
              <p>Rights workflows and retention</p>
            </div>
          </div>
          <div className="settings-list">
            <div>✅ All write operations are recorded in an append-only audit log</div>
            <div>✅ Per-student data export (Students → row action, or family portal)</div>
            <div>✅ Erasure by anonymization (Students → row action, admin only)</div>
            <div>✅ Parent/student portal is scoped to linked records only</div>
            <div>✅ Audit retention purge after the configured window (5 years)</div>
            {user?.role === 'ADMIN' && (
              <div className="mfa-disable-btn">
                <button className="outline-btn" onClick={purgeAudit}>
                  <Trash2 size={14} /> Run audit retention purge
                </button>
              </div>
            )}
          </div>
        </section>

        <section className="panel settings-panel">
          <div className="panel-heading">
            <div>
              <h2>
                <Database size={13} className="panel-h2-icon" />
                Storage
              </h2>
              <p>Where records live</p>
            </div>
          </div>
          <div className="settings-list">
            <div>
              <b >Dev:</b> H2 in-memory (demo data resets on restart)
            </div>
            <div>
              <b >Prod:</b> PostgreSQL, schema owned by Flyway migrations (<code>ddl-auto: validate</code>)
            </div>
            <div>
              <b >Compose:</b> <code>docker compose up</code> starts Postgres + API + web together
            </div>
          </div>
        </section>
      </div>
      <Toast message={toast} />
    </>
  );
}
