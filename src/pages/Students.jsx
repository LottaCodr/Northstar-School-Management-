import { useMemo, useState } from 'react';
import { Download, FileJson, Pencil, Plus, ShieldCheck, ShieldOff, Trash2 } from 'lucide-react';
import Modal from '../components/Modal';
import AddStudentModal from '../components/AddStudentModal';
import EmptyState from '../components/EmptyState';
import { useResource } from '../lib/useResource';
import { mapStudent, mockStudents } from '../lib/mock';
import { downloadCsv, toCsv } from '../lib/format';
import { apiFetch } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import {
  buildStudentPayload, createLocalStudent, createStudent, deleteStudent, studentErrorMessage, updateStudent,
} from '../lib/studentActions';

function EditStudentModal({ student, onClose, onSubmit }) {
  const submit = (e) => {
    e.preventDefault();
    const data = new FormData(e.currentTarget);
    onSubmit({
      firstName: data.get('firstName').trim(),
      lastName: data.get('lastName').trim(),
      email: data.get('email').trim(),
      grade: data.get('grade'),
      className: data.get('className'),
      status: data.get('status'),
      dateOfBirth: data.get('dob') || null,
    });
  };
  return (
    <Modal icon={Pencil} title={`Edit ${student.name}`} subtitle={`Student ID ${student.studentNumber}`} submitLabel="Save changes" onClose={onClose} onSubmit={submit}>
      <div className="form-row">
        <label>
          First name
          <input name="firstName" defaultValue={student.firstName} required />
        </label>
        <label>
          Last name
          <input name="lastName" defaultValue={student.lastName} required />
        </label>
      </div>
      <label>
        Email address
        <input name="email" type="email" defaultValue={student.email} required />
      </label>
      <div className="form-row">
        <label>
          Grade
          <input name="grade" defaultValue={student.grade} required />
        </label>
        <label>
          Class
          <input name="className" defaultValue={student.className} required />
        </label>
      </div>
      <label>
        Date of birth <span className="label-hint">optional — powers the birthday automation</span>
        <input name="dob" type="date" defaultValue={student.dateOfBirth ?? ''} />
      </label>
      <label>
        Status
        <select name="status" defaultValue={student.status}>
          <option value="ACTIVE">Active</option>
          <option value="INACTIVE">Inactive</option>
          <option value="GRADUATED">Graduated</option>
        </select>
      </label>
    </Modal>
  );
}

export default function Students({ query, notify }) {
  const { data: students, setData: setStudents, demo, loading, error } = useResource(
    '/api/v1/students?page=0&size=100',
    mockStudents,
    { map: (d) => (d.content ?? d).map((s, i) => mapStudent(s, i)) }
  );
  const [filter, setFilter] = useState('All students');
  const [showAdd, setShowAdd] = useState(false);
  const [editing, setEditing] = useState(null);
  const [deleting, setDeleting] = useState(null);
  const [erasing, setErasing] = useState(null);
  const { user } = useAuth();
  const isAdmin = user?.role === 'ADMIN';

  const exportStudentData = async (student) => {
    try {
      const bundle = await apiFetch(`/api/v1/students/${student.id}/export`);
      const blob = new Blob([JSON.stringify(bundle, null, 2)], { type: 'application/json' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `northstar-data-export-${student.studentNumber}.json`;
      a.click();
      URL.revokeObjectURL(url);
      notify(`GDPR export downloaded for ${student.name}`);
    } catch (e) {
      notify(e.network ? 'Demo mode — connect the API to export' : e.message);
    }
  };

  const onErase = async () => {
    const target = erasing;
    try {
      await apiFetch(`/api/v1/students/${target.id}/erase`, { method: 'POST' });
      setStudents((rows) =>
        rows.map((s) =>
          s.id === target.id
            ? mapStudent({ ...s, firstName: 'Erased', lastName: 'Student', email: '', status: 'INACTIVE', erasedAt: new Date().toISOString() }, 0)
            : s
        )
      );
      notify(`${target.name}'s personal data has been anonymized`);
    } catch (e) {
      notify(e.network ? 'Demo mode — connect the API to erase records' : e.status === 403 ? 'Only administrators can erase records' : e.message);
    }
    setErasing(null);
  };

  const visible = useMemo(
    () =>
      students.filter(
        (s) =>
          (s.name.toLowerCase().includes(query.toLowerCase()) ||
            s.studentNumber.toLowerCase().includes(query.toLowerCase()) ||
            s.grade.toLowerCase().includes(query.toLowerCase())) &&
          (filter === 'All students' || s.statusLabel === filter)
      ),
    [students, query, filter]
  );

  const onAdd = async (values) => {
    const payload = buildStudentPayload(values, students.length);
    try {
      const row = await createStudent(payload);
      setStudents((rows) => [row, ...rows]);
      notify(`${values.name} added to the student directory`);
    } catch (e) {
      if (e.network) {
        setStudents((rows) => [createLocalStudent(payload), ...rows]);
        notify(`${values.name} added (demo mode)`);
      } else {
        notify(studentErrorMessage(e));
      }
    }
    setShowAdd(false);
  };

  const onEdit = async (values) => {
    try {
      const row = await updateStudent(editing.id, values);
      setStudents((rows) => rows.map((s) => (s.id === editing.id ? row : s)));
      notify(`${row.name} updated`);
    } catch (e) {
      if (e.network) {
        setStudents((rows) =>
          rows.map((s) => (s.id === editing.id ? mapStudent({ ...s, ...values }, 0) : s))
        );
        notify('Updated locally (demo mode)');
      } else {
        notify(studentErrorMessage(e));
      }
    }
    setEditing(null);
  };

  const onDelete = async () => {
    const target = deleting;
    try {
      await deleteStudent(target.id);
      notify(`${target.name} removed`);
    } catch (e) {
      if (!e.network) {
        notify(studentErrorMessage(e));
        setDeleting(null);
        return;
      }
      notify('Removed locally (demo mode)');
    }
    setStudents((rows) => rows.filter((s) => s.id !== target.id));
    setDeleting(null);
  };

  const exportCsv = () => {
    const csv = toCsv(
      ['Student ID', 'First name', 'Last name', 'Grade', 'Class', 'Email', 'Status'],
      visible.map((s) => [s.studentNumber, s.firstName, s.lastName, s.grade, s.className, s.email, s.statusLabel])
    );
    downloadCsv('northstar-students.csv', csv);
    notify('Student list exported as CSV');
  };

  return (
    <>
      <div className="welcome-row">
        <div>
          <div className="eyebrow">PEOPLE & ENROLMENT</div>
          <h1>Students</h1>
          <p className="welcome-sub">Manage enrolment, records, and student wellbeing.</p>
        </div>
        <button className="primary-btn" onClick={() => setShowAdd(true)}>
          <Plus size={17} /> Add student
        </button>
      </div>

      <div className="student-kpis">
        <div className="mini-stat">
          <span>Total enrolled</span>
          <b>{students.length.toLocaleString()}</b>
          <small>{demo ? 'Sample data' : 'Across all grades'}</small>
        </div>
        <div className="mini-stat">
          <span>Active students</span>
          <b>{students.filter((s) => s.status === 'ACTIVE').length}</b>
          <small>Currently enrolled</small>
        </div>
        <div className="mini-stat">
          <span>Inactive / graduated</span>
          <b>{students.filter((s) => s.status !== 'ACTIVE').length}</b>
          <small>Former records retained</small>
        </div>
        <div className="mini-stat mini-stat-note">
          <div className="mini-note-icon">
            <ShieldCheck size={17} />
          </div>
          <div>
            <b>Student directory</b>
            <small>Records visible to authorized staff only</small>
          </div>
        </div>
      </div>

      <section className="panel directory-panel">
        <div className="directory-heading">
          <div>
            <h2>
              All students <span className="count-pill">{visible.length}</span>
            </h2>
            <p>{error ? `API error: ${error.message}` : 'View and manage your student directory'}</p>
          </div>
          <div className="directory-tools">
            <select className="filter-select" value={filter} onChange={(e) => setFilter(e.target.value)} aria-label="Filter by status">
              <option>All students</option>
              <option>Active</option>
              <option>Inactive</option>
              <option>Graduated</option>
            </select>
            <button className="outline-btn" onClick={exportCsv}>
              <Download size={15} /> Export
            </button>
          </div>
        </div>
        <div className="table-scroll">
          <table>
            <thead>
              <tr>
                <th>STUDENT</th>
                <th>STUDENT ID</th>
                <th>GRADE & CLASS</th>
                <th>STATUS</th>
                <th>ACTIONS</th>
              </tr>
            </thead>
            <tbody>
              {visible.map((s) => (
                <tr key={s.id}>
                  <td>
                    <div className="student-cell">
                      <div className={`avatar ${s.color}`}>{s.initials}</div>
                      <div>
                        <b>{s.name}</b>
                        <span>{s.email}</span>
                      </div>
                    </div>
                  </td>
                  <td className="id-cell">{s.studentNumber}</td>
                  <td>
                    <div className="grade-cell">
                      <b>{s.grade}</b>
                      <span>{s.className}</span>
                    </div>
                  </td>
                  <td>
                    <span className={`active-status ${s.status === 'ACTIVE' ? 'is-active' : 'is-inactive'}`}>
                      <i />
                      {s.statusLabel}
                    </span>
                  </td>
                  <td>
                    <div className="row-actions">
                      {isAdmin && !s.erasedAt && (
                        <button className="row-menu" aria-label={`Export data for ${s.name}`} title="GDPR data export" onClick={() => exportStudentData(s)}>
                          <FileJson size={15} />
                        </button>
                      )}
                      <button className="row-menu" aria-label={`Edit ${s.name}`} onClick={() => setEditing(s)}>
                        <Pencil size={15} />
                      </button>
                      <button className="row-menu" aria-label={`Delete ${s.name}`} onClick={() => setDeleting(s)}>
                        <Trash2 size={15} />
                      </button>
                      {isAdmin && !s.erasedAt && (
                        <button className="row-menu" aria-label={`Erase personal data for ${s.name}`} title="GDPR erasure (anonymize)" onClick={() => setErasing(s)}>
                          <ShieldOff size={15} />
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          {!loading && visible.length === 0 && <EmptyState title="No students found" hint="Try a different name, ID, or filter." />}
        </div>
        <div className="table-footer">
          <span>
            Showing <b>{visible.length}</b> of <b>{students.length}</b> students
          </span>
        </div>
      </section>
      <div className="directory-footnote">
        <ShieldCheck size={15} /> Student records are private and visible only to authorized staff. All changes are
        audit-logged.
      </div>

      {showAdd && <AddStudentModal onClose={() => setShowAdd(false)} onSubmit={onAdd} />}
      {editing && <EditStudentModal student={editing} onClose={() => setEditing(null)} onSubmit={onEdit} />}
      {erasing && (
        <Modal
          icon={ShieldOff}
          title={`Erase ${erasing.name}'s personal data?`}
          subtitle="GDPR right to erasure: name, email, and portal login are anonymized. Financial and attendance history is retained (anonymized) as required by law."
          submitLabel="Erase personal data"
          onClose={() => setErasing(null)}
          onSubmit={(e) => {
            e.preventDefault();
            onErase();
          }}
        >
          <p className="modal-note">
            Student ID {erasing.studentNumber} · this action is audit-logged and cannot be undone.
          </p>
        </Modal>
      )}
      {deleting && (
        <Modal
          icon={Trash2}
          title={`Delete ${deleting.name}?`}
          subtitle="This removes the student record. Attendance and finance history is kept for audit."
          submitLabel="Delete student"
          onClose={() => setDeleting(null)}
          onSubmit={(e) => {
            e.preventDefault();
            onDelete();
          }}
        >
          <p className="modal-note">
            Student ID {deleting.studentNumber} · {deleting.grade} · {deleting.className}
          </p>
        </Modal>
      )}
    </>
  );
}
