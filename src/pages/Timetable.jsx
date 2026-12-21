import { useMemo, useState } from 'react';
import { CalendarRange, Plus, Trash2 } from 'lucide-react';
import Modal from '../components/Modal';
import EmptyState from '../components/EmptyState';
import { useResource } from '../lib/useResource';
import { mockClasses, mockStaff, mockSubjects, mockTimetable } from '../lib/mock';
import { apiFetch } from '../lib/api';

const DAYS = [
  { n: 1, label: 'Monday' },
  { n: 2, label: 'Tuesday' },
  { n: 3, label: 'Wednesday' },
  { n: 4, label: 'Thursday' },
  { n: 5, label: 'Friday' },
  { n: 6, label: 'Saturday' },
  { n: 7, label: 'Sunday' },
];

export default function Timetable({ notify, user }) {
  const { data: classes } = useResource('/api/v1/academics/classes', mockClasses);
  const { data: subjects } = useResource('/api/v1/academics/subjects', mockSubjects);
  const { data: staff } = useResource('/api/v1/staff', mockStaff);
  const [classId, setClassId] = useState(null);
  const [showAdd, setShowAdd] = useState(false);
  const isAdmin = user?.role === 'ADMIN';

  const effectiveClassId = classId ?? classes[0]?.id ?? null;
  const { data: entries, setData: setEntries, refresh } = useResource(
    effectiveClassId ? `/api/v1/timetable?classId=${effectiveClassId}` : null,
    mockTimetable
  );

  const subjectTitle = useMemo(() => {
    const map = new Map(subjects.map((s) => [s.id, s.title]));
    return (id) => map.get(id) ?? '—';
  }, [subjects]);
  const teacherName = useMemo(() => {
    const map = new Map(staff.map((s) => [s.id, `${s.firstName} ${s.lastName}`]));
    return (id) => (id ? map.get(id) ?? '—' : '—');
  }, [staff]);

  const byDay = useMemo(() => {
    const grouped = new Map(DAYS.map((d) => [d.n, []]));
    entries.forEach((e) => {
      if (grouped.has(e.dayOfWeek)) grouped.get(e.dayOfWeek).push(e);
    });
    grouped.forEach((list) => list.sort((a, b) => String(a.startTime).localeCompare(String(b.startTime))));
    return grouped;
  }, [entries]);

  const onAdd = async (e) => {
    e.preventDefault();
    const data = new FormData(e.currentTarget);
    const body = {
      classId: effectiveClassId,
      subjectId: data.get('subjectId'),
      teacherId: data.get('teacherId') || null,
      dayOfWeek: Number(data.get('dayOfWeek')),
      startTime: data.get('startTime'),
      endTime: data.get('endTime'),
      room: data.get('room') || null,
    };
    try {
      await apiFetch('/api/v1/timetable', { method: 'POST', body });
      await refresh();
      notify('Period added to the timetable');
    } catch (err) {
      if (err.network) {
        setEntries((rows) => [...rows, { id: `local-${Date.now()}`, ...body }]);
        notify('Period added (demo mode)');
      } else {
        notify(err.status === 409 ? err.message : err.status === 403 ? 'Only administrators can edit the timetable' : err.message);
      }
    }
    setShowAdd(false);
  };

  const onDelete = async (entry) => {
    try {
      await apiFetch(`/api/v1/timetable/${entry.id}`, { method: 'DELETE' });
      notify('Period removed');
    } catch (err) {
      if (!err.network) {
        notify(err.status === 403 ? 'Only administrators can edit the timetable' : err.message);
        return;
      }
      notify('Removed locally (demo mode)');
    }
    setEntries((rows) => rows.filter((r) => r.id !== entry.id));
  };

  return (
    <>
      <div className="welcome-row">
        <div>
          <div className="eyebrow">WORKSPACE</div>
          <h1>Timetable</h1>
          <p className="welcome-sub">Weekly class schedule — conflicts for classes and teachers are blocked automatically.</p>
        </div>
        <button className="primary-btn" onClick={() => setShowAdd(true)} disabled={!isAdmin || !effectiveClassId} title={isAdmin ? '' : 'Admin only'}>
          <Plus size={17} /> Add period
        </button>
      </div>

      <section className="panel module-panel">
        <div className="directory-heading">
          <div>
            <h2>Weekly schedule</h2>
            <p>{entries.length} period{entries.length === 1 ? '' : 's'} scheduled</p>
          </div>
          <div className="directory-tools">
            <select className="filter-select" value={effectiveClassId ?? ''} onChange={(e) => setClassId(e.target.value)} aria-label="Class">
              {classes.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name} ({c.gradeLevel})
                </option>
              ))}
            </select>
          </div>
        </div>
        {entries.length === 0 ? (
          <EmptyState icon={CalendarRange} title="No periods yet" hint="Add the first period for this class." />
        ) : (
          <div className="timetable-grid">
            {DAYS.map((day) => (
              <div className="timetable-day" key={day.n}>
                <div className="timetable-day-head">{day.label}</div>
                {(byDay.get(day.n) ?? []).map((entry) => (
                  <div className="timetable-slot" key={entry.id}>
                    <b>{subjectTitle(entry.subjectId)}</b>
                    <span>
                      {String(entry.startTime).slice(0, 5)}–{String(entry.endTime).slice(0, 5)}
                      {entry.room ? ` · ${entry.room}` : ''}
                    </span>
                    <span className="timetable-teacher">{teacherName(entry.teacherId)}</span>
                    {isAdmin && (
                      <button className="row-menu timetable-delete" aria-label="Remove period" onClick={() => onDelete(entry)}>
                        <Trash2 size={13} />
                      </button>
                    )}
                  </div>
                ))}
                {(byDay.get(day.n) ?? []).length === 0 && <div className="timetable-empty">—</div>}
              </div>
            ))}
          </div>
        )}
        <div className="table-footer">
          <span>
            Class <b>{classes.find((c) => c.id === effectiveClassId)?.name ?? '—'}</b>
          </span>
        </div>
      </section>

      {showAdd && (
        <Modal icon={CalendarRange} title="Add a period" subtitle="A weekly slot on the class timetable." submitLabel="Add period" onClose={() => setShowAdd(false)} onSubmit={onAdd}>
          <div className="form-row">
            <label>
              Subject
              <select name="subjectId">
                {subjects.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.title}
                  </option>
                ))}
              </select>
            </label>
            <label>
              Day
              <select name="dayOfWeek">
                {DAYS.map((d) => (
                  <option key={d.n} value={d.n}>
                    {d.label}
                  </option>
                ))}
              </select>
            </label>
          </div>
          <div className="form-row">
            <label>
              Starts
              <input name="startTime" type="time" defaultValue="08:00" required />
            </label>
            <label>
              Ends
              <input name="endTime" type="time" defaultValue="09:00" required />
            </label>
          </div>
          <div className="form-row">
            <label>
              Teacher (optional)
              <select name="teacherId" defaultValue="">
                <option value="">— Unassigned —</option>
                {staff.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.firstName} {s.lastName}
                  </option>
                ))}
              </select>
            </label>
            <label>
              Room
              <input name="room" placeholder="Room 4" />
            </label>
          </div>
        </Modal>
      )}
    </>
  );
}
