import { LogOut, ShieldCheck, UserRound, KeyRound, Database } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

const ROLE_MATRIX = [
  { role: 'ADMIN', scope: 'Full access: students, staff, finance, academics, announcements, audit log' },
  { role: 'TEACHER', scope: 'Read directory; take attendance; record grades' },
  { role: 'FINANCE', scope: 'Manage invoices and payments; read directory' },
  { role: 'PARENT', scope: 'Read-only directory access (child-scoped views are a roadmap item)' },
  { role: 'STUDENT', scope: 'Read-only directory access (self-service portal is a roadmap item)' },
];

export default function Settings() {
  const { user, logout } = useAuth();

  return (
    <>
      <div className="welcome-row">
        <div>
          <div className="eyebrow">MORE</div>
          <h1>Settings</h1>
          <p className="welcome-sub">Your account, access model, and data protection posture.</p>
        </div>
        <button className="outline-btn" onClick={logout}>
          <LogOut size={15} /> Sign out
        </button>
      </div>

      <div className="settings-grid">
        <section className="panel" style={{ padding: '17px 18px' }}>
          <div className="panel-heading">
            <div>
              <h2>
                <UserRound size={13} style={{ verticalAlign: '-2px', marginRight: 6 }} />
                Account
              </h2>
              <p>Your signed-in identity</p>
            </div>
          </div>
          <div style={{ marginTop: 14, fontSize: 10, color: '#66726b', lineHeight: 2 }}>
            <div>
              <b style={{ color: '#37433d' }}>Name:</b> {user?.displayName}
            </div>
            <div>
              <b style={{ color: '#37433d' }}>Username:</b> {user?.username}
            </div>
            <div>
              <b style={{ color: '#37433d' }}>Role:</b> {user?.role}
            </div>
            <div>
              <b style={{ color: '#37433d' }}>Session:</b> {user?.demo ? 'Demo mode (offline, sample data)' : 'Live API token (12h expiry)'}
            </div>
          </div>
        </section>

        <section className="panel" style={{ padding: '17px 18px' }}>
          <div className="panel-heading">
            <div>
              <h2>
                <KeyRound size={13} style={{ verticalAlign: '-2px', marginRight: 6 }} />
                Role permissions
              </h2>
              <p>Enforced server-side on every endpoint</p>
            </div>
          </div>
          <div style={{ marginTop: 14 }}>
            {ROLE_MATRIX.map((row) => (
              <div key={row.role} style={{ fontSize: 9, color: '#66726b', padding: '7px 0', borderBottom: '1px solid #f0f2ef' }}>
                <b style={{ color: '#37433d' }}>{row.role}</b> — {row.scope}
              </div>
            ))}
          </div>
        </section>

        <section className="panel" style={{ padding: '17px 18px' }}>
          <div className="panel-heading">
            <div>
              <h2>
                <ShieldCheck size={13} style={{ verticalAlign: '-2px', marginRight: 6 }} />
                Data protection
              </h2>
              <p>GDPR/FERPA readiness status</p>
            </div>
          </div>
          <div style={{ marginTop: 14, fontSize: 10, color: '#66726b', lineHeight: 2 }}>
            <div>✅ All write operations are recorded in an append-only audit log</div>
            <div>✅ API requires authentication; authorization is role-based</div>
            <div>✅ Errors never leak stack traces to clients</div>
            <div>⏳ Retention/erasure workflows and per-student export — roadmap</div>
            <div>⏳ TLS termination and at-rest encryption — deployment checklist</div>
          </div>
        </section>

        <section className="panel" style={{ padding: '17px 18px' }}>
          <div className="panel-heading">
            <div>
              <h2>
                <Database size={13} style={{ verticalAlign: '-2px', marginRight: 6 }} />
                Storage
              </h2>
              <p>Where records live</p>
            </div>
          </div>
          <div style={{ marginTop: 14, fontSize: 10, color: '#66726b', lineHeight: 2 }}>
            <div>
              <b style={{ color: '#37433d' }}>Current:</b> H2 in-memory (demo data resets on restart)
            </div>
            <div>
              <b style={{ color: '#37433d' }}>Planned:</b> PostgreSQL with Flyway migrations before real student data
            </div>
          </div>
        </section>
      </div>
    </>
  );
}
