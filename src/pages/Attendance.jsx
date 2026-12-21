import { useEffect, useMemo, useState } from 'react';
import { ClipboardCheck, Save } from 'lucide-react';
import EmptyState from '../components/EmptyState';
import StatusBadge from '../components/StatusBadge';
import { useResource } from '../lib/useResource';
import { mockRegister, mockStudents } from '../lib/mock';
import { apiFetch } from '../lib/api';
import { ATTENDANCE_STATUSES, initialsOf, colorForIndex, titleCase } from '../lib/format';

export default function Attendance({ notify, user }) {
  const today = new Date().toISOString().slice(0, 10);
  const [date, setDate] = useState(today);
  const { data: register, setData: setRegister, demo } = useResource(`/api/v1/attendance?date=${date}`, mockRegister(date));
  const { data: students } = useResource('/api/v1/students?page=0&size=100', mockStudents, {
    map: (d) => (d.content ?? d),
  });
  const [draft, setDraft] = useState({}); // studentId -> status
  const [saving, setSaving] = useState(false);
  const canMark = user && ['TEACHER', 'ADMIN'].includes(user.role);

  // Pre-fill the draft from the loaded register whenever the date or data changes.
  useEffect(() => {
    const existing = {};
    register.forEach((entry) => {
      existing[entry.studentId] = entry.status;
    });
    setDraft(existing);
  }, [register]);

  const summary = useMemo(() => {
    const counts = { PRESENT: 0, ABSENT: 0, LATE: 0, EXCUSED: 0 };
    register.forEach((entry) => {
      counts[entry.status] = (counts[entry.status] ?? 0) + 1;
    });
    return counts;
  }, [register]);

  const setStatus = (studentId, status) => setDraft((d) => ({ ...d, [studentId]: status }));

  const submitRegister = async () => {
    const entries = Object.entries(draft).map(([studentId, status]) => ({ studentId, status }));
    if (entries.length === 0) {
      notify('Mark at least one student first');
      return;
    }
    setSaving(true);
    try {
      const saved = await apiFetch(`/api/v1/attendance/register?date=${date}`, { method: 'POST', body: { entries } });
      setRegister(saved);
      notify(`Register saved for ${date} (${saved.length} students)`);
    } catch (e) {
      if (e.network) {
        // Demo mode: apply locally
        const rows = entries.map((entry, i) => {
          const student = students.find((s) => s.id === entry.studentId) ?? {};
          return {
            id: `local-${date}-${i}`,
            studentId: entry.studentId,
            studentName: `${student.firstName ?? ''} ${student.lastName ?? ''}`.trim() || 'Student',
            studentNumber: student.studentNumber ?? '—',
            date,
            status: entry.status,
            markedAt: new Date().toISOString(),
            note: null,
          };
        });
        setRegister(rows);
        notify('Register saved locally (demo mode)');
      } else {
        notify(e.status === 403 ? 'Only teachers and admins can mark attendance' : e.message);
      }
    } finally {
      setSaving(false);
    }
  };

  return (
    <>
      <div className="welcome-row">
        <div>
          <div className="eyebrow">SCHOOL OPERATIONS</div>
          <h1>Attendance</h1>
          <p className="welcome-sub">Track daily attendance and follow up on absences.</p>
        </div>
        <button className="primary-btn" onClick={submitRegister} disabled={!canMark || saving} title={canMark ? '' : 'Only teachers and admins can submit the register'}>
          <Save size={16} /> {saving ? 'Saving…' : 'Submit register'}
        </button>
      </div>

      <div className="module-kpis">
        <div className="mini-stat">
          <span>Present</span>
          <b>{summary.PRESENT}</b>
          <small>{demo ? 'Sample data' : 'Marked today'}</small>
        </div>
        <div className="mini-stat">
          <span>Absent</span>
          <b>{summary.ABSENT}</b>
          <small>Families to follow up</small>
        </div>
        <div className="mini-stat">
          <span>Late / excused</span>
          <b>
            {summary.LATE} / {summary.EXCUSED}
          </b>
          <small>As of now</small>
        </div>
      </div>

      <section className="panel module-panel">
        <div className="directory-heading">
          <div>
            <h2>Daily register</h2>
            <p>Same-day upserts: re-submitting revises entries instead of duplicating them. Future dates are rejected.</p>
          </div>
          <div className="directory-tools">
            <input
              type="date"
              className="filter-select"
              value={date}
              max={today}
              onChange={(e) => setDate(e.target.value)}
              aria-label="Register date"
            />
          </div>
        </div>
        <div className="table-scroll">
          <table>
            <thead>
              <tr>
                <th>STUDENT</th>
                <th>STUDENT ID</th>
                <th>REGISTER STATUS</th>
                <th>SAVED AS</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              {students.map((s, i) => {
                const saved = register.find((r) => r.studentId === s.id);
                return (
                  <tr key={s.id}>
                    <td>
                      <div className="student-cell">
                        <div className={`avatar ${colorForIndex(i)}`}>{initialsOf(`${s.firstName} ${s.lastName}`)}</div>
                        <div>
                          <b>
                            {s.firstName} {s.lastName}
                          </b>
                          <span>
                            {s.grade} · {s.className}
                          </span>
                        </div>
                      </div>
                    </td>
                    <td className="id-cell">{s.studentNumber}</td>
                    <td>
                      <select
                        className="status-select"
                        value={draft[s.id] ?? ''}
                        onChange={(e) => setStatus(s.id, e.target.value)}
                        disabled={!canMark}
                        aria-label={`Attendance for ${s.firstName} ${s.lastName}`}
                      >
                        <option value="">Not marked</option>
                        {ATTENDANCE_STATUSES.map((status) => (
                          <option key={status} value={status}>
                            {titleCase(status)}
                          </option>
                        ))}
                      </select>
                    </td>
                    <td>{saved ? <StatusBadge status={titleCase(saved.status)} /> : <span className="id-cell">—</span>}</td>
                    <td />
                  </tr>
                );
              })}
            </tbody>
          </table>
          {students.length === 0 && <EmptyState title="No students enrolled" hint="Add students first, then take attendance." />}
        </div>
        <div className="table-footer">
          <span>
            <b>{register.length}</b> saved entries · <b>{Object.keys(draft).length}</b> marked in draft
          </span>
        </div>
      </section>
      <div className="module-hint">
        <ClipboardCheck size={17} />
        <span>
          <b>Attendance tip</b> &nbsp;Registers are submitted per day; class teachers finalize before 9:00 AM. Corrections
          for past dates are allowed — future dates are not.
        </span>
      </div>
    </>
  );
}
