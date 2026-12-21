import { useMemo, useState } from 'react';
import { HeartHandshake, WalletCards, Download } from 'lucide-react';
import EmptyState from '../components/EmptyState';
import StatusBadge from '../components/StatusBadge';
import { useResource } from '../lib/useResource';
import { mockPortalAttendance, mockPortalFinance, mockPortalGrades, mockPortalMe } from '../lib/mock';
import { apiFetch } from '../lib/api';
import { formatDate, formatMoney, initialsOf, colorForIndex, titleCase } from '../lib/format';

const TABS = ['Attendance', 'Grades', 'Fees'];

export default function Portal({ notify, user }) {
  const { data: me, demo } = useResource('/api/v1/portal/me', mockPortalMe(user?.role));
  const [selectedId, setSelectedId] = useState(null);
  const [tab, setTab] = useState('Attendance');
  const [payingId, setPayingId] = useState(null);

  const student = useMemo(
    () => me.students.find((s) => s.id === selectedId) ?? me.students[0] ?? null,
    [me, selectedId]
  );

  const attendance = useResource(
    student && tab === 'Attendance' ? `/api/v1/portal/students/${student.id}/attendance` : null,
    mockPortalAttendance()
  );
  const grades = useResource(
    student && tab === 'Grades' ? `/api/v1/portal/students/${student.id}/grades` : null,
    mockPortalGrades()
  );
  const finance = useResource(
    student && tab === 'Fees' ? `/api/v1/portal/students/${student.id}/finance` : null,
    mockPortalFinance()
  );

  const payOnline = async (invoice) => {
    setPayingId(invoice.id);
    try {
      const session = await apiFetch('/api/v1/payments/checkout', { method: 'POST', body: { invoiceId: invoice.id } });
      // Mock gateway: the hosted checkout page + provider callback are simulated server-side.
      const payment = await apiFetch('/api/v1/payments/mock/complete', {
        method: 'POST',
        body: { reference: session.reference },
      });
      notify(`Payment confirmed — receipt ${payment.receiptNumber}`);
      finance.refresh();
    } catch (e) {
      notify(e.network ? 'Demo mode — connect the API to try online payments' : e.message);
    } finally {
      setPayingId(null);
    }
  };

  const exportData = async () => {
    try {
      const bundle = await apiFetch(`/api/v1/students/${student.id}/export`);
      const blob = new Blob([JSON.stringify(bundle, null, 2)], { type: 'application/json' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `northstar-data-export-${student.studentNumber}.json`;
      a.click();
      URL.revokeObjectURL(url);
      notify('Data export downloaded');
    } catch (e) {
      notify(e.network ? 'Demo mode — connect the API to export data' : e.message);
    }
  };

  return (
    <>
      <div className="welcome-row">
        <div>
          <div className="eyebrow">FAMILY PORTAL</div>
          <h1>{user?.role === 'STUDENT' ? 'My records' : 'My students'}</h1>
          <p className="welcome-sub">
            {demo ? 'Sample data — API unreachable' : 'Attendance, grades, and fees — scoped to your family.'}
          </p>
        </div>
        {student && (
          <button className="outline-btn" onClick={exportData}>
            <Download size={15} /> Export data
          </button>
        )}
      </div>

      {me.students.length > 1 && (
        <div className="portal-children">
          {me.students.map((s, i) => (
            <button
              key={s.id}
              className={`portal-child ${student?.id === s.id ? 'selected' : ''}`}
              onClick={() => setSelectedId(s.id)}
            >
              <div className={`avatar ${colorForIndex(i)}`}>{initialsOf(`${s.firstName} ${s.lastName}`)}</div>
              <div>
                <b>
                  {s.firstName} {s.lastName}
                </b>
                <span>
                  {s.grade} · {s.className}
                </span>
              </div>
            </button>
          ))}
        </div>
      )}

      {!student && <EmptyState icon={HeartHandshake} title="No linked students" hint="Ask the school office to link your account." />}

      {student && (
        <>
          <div className="portal-student-head">
            <div className="avatar mint">{initialsOf(`${student.firstName} ${student.lastName}`)}</div>
            <div>
              <b style={{ font: '700 13px Manrope, sans-serif' }}>
                {student.firstName} {student.lastName}
              </b>
              <div className="welcome-sub" style={{ marginTop: 2 }}>
                {student.studentNumber} · {student.grade} · {student.className}
              </div>
            </div>
            <div className="segmented" style={{ marginLeft: 'auto' }}>
              {TABS.map((t) => (
                <button key={t} className={tab === t ? 'selected' : ''} onClick={() => setTab(t)}>
                  {t}
                </button>
              ))}
            </div>
          </div>

          {tab === 'Attendance' && (
            <>
              <div className="module-kpis">
                <div className="mini-stat">
                  <span>Present</span>
                  <b>{attendance.data.present}</b>
                  <small>Last 90 days</small>
                </div>
                <div className="mini-stat">
                  <span>Absent</span>
                  <b>{attendance.data.absent}</b>
                  <small>Last 90 days</small>
                </div>
                <div className="mini-stat">
                  <span>Late / excused</span>
                  <b>
                    {attendance.data.late} / {attendance.data.excused}
                  </b>
                  <small>Last 90 days</small>
                </div>
              </div>
              <section className="panel module-panel">
                <div className="directory-heading">
                  <div>
                    <h2>Recent attendance</h2>
                    <p>Latest register entries</p>
                  </div>
                </div>
                <div className="table-scroll">
                  <table>
                    <thead>
                      <tr>
                        <th>DATE</th>
                        <th>STATUS</th>
                        <th>NOTE</th>
                      </tr>
                    </thead>
                    <tbody>
                      {(attendance.data.recent ?? []).map((r) => (
                        <tr key={r.id}>
                          <td className="id-cell">{formatDate(r.date)}</td>
                          <td>
                            <StatusBadge status={titleCase(r.status)} />
                          </td>
                          <td className="id-cell">{r.note ?? '—'}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                  {(attendance.data.recent ?? []).length === 0 && <EmptyState title="No attendance yet" hint="Entries appear once the register is taken." />}
                </div>
              </section>
            </>
          )}

          {tab === 'Grades' && (
            <section className="panel module-panel">
              <div className="directory-heading">
                <div>
                  <h2>Grades</h2>
                  <p>Assessment scores this year</p>
                </div>
              </div>
              <div className="table-scroll">
                <table>
                  <thead>
                    <tr>
                      <th>ASSESSMENT</th>
                      <th>SUBJECT</th>
                      <th>TERM</th>
                      <th>SCORE</th>
                      <th>%</th>
                    </tr>
                  </thead>
                  <tbody>
                    {grades.data.map((g, i) => (
                      <tr key={i}>
                        <td>
                          <div className="grade-cell">
                            <b>{g.assessment}</b>
                            <span>{formatDate(g.assessmentDate)}</span>
                          </div>
                        </td>
                        <td className="id-cell">{g.subject}</td>
                        <td className="id-cell">{g.term}</td>
                        <td className="id-cell">
                          {g.score} / {g.maxScore}
                        </td>
                        <td>
                          <b style={{ color: g.percent >= 50 ? '#2e7d5b' : '#b3564a' }}>{g.percent != null ? `${g.percent}%` : '—'}</b>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
                {grades.data.length === 0 && <EmptyState title="No grades yet" hint="Scores appear after assessments are graded." />}
              </div>
            </section>
          )}

          {tab === 'Fees' && (
            <>
              <div className="module-kpis">
                <div className="mini-stat">
                  <span>Outstanding</span>
                  <b>{formatMoney(finance.data.outstanding, 'NGN')}</b>
                  <small>Awaiting payment</small>
                </div>
                <div className="mini-stat">
                  <span>Paid to date</span>
                  <b>{formatMoney(finance.data.totalPaid, 'NGN')}</b>
                  <small>All confirmed payments</small>
                </div>
              </div>
              <section className="panel module-panel">
                <div className="directory-heading">
                  <div>
                    <h2>Invoices</h2>
                    <p>Pay securely online — receipts are issued automatically</p>
                  </div>
                </div>
                <div className="table-scroll">
                  <table>
                    <thead>
                      <tr>
                        <th>INVOICE</th>
                        <th>AMOUNT</th>
                        <th>PAID</th>
                        <th>DUE</th>
                        <th>STATUS</th>
                        <th></th>
                      </tr>
                    </thead>
                    <tbody>
                      {(finance.data.invoices ?? []).map((inv) => (
                        <tr key={inv.id}>
                          <td>
                            <div className="grade-cell">
                              <b>{inv.invoiceNumber}</b>
                              <span>{inv.description}</span>
                            </div>
                          </td>
                          <td className="id-cell">{formatMoney(inv.amount, inv.currency)}</td>
                          <td className="id-cell">{formatMoney(inv.amountPaid, inv.currency)}</td>
                          <td className="id-cell">{formatDate(inv.dueDate)}</td>
                          <td>
                            <StatusBadge status={titleCase(inv.status)} />
                          </td>
                          <td>
                            {['ISSUED', 'PARTIALLY_PAID'].includes(inv.status) && (
                              <button className="text-button" disabled={payingId === inv.id} onClick={() => payOnline(inv)}>
                                <WalletCards size={13} /> {payingId === inv.id ? 'Processing…' : 'Pay online'}
                              </button>
                            )}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                  {(finance.data.invoices ?? []).length === 0 && <EmptyState title="No invoices" hint="Nothing is due right now." />}
                </div>
                <div className="table-footer">
                  <span>
                    Receipts: <b>{(finance.data.payments ?? []).length}</b> confirmed payment(s)
                  </span>
                </div>
              </section>
            </>
          )}
        </>
      )}
    </>
  );
}
