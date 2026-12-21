import { useCallback, useEffect, useState } from 'react';
import { AuthProvider, useAuth } from './context/AuthContext';
import { isApiDown, onApiModeChange } from './lib/api';
import { useToast } from './lib/useToast';
import Sidebar from './components/Sidebar';
import Topbar from './components/Topbar';
import Toast from './components/Toast';
import DemoBanner from './components/DemoBanner';
import Login from './pages/Login';
import Overview from './pages/Overview';
import Students from './pages/Students';
import Staff from './pages/Staff';
import Academics from './pages/Academics';
import Timetable from './pages/Timetable';
import Attendance from './pages/Attendance';
import Finance from './pages/Finance';
import CalendarPage from './pages/CalendarPage';
import Announcements from './pages/Announcements';
import Settings from './pages/Settings';
import Portal from './pages/Portal';

const PAGES = {
  overview: { title: 'Overview', Component: null }, // handled specially (needs navigate+user)
  students: { title: 'Students', Component: Students },
  staff: { title: 'Staff', Component: Staff },
  academics: { title: 'Academics', Component: Academics },
  timetable: { title: 'Timetable', Component: Timetable },
  attendance: { title: 'Attendance', Component: Attendance },
  finance: { title: 'Fees & finance', Component: Finance },
  calendar: { title: 'Calendar', Component: CalendarPage },
  announcements: { title: 'Announcements', Component: Announcements },
  settings: { title: 'Settings', Component: Settings },
  portal: { title: 'Family portal', Component: Portal },
};

const PORTAL_ALLOWED = ['portal', 'settings'];

function parseRoute() {
  const key = window.location.hash.replace(/^#\/?/, '').toLowerCase();
  return PAGES[key] ? key : 'overview';
}

function useHashRoute() {
  const [route, setRoute] = useState(parseRoute);
  useEffect(() => {
    const onChange = () => setRoute(parseRoute());
    window.addEventListener('hashchange', onChange);
    return () => window.removeEventListener('hashchange', onChange);
  }, []);
  const navigate = useCallback((key) => {
    window.location.hash = `#/${key}`;
  }, []);
  return [route, navigate];
}

function AuthenticatedApp() {
  const { user, logout } = useAuth();
  const [route, navigate] = useHashRoute();
  const { toast, notify } = useToast();
  const [query, setQuery] = useState('');
  const [mobile, setMobile] = useState(false);
  const [apiOffline, setApiOffline] = useState(isApiDown());

  useEffect(() => onApiModeChange(setApiOffline), []);

  // Portal roles (parent/student) only see the family portal and settings.
  const isPortalRole = ['PARENT', 'STUDENT'].includes(user?.role) && !user?.demo;
  const effectiveRoute = isPortalRole && !PORTAL_ALLOWED.includes(route) ? 'portal' : route;

  const page = PAGES[effectiveRoute];
  const PageComponent = page.Component;

  return (
    <div className="app-shell">
      <Sidebar route={effectiveRoute} navigate={navigate} user={user} onLogout={logout} mobileOpen={mobile} onCloseMobile={() => setMobile(false)} />
      {mobile && <div className="scrim" onClick={() => setMobile(false)} />}
      <main className="main-area">
        <Topbar title={page.title} query={query} onQuery={setQuery} onOpenMobile={() => setMobile(true)} user={user} />
        <DemoBanner visible={apiOffline || user?.demo} />
        <div className="content">
          {effectiveRoute === 'overview' ? (
            <Overview navigate={navigate} notify={notify} user={user} />
          ) : effectiveRoute === 'settings' ? (
            <Settings />
          ) : (
            <PageComponent query={query} notify={notify} user={user} />
          )}
        </div>
      </main>
      <Toast message={toast} />
    </div>
  );
}

export default function App() {
  return (
    <AuthProvider>
      <AppInner />
    </AuthProvider>
  );
}

function AppInner() {
  const { user } = useAuth();
  if (!user) return <Login />;
  return <AuthenticatedApp />;
}
