import { useMemo, useState } from 'react';
import { Plus, Search, Trash2, UserRound } from 'lucide-react';
import Modal from '../components/Modal';
import EmptyState from '../components/EmptyState';
import StatusBadge from '../components/StatusBadge';
import { useResource } from '../lib/useResource';
import { mockStaff } from '../lib/mock';
import { apiFetch } from '../lib/api';
import { initialsOf, colorForIndex, titleCase } from '../lib/format';

function AddStaffModal({ onClose, onSubmit }) {
  const submit = (e) => {
    e.preventDefault();
    const data = new FormData(e.currentTarget);
    onSubmit({
      staffNumber: data.get('staffNumber').trim(),
      firstName: data.get('firstName').trim(),
      lastName: data.get('lastName').trim(),
      email: data.get('email').trim(),
      title: data.get('title').trim(),
      department: data.get('department').trim(),
      hiredOn: data.get('hiredOn') || null,
      dateOfBirth: data.get('dob') || null,
    });
  };
  return (
    <Modal icon={UserRound} title="Add a staff member" subtitle="Teaching and administrative team records." submitLabel="Add staff member" onClose={onClose} onSubmit={submit}>
      <div className="form-row">
        <label>
          First name
          <input name="firstName" required autoFocus />
        </label>
        <label>
          Last name
          <input name="lastName" required />
        </label>
      </div>
      <div className="form-row">
        <label>
          Staff number
          <input name="staffNumber" placeholder="ST-014" required />
        </label>
        <label>
          Hired on
          <input name="hiredOn" type="date" />
        </label>
      </div>
      <label>
        Date of birth <span className="label-hint">optional — powers the birthday automation</span>
        <input name="dob" type="date" />
      </label>
      <label>
        Email address
        <input name="email" type="email" placeholder="staff@northstar.edu" required />
      </label>
      <div className="form-row">
        <label>
          Title
          <input name="title" placeholder="Mathematics Teacher" required />
        </label>
        <label>
          Department
          <input name="department" placeholder="Mathematics" />
        </label>
      </div>
    </Modal>
  );
}

export default function Staff({ query, notify, user }) {
  const { data: staff, setData: setStaff, demo } = useResource('/api/v1/staff', mockStaff);
  const [showAdd, setShowAdd] = useState(false);
  const isAdmin = user?.role === 'ADMIN';

  const visible = useMemo(
    () =>
      staff.filter(
        (s) =>
          `${s.firstName} ${s.lastName}`.toLowerCase().includes(query.toLowerCase()) ||
          s.staffNumber.toLowerCase().includes(query.toLowerCase()) ||
          (s.department ?? '').toLowerCase().includes(query.toLowerCase())
      ),
    [staff, query]
  );

  const onAdd = async (values) => {
    try {
      const saved = await apiFetch('/api/v1/staff', { method: 'POST', body: values });
      setStaff((rows) => [saved, ...rows]);
      notify(`${values.firstName} ${values.lastName} added to staff`);
    } catch (e) {
      if (e.network) {
        setStaff((rows) => [{ id: `local-${Date.now()}`, status: 'ACTIVE', ...values }, ...rows]);
        notify('Staff member added (demo mode)');
      } else {
        notify(e.status === 403 ? 'Only administrators can manage staff' : e.message);
      }
    }
    setShowAdd(false);
  };

  const onDelete = async (member) => {
    try {
      await apiFetch(`/api/v1/staff/${member.id}`, { method: 'DELETE' });
      notify('Staff record removed');
    } catch (e) {
      if (!e.network) {
        notify(e.status === 403 ? 'Only administrators can manage staff' : e.message);
        return;
      }
      notify('Removed locally (demo mode)');
    }
    setStaff((rows) => rows.filter((s) => s.id !== member.id));
  };

  return (
    <>
      <div className="welcome-row">
        <div>
          <div className="eyebrow">WORKSPACE</div>
          <h1>Staff</h1>
          <p className="welcome-sub">Manage your teaching and administrative team.</p>
        </div>
        <button className="primary-btn" onClick={() => setShowAdd(true)}>
          <Plus size={17} /> Add staff member
        </button>
      </div>

      <div className="module-kpis">
        <div className="mini-stat">
          <span>Total staff</span>
          <b>{staff.length}</b>
          <small>{demo ? 'Sample data' : 'All roles'}</small>
        </div>
        <div className="mini-stat">
          <span>Active</span>
          <b>{staff.filter((s) => s.status === 'ACTIVE').length}</b>
          <small>Currently working</small>
        </div>
        <div className="mini-stat">
          <span>On leave</span>
          <b>{staff.filter((s) => s.status === 'ON_LEAVE').length}</b>
          <small>Today</small>
        </div>
      </div>

      <section className="panel module-panel">
        <div className="directory-heading">
          <div>
            <h2>Staff directory</h2>
            <p>Search with the top bar · changes are audit-logged</p>
          </div>
        </div>
        <div className="table-scroll">
          <table>
            <thead>
              <tr>
                <th>NAME</th>
                <th>STAFF ID</th>
                <th>ROLE & DEPARTMENT</th>
                <th>STATUS</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              {visible.map((s, i) => (
                <tr key={s.id}>
                  <td>
                    <div className="student-cell">
                      <div className={`avatar ${colorForIndex(i)}`}>{initialsOf(`${s.firstName} ${s.lastName}`)}</div>
                      <div>
                        <b>
                          {s.firstName} {s.lastName}
                        </b>
                        <span>{s.email}</span>
                      </div>
                    </div>
                  </td>
                  <td className="id-cell">{s.staffNumber}</td>
                  <td>
                    <div className="grade-cell">
                      <b>{s.title}</b>
                      <span>{s.department ?? '—'}</span>
                    </div>
                  </td>
                  <td>
                    <StatusBadge status={titleCase(s.status)} />
                  </td>
                  <td>
                    {isAdmin && (
                      <button className="row-menu" aria-label={`Remove ${s.firstName} ${s.lastName}`} onClick={() => onDelete(s)}>
                        <Trash2 size={15} />
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          {visible.length === 0 && <EmptyState title="No staff found" hint="Try a different search." icon={Search} />}
        </div>
        <div className="table-footer">
          <span>
            Showing <b>{visible.length}</b> staff members
          </span>
        </div>
      </section>

      {showAdd && <AddStaffModal onClose={() => setShowAdd(false)} onSubmit={onAdd} />}
    </>
  );
}
