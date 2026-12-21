import { useState } from 'react';
import { Megaphone, Plus, Send } from 'lucide-react';
import Modal from '../components/Modal';
import EmptyState from '../components/EmptyState';
import StatusBadge from '../components/StatusBadge';
import { useResource } from '../lib/useResource';
import { mockAnnouncements } from '../lib/mock';
import { apiFetch } from '../lib/api';
import { formatDateTime, titleCase } from '../lib/format';

export default function Announcements({ notify, user }) {
  const { data: announcements, setData: setAnnouncements, demo } = useResource('/api/v1/announcements', mockAnnouncements);
  const [showCompose, setShowCompose] = useState(false);
  const isAdmin = user?.role === 'ADMIN' || user?.demo;

  const published = announcements.filter((a) => a.status === 'PUBLISHED');
  const drafts = announcements.filter((a) => a.status === 'DRAFT');

  const onCompose = async (e) => {
    e.preventDefault();
    const data = new FormData(e.currentTarget);
    const body = { title: data.get('title').trim(), body: data.get('body').trim(), audience: data.get('audience') };
    try {
      const saved = await apiFetch('/api/v1/announcements', { method: 'POST', body });
      setAnnouncements((rows) => [saved, ...rows]);
      notify(`Announcement "${saved.title}" drafted`);
    } catch (err) {
      if (err.network) {
        setAnnouncements((rows) => [{ id: `local-${Date.now()}`, status: 'DRAFT', publishAt: null, createdAt: new Date().toISOString(), ...body }, ...rows]);
        notify('Announcement drafted (demo mode)');
      } else notify(err.status === 403 ? 'Only administrators can post announcements' : err.message);
    }
    setShowCompose(false);
  };

  const onPublish = async (announcement) => {
    try {
      const saved = await apiFetch(`/api/v1/announcements/${announcement.id}/publish`, { method: 'POST' });
      setAnnouncements((rows) => rows.map((a) => (a.id === announcement.id ? saved : a)));
      notify(`"${announcement.title}" published`);
    } catch (err) {
      if (err.network) {
        setAnnouncements((rows) =>
          rows.map((a) => (a.id === announcement.id ? { ...a, status: 'PUBLISHED', publishAt: new Date().toISOString() } : a))
        );
        notify('Published (demo mode)');
      } else notify(err.status === 403 ? 'Only administrators can publish' : err.message);
    }
  };

  return (
    <>
      <div className="welcome-row">
        <div>
          <div className="eyebrow">SCHOOL OPERATIONS</div>
          <h1>Announcements</h1>
          <p className="welcome-sub">Share timely updates with your school community.</p>
        </div>
        <button className="primary-btn" onClick={() => setShowCompose(true)} disabled={!isAdmin} title={isAdmin ? '' : 'Admin only'}>
          <Plus size={17} /> New announcement
        </button>
      </div>

      <div className="module-kpis">
        <div className="mini-stat">
          <span>Published</span>
          <b>{published.length}</b>
          <small>{demo ? 'Sample data' : 'Live to audiences'}</small>
        </div>
        <div className="mini-stat">
          <span>Drafts</span>
          <b>{drafts.length}</b>
          <small>Not yet published</small>
        </div>
        <div className="mini-stat">
          <span>Total</span>
          <b>{announcements.length}</b>
          <small>All announcements</small>
        </div>
      </div>

      <section className="panel module-panel">
        <div className="directory-heading">
          <div>
            <h2>Announcements</h2>
            <p>Drafts can be published when ready</p>
          </div>
        </div>
        <div className="table-scroll">
          <table>
            <thead>
              <tr>
                <th>ANNOUNCEMENT</th>
                <th>AUDIENCE</th>
                <th>DATE</th>
                <th>STATUS</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              {announcements.map((a) => (
                <tr key={a.id}>
                  <td>
                    <div className="grade-cell">
                      <b>{a.title}</b>
                      <span style={{ whiteSpace: 'normal' }}>{a.body.length > 80 ? `${a.body.slice(0, 80)}…` : a.body}</span>
                    </div>
                  </td>
                  <td className="id-cell">{titleCase(a.audience)}</td>
                  <td className="id-cell">{formatDateTime(a.publishAt ?? a.createdAt)}</td>
                  <td>
                    <StatusBadge status={titleCase(a.status)} />
                  </td>
                  <td>
                    {a.status === 'DRAFT' && isAdmin && (
                      <button className="text-button" onClick={() => onPublish(a)}>
                        <Send size={13} /> Publish
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          {announcements.length === 0 && <EmptyState title="No announcements" hint="Compose the first school update." />}
        </div>
        <div className="table-footer">
          <span>
            Showing <b>{announcements.length}</b> announcements
          </span>
        </div>
      </section>

      {showCompose && (
        <Modal icon={Megaphone} title="New announcement" subtitle="Draft now, publish when ready." submitLabel="Save draft" onClose={() => setShowCompose(false)} onSubmit={onCompose}>
          <label>
            Title
            <input name="title" placeholder="Winter concert details" required autoFocus />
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
            Message
            <textarea name="body" placeholder="Write the announcement…" required />
          </label>
        </Modal>
      )}
    </>
  );
}
