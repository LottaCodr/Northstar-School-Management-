import { useState } from 'react';
import { Bell, CalendarDays, ChevronRight, Menu, Search } from 'lucide-react';
import { useResource } from '../lib/useResource';
import { mockAnnouncements } from '../lib/mock';
import { formatDate, initialsOf } from '../lib/format';

export default function Topbar({ title, query, onQuery, onOpenMobile, user }) {
  const [showNotifications, setShowNotifications] = useState(false);
  const { data: announcements } = useResource('/api/v1/announcements', mockAnnouncements);
  const published = announcements.filter((a) => a.status === 'PUBLISHED');
  const today = new Date().toLocaleDateString('en-GB', { day: 'numeric', month: 'short', year: 'numeric' });

  return (
    <header className="topbar">
      <div className="top-left">
        <button className="mobile-menu" aria-label="Open menu" onClick={onOpenMobile}>
          <Menu size={20} />
        </button>
        <div className="breadcrumb">
          School management <ChevronRight size={14} /> <b>{title}</b>
        </div>
      </div>
      <div className="top-actions">
        <div className="search-global">
          <Search size={16} />
          <input
            placeholder="Search students..."
            aria-label="Search students"
            value={query}
            onChange={(e) => onQuery(e.target.value)}
          />
          <kbd>⌘ K</kbd>
        </div>
        <div className="top-divider" />
        <button className="date-button" type="button">
          <CalendarDays size={16} />
          <span>{today}</span>
        </button>
        <div className="notification-wrap">
          <button
            className="icon-btn"
            aria-label="Notifications"
            onClick={() => setShowNotifications((v) => !v)}
          >
            <Bell size={18} />
            {published.length > 0 && <i className="notification-dot" />}
          </button>
          {showNotifications && (
            <div className="notification-pop">
              <b>{published.length ? `${published.length} announcement${published.length > 1 ? 's' : ''}` : "You're all caught up"}</b>
              {published.slice(0, 3).map((a) => (
                <p key={a.id}>
                  {a.title} · {formatDate(a.publishAt ?? a.createdAt)}
                </p>
              ))}
              {published.length === 0 && <p>New alerts will appear here.</p>}
            </div>
          )}
        </div>
        <div className="avatar top-avatar">{initialsOf(user?.displayName ?? 'U')}</div>
      </div>
    </header>
  );
}
