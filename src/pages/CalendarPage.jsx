import { useState } from 'react';
import { CalendarDays, ChevronRight, Plus } from 'lucide-react';
import Modal from '../components/Modal';
import EmptyState from '../components/EmptyState';
import { useResource } from '../lib/useResource';
import { mockEvents } from '../lib/mock';
import { apiFetch } from '../lib/api';
import { formatDate } from '../lib/format';

export default function CalendarPage({ notify, user }) {
  const { data: events, setData: setEvents } = useResource('/api/v1/events', mockEvents);
  const [showAdd, setShowAdd] = useState(false);
  const isAdmin = user?.role === 'ADMIN';

  const sorted = [...events].sort((a, b) => new Date(a.startsAt) - new Date(b.startsAt));
  const upcoming = sorted.filter((e) => new Date(e.startsAt) >= new Date(Date.now() - 86400000));

  const onAdd = async (e) => {
    e.preventDefault();
    const data = new FormData(e.currentTarget);
    const date = data.get('date');
    const time = data.get('time') || '09:00';
    const body = {
      title: data.get('title').trim(),
      description: data.get('description').trim(),
      location: data.get('location').trim(),
      startsAt: new Date(`${date}T${time}:00`).toISOString(),
      endsAt: null,
      audience: data.get('audience'),
    };
    try {
      const saved = await apiFetch('/api/v1/events', { method: 'POST', body });
      setEvents((rows) => [saved, ...rows]);
      notify(`Event "${saved.title}" scheduled`);
    } catch (err) {
      if (err.network) {
        setEvents((rows) => [{ id: `local-${Date.now()}`, ...body }, ...rows]);
        notify('Event added (demo mode)');
      } else notify(err.status === 403 ? 'Only administrators can add events' : err.message);
    }
    setShowAdd(false);
  };

  return (
    <>
      <div className="welcome-row">
        <div>
          <div className="eyebrow">SCHOOL OPERATIONS</div>
          <h1>Calendar</h1>
          <p className="welcome-sub">Keep school activities and key dates in sync.</p>
        </div>
        <button className="primary-btn" onClick={() => setShowAdd(true)} disabled={!isAdmin && !user?.demo} title={isAdmin || user?.demo ? '' : 'Admin only'}>
          <Plus size={17} /> Add event
        </button>
      </div>

      <div className="module-kpis">
        <div className="mini-stat">
          <span>Coming up</span>
          <b>{upcoming.length}</b>
          <small>Scheduled events</small>
        </div>
        <div className="mini-stat">
          <span>All events</span>
          <b>{events.length}</b>
          <small>This academic year</small>
        </div>
        <div className="mini-stat">
          <span>Next event</span>
          <b className="event-feature">{upcoming[0] ? upcoming[0].title : '—'}</b>
          <small>{upcoming[0] ? formatDate(upcoming[0].startsAt) : 'Nothing scheduled'}</small>
        </div>
      </div>

      <section className="panel events-panel">
        <div className="panel-heading">
          <div>
            <h2>School calendar</h2>
            <p>Events are shared with staff and families</p>
          </div>
        </div>
        <div className="events-list">
          {sorted.map((ev, i) => {
            const d = new Date(ev.startsAt);
            return (
              <div className="event-row" key={ev.id}>
                <div className={`event-date ${['purple', 'green', 'orange'][i % 3]}`}>
                  <b>{d.getDate()}</b>
                  <span>{d.toLocaleDateString('en-GB', { month: 'short' }).toUpperCase()}</span>
                </div>
                <div className="event-info">
                  <b>{ev.title}</b>
                  <span>
                    {[ev.location, d.toLocaleTimeString('en-GB', { hour: '2-digit', minute: '2-digit' }), `Audience: ${ev.audience?.toLowerCase()}`]
                      .filter(Boolean)
                      .join(' · ')}
                  </span>
                  {ev.description && <span>{ev.description}</span>}
                </div>
                <ChevronRight size={16} />
              </div>
            );
          })}
          {events.length === 0 && <EmptyState title="No events scheduled" hint="Add the first school event." />}
        </div>
      </section>

      {showAdd && (
        <Modal icon={CalendarDays} title="Add event" subtitle="Schedule a school activity." submitLabel="Add event" onClose={() => setShowAdd(false)} onSubmit={onAdd}>
          <label>
            Title
            <input name="title" placeholder="Winter concert" required autoFocus />
          </label>
          <div className="form-row">
            <label>
              Date
              <input name="date" type="date" required />
            </label>
            <label>
              Time
              <input name="time" type="time" />
            </label>
          </div>
          <label>
            Location
            <input name="location" placeholder="Auditorium" />
          </label>
          <label>
            Audience
            <select name="audience">
              <option value="ALL">Everyone</option>
              <option value="STAFF">Staff only</option>
              <option value="PARENTS">Parents</option>
              <option value="STUDENTS">Students</option>
            </select>
          </label>
          <label>
            Description
            <textarea name="description" placeholder="Details for attendees" />
          </label>
        </Modal>
      )}
    </>
  );
}
