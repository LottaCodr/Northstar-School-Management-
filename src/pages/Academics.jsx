import { useState } from 'react';
import { Plus, BookOpen } from 'lucide-react';
import Modal from '../components/Modal';
import { useResource } from '../lib/useResource';
import { mockClasses, mockSubjects, mockYears } from '../lib/mock';
import { apiFetch } from '../lib/api';
import { formatDate } from '../lib/format';

export default function Academics({ notify, user }) {
  const [tab, setTab] = useState('Classes');
  const { data: classes, setData: setClasses } = useResource('/api/v1/academics/classes', mockClasses);
  const { data: subjects, setData: setSubjects } = useResource('/api/v1/academics/subjects', mockSubjects);
  const { data: years, setData: setYears } = useResource('/api/v1/academics/years', mockYears);
  const [modal, setModal] = useState(null); // 'class' | 'subject' | 'year'
  const isAdmin = user?.role === 'ADMIN';

  const save = (setter, localRow) => (saved) => setter((rows) => [saved ?? localRow, ...rows]);

  const onAddClass = async (e) => {
    e.preventDefault();
    const data = new FormData(e.currentTarget);
    const body = { name: data.get('name').trim(), gradeLevel: data.get('gradeLevel'), classTeacherId: null };
    try {
      save(setClasses, { id: `local-${Date.now()}`, ...body })(await apiFetch('/api/v1/academics/classes', { method: 'POST', body }));
      notify(`Class ${body.name} created`);
    } catch (err) {
      if (err.network) {
        setClasses((rows) => [{ id: `local-${Date.now()}`, ...body }, ...rows]);
        notify('Class added (demo mode)');
      } else notify(err.status === 403 ? 'Only administrators can change academics' : err.message);
    }
    setModal(null);
  };

  const onAddSubject = async (e) => {
    e.preventDefault();
    const data = new FormData(e.currentTarget);
    const body = { code: data.get('code').trim().toUpperCase(), title: data.get('title').trim() };
    try {
      save(setSubjects, { id: `local-${Date.now()}`, ...body })(await apiFetch('/api/v1/academics/subjects', { method: 'POST', body }));
      notify(`Subject ${body.code} created`);
    } catch (err) {
      if (err.network) {
        setSubjects((rows) => [{ id: `local-${Date.now()}`, ...body }, ...rows]);
        notify('Subject added (demo mode)');
      } else notify(err.status === 403 ? 'Only administrators can change academics' : err.message);
    }
    setModal(null);
  };

  const onAddYear = async (e) => {
    e.preventDefault();
    const data = new FormData(e.currentTarget);
    const body = { name: data.get('name').trim(), startDate: data.get('startDate'), endDate: data.get('endDate'), current: data.get('current') === 'on' };
    try {
      save(setYears, { id: `local-${Date.now()}`, ...body })(await apiFetch('/api/v1/academics/years', { method: 'POST', body }));
      notify(`Academic year ${body.name} created`);
    } catch (err) {
      if (err.network) {
        setYears((rows) => [{ id: `local-${Date.now()}`, ...body }, ...rows]);
        notify('Academic year added (demo mode)');
      } else notify(err.status === 403 ? 'Only administrators can change academics' : err.message);
    }
    setModal(null);
  };

  return (
    <>
      <div className="welcome-row">
        <div>
          <div className="eyebrow">WORKSPACE</div>
          <h1>Academics</h1>
          <p className="welcome-sub">Classes, subjects, and academic years — the structure enrolment builds on.</p>
        </div>
        <button className="primary-btn" onClick={() => setModal(tab === 'Classes' ? 'class' : tab === 'Subjects' ? 'subject' : 'year')}>
          <Plus size={17} /> Add {tab === 'Classes' ? 'class' : tab === 'Subjects' ? 'subject' : 'year'}
        </button>
      </div>

      <div className="module-kpis">
        <div className="mini-stat">
          <span>Classes</span>
          <b>{classes.length}</b>
          <small>Active class groups</small>
        </div>
        <div className="mini-stat">
          <span>Subjects</span>
          <b>{subjects.length}</b>
          <small>In the catalogue</small>
        </div>
        <div className="mini-stat">
          <span>Current year</span>
          <b>{years.find((y) => y.current)?.name ?? '—'}</b>
          <small>Academic calendar</small>
        </div>
      </div>

      <section className="panel module-panel">
        <div className="directory-heading">
          <div>
            <h2>{tab}</h2>
            <p>{isAdmin ? 'Managed by administrators' : 'Read-only for your role'}</p>
          </div>
          <div className="directory-tools">
            <div className="segmented">
              {['Classes', 'Subjects', 'Years'].map((t) => (
                <button key={t} className={tab === t ? 'selected' : ''} onClick={() => setTab(t)}>
                  {t}
                </button>
              ))}
            </div>
          </div>
        </div>
        <div className="table-scroll">
          {tab === 'Classes' && (
            <table>
              <thead>
                <tr>
                  <th>CLASS</th>
                  <th>GRADE LEVEL</th>
                  <th>HOMEROOM TEACHER</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {classes.map((c) => (
                  <tr key={c.id}>
                    <td>
                      <b style={{ fontSize: 10, color: '#37433d' }}>{c.name}</b>
                    </td>
                    <td className="id-cell">{c.gradeLevel}</td>
                    <td className="id-cell">{c.classTeacherId ? 'Assigned' : 'Not assigned'}</td>
                    <td />
                  </tr>
                ))}
              </tbody>
            </table>
          )}
          {tab === 'Subjects' && (
            <table>
              <thead>
                <tr>
                  <th>CODE</th>
                  <th>SUBJECT</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {subjects.map((s) => (
                  <tr key={s.id}>
                    <td className="id-cell">{s.code}</td>
                    <td>
                      <b style={{ fontSize: 10, color: '#37433d' }}>{s.title}</b>
                    </td>
                    <td />
                  </tr>
                ))}
              </tbody>
            </table>
          )}
          {tab === 'Years' && (
            <table>
              <thead>
                <tr>
                  <th>YEAR</th>
                  <th>STARTS</th>
                  <th>ENDS</th>
                  <th>STATUS</th>
                </tr>
              </thead>
              <tbody>
                {years.map((y) => (
                  <tr key={y.id}>
                    <td>
                      <b style={{ fontSize: 10, color: '#37433d' }}>{y.name}</b>
                    </td>
                    <td className="id-cell">{formatDate(y.startDate)}</td>
                    <td className="id-cell">{formatDate(y.endDate)}</td>
                    <td>
                      <span className={`status-badge ${y.current ? 'published' : 'completed'}`}>
                        <i />
                        {y.current ? 'Current' : 'Archived'}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
        <div className="table-footer">
          <span>
            Showing <b>{tab === 'Classes' ? classes.length : tab === 'Subjects' ? subjects.length : years.length}</b> records
          </span>
        </div>
      </section>

      {modal === 'class' && (
        <Modal icon={BookOpen} title="Add a class" subtitle="A class group within a grade." submitLabel="Create class" onClose={() => setModal(null)} onSubmit={onAddClass}>
          <label>
            Class name
            <input name="name" placeholder="8B · Gold" required autoFocus />
          </label>
          <label>
            Grade level
            <select name="gradeLevel">
              {['Grade 5', 'Grade 6', 'Grade 7', 'Grade 8', 'Grade 9', 'Grade 10'].map((g) => (
                <option key={g}>{g}</option>
              ))}
            </select>
          </label>
        </Modal>
      )}
      {modal === 'subject' && (
        <Modal icon={BookOpen} title="Add a subject" subtitle="A subject in the teaching catalogue." submitLabel="Create subject" onClose={() => setModal(null)} onSubmit={onAddSubject}>
          <label>
            Code
            <input name="code" placeholder="HIST" maxLength={16} required autoFocus />
          </label>
          <label>
            Title
            <input name="title" placeholder="History" required />
          </label>
        </Modal>
      )}
      {modal === 'year' && (
        <Modal icon={BookOpen} title="Add an academic year" subtitle="Only one year can be current." submitLabel="Create year" onClose={() => setModal(null)} onSubmit={onAddYear}>
          <label>
            Name
            <input name="name" placeholder="2027–28" required autoFocus />
          </label>
          <div className="form-row">
            <label>
              Starts
              <input name="startDate" type="date" required />
            </label>
            <label>
              Ends
              <input name="endDate" type="date" required />
            </label>
          </div>
          <label style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <input type="checkbox" name="current" style={{ width: 'auto', height: 'auto', margin: 0 }} /> Mark as the current year
          </label>
        </Modal>
      )}
    </>
  );
}
