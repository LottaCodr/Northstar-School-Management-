import {
  LayoutDashboard, Users, UserRound, BookOpen, ClipboardCheck, WalletCards,
  CalendarDays, Megaphone, Settings, ChevronDown, ChevronRight, CircleHelp, LogOut, X,
  CalendarRange, HeartHandshake,
} from 'lucide-react';
import { initialsOf } from '../lib/format';

const STAFF_GROUPS = [
  {
    label: 'Workspace',
    links: [
      ['overview', 'Overview', LayoutDashboard],
      ['students', 'Students', Users],
      ['staff', 'Staff', UserRound],
      ['academics', 'Academics', BookOpen],
      ['timetable', 'Timetable', CalendarRange],
    ],
  },
  {
    label: 'School operations',
    links: [
      ['attendance', 'Attendance', ClipboardCheck],
      ['finance', 'Fees & finance', WalletCards],
      ['calendar', 'Calendar', CalendarDays],
      ['announcements', 'Announcements', Megaphone],
    ],
  },
  { label: 'More', links: [['settings', 'Settings', Settings]] },
];

const PORTAL_GROUPS = [
  {
    label: 'Family portal',
    links: [['portal', 'My students', HeartHandshake]],
  },
  { label: 'More', links: [['settings', 'Settings', Settings]] },
];

export default function Sidebar({ route, navigate, user, onLogout, mobileOpen, onCloseMobile }) {
  const isPortalRole = user && ['PARENT', 'STUDENT'].includes(user.role) && !user.demo;
  const groups = isPortalRole ? PORTAL_GROUPS : STAFF_GROUPS;

  return (
    <aside className={`sidebar ${mobileOpen ? 'sidebar-open' : ''}`}>
      <div className="brand">
        <div className="brand-mark">
          <span />
          <span />
          <span />
        </div>
        <div>
          <strong>northstar</strong>
          <small>LEARNING ACADEMY</small>
        </div>
        <button className="mobile-close" aria-label="Close menu" onClick={onCloseMobile}>
          <X size={18} />
        </button>
      </div>
      <div className="school-switch">
        <div className="school-emblem">N</div>
        <div className="school-copy">
          <b>Northstar Academy</b>
          <span>Academic year 2026–27</span>
        </div>
        <ChevronDown size={15} />
      </div>
      <nav>
        {groups.map((group) => (
          <section className="nav-group" key={group.label}>
            <div className="nav-label">{group.label}</div>
            {group.links.map(([key, label, Icon]) => (
              <button
                key={key}
                onClick={() => {
                  navigate(key);
                  onCloseMobile();
                }}
                className={`nav-link ${route === key ? 'active' : ''}`}
              >
                <Icon size={18} strokeWidth={1.8} />
                <span>{label}</span>
                {key === 'announcements' && <i className="nav-dot" />}
              </button>
            ))}
          </section>
        ))}
      </nav>
      <div className="sidebar-bottom">
        <div className="help-card">
          <div className="help-icon">
            <CircleHelp size={18} />
          </div>
          <div>
            <b>Need a hand?</b>
            <p>Visit our help center</p>
          </div>
          <ChevronRight size={15} />
        </div>
        <div className="profile">
          <div className="avatar profile-avatar">{initialsOf(user?.displayName ?? 'U')}</div>
          <div className="profile-name">
            <b>{user?.displayName ?? 'User'}</b>
            <span>{user?.demo ? 'Demo session' : `${user?.role?.toLowerCase()} account`}</span>
          </div>
          <button className="row-menu" aria-label="Sign out" title="Sign out" onClick={onLogout}>
            <LogOut size={16} />
          </button>
        </div>
      </div>
    </aside>
  );
}
