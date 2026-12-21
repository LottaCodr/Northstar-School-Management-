import { useState } from 'react';
import {
  Users, GraduationCap, CalendarCheck, CircleDollarSign, Plus, ArrowUpRight,
  Sparkles, ClipboardCheck, WalletCards, Megaphone, Clock3, ChevronRight, Cake,
} from 'lucide-react';
import StatCard from '../components/StatCard';
import StatusBadge from '../components/StatusBadge';
import AddStudentModal from '../components/AddStudentModal';
import { useResource } from '../lib/useResource';
import { apiFetch } from '../lib/api';
import { mockDashboard, mockEvents, mockRegister, mapStudent, mockStudents, mockBirthdays } from '../lib/mock';
import { formatMoney, formatDate, titleCase } from '../lib/format';
import { buildStudentPayload, createLocalStudent, createStudent, studentErrorMessage } from '../lib/studentActions';

function QuickAction({ icon: Icon, label, color, onClick }) {
  return (
    <button className="quick-action" onClick={onClick}>
      <span className={`qa-icon ${color}`}>
        <Icon size={17} />
      </span>
      <span>{label}</span>
      <ArrowUpRight size={14} className="qa-arrow" />
    </button>
  );
}

export default function Overview({ navigate, notify, user }) {
  const [showAdd, setShowAdd] = useState(false);
  const { data: dashboard, demo } = useResource('/api/v1/dashboard', mockDashboard);
  const { data: events } = useResource('/api/v1/events?upcoming=true', mockEvents);
  const { data: birthdays, demo: birthdaysDemo, refresh: refreshBirthdays } = useResource(
    '/api/v1/birthdays/upcoming?days=14',
    mockBirthdays()
  );
  const { data: register } = useResource(
    `/api/v1/attendance?date=${new Date().toISOString().slice(0, 10)}`,
    mockRegister(new Date().toISOString().slice(0, 10))
  );
  const { data: students, setData: setStudents } = useResource('/api/v1/students?page=0&size=100', mockStudents, {
    map: (d) => (d.content ?? d).map(mapStudent),
  });

  const attendance = dashboard.attendanceToday ?? { present: 0, absent: 0, late: 0, excused: 0 };
  const marked = attendance.present + attendance.absent + attendance.late + attendance.excused;
  const attendancePct = marked > 0 ? Math.round(((attendance.present + attendance.late) / marked) * 1000) / 10 : 0;
  const collectedPct =
    Number(dashboard.totalInvoiced) > 0
      ? Math.round((Number(dashboard.totalCollected) / Number(dashboard.totalInvoiced)) * 1000) / 10
      : 0;

  const greeting = new Date().getHours() < 12 ? 'Good morning' : new Date().getHours() < 17 ? 'Good afternoon' : 'Good evening';
  const firstName = (user?.displayName ?? 'there').split(' ')[0];
  const todayLabel = new Date().toLocaleDateString('en-GB', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });

  const runBirthdays = async () => {
    try {
      const result = await apiFetch('/api/v1/birthdays/run', { method: 'POST' });
      notify(
        result.announcementsCreated > 0
          ? `🎂 Birthday announcements posted — ${result.studentsCelebrated + result.staffCelebrated} celebrating today`
          : 'Birthday check complete — already ran today'
      );
      refreshBirthdays();
    } catch (e) {
      notify(e.network ? 'Demo mode — connect the API to run the automation' : e.message);
    }
  };

  const onAddStudent = async (values) => {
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

  return (
    <>
      <div className="welcome-row">
        <div>
          <div className="eyebrow">
            <span className="live-dot" /> {todayLabel.toUpperCase()}
          </div>
          <h1>
            {greeting}, {firstName} 👋
          </h1>
          <p className="welcome-sub">Here’s what’s happening at your school today.</p>
        </div>
        <button className="primary-btn" onClick={() => setShowAdd(true)}>
          <Plus size={17} /> Add student
        </button>
      </div>

      <div className="stats-grid">
        <StatCard label="Total students" value={Number(dashboard.totalStudents).toLocaleString()} change="" sub={`${dashboard.activeStudents} active`} icon={Users} kind="mint" chart="students" />
        <StatCard label="Staff members" value={String(dashboard.staffMembers)} change="" sub="on the roster" icon={GraduationCap} kind="lavender" chart="staff" />
        <StatCard label="Attendance today" value={`${attendancePct}%`} change="" sub={`${marked} students marked`} icon={CalendarCheck} kind="peach" chart="attendance" />
        <StatCard
          label="Fee collection"
          value={formatMoney(dashboard.totalCollected, dashboard.currency)}
          change=""
          sub={`${collectedPct}% of ${formatMoney(dashboard.totalInvoiced, dashboard.currency)} invoiced`}
          icon={CircleDollarSign}
          kind="blue-stat"
          chart="fees"
        />
      </div>

      <div className="dashboard-grid">
        <section className="panel attendance-panel">
          <div className="panel-heading">
            <div>
              <h2>Attendance overview</h2>
              <p>{demo ? 'Sample data — API unreachable' : 'Today’s register, live from the API'}</p>
            </div>
          </div>
          <div className="attendance-summary">
            <div>
              <span className="big-percent">{attendancePct}%</span>
              <small>Present + late today</small>
            </div>
            <div className="chart-legend">
              <span>
                <i className="legend-dot green-dot" /> Present
              </span>
              <span>
                <i className="legend-dot yellow-dot" /> Late
              </span>
              <span>
                <i className="legend-dot pale-dot" /> Absent
              </span>
            </div>
          </div>
          <div className="chart-wrap">
            <div className="chart-y">
              <span>100%</span>
              <span>75%</span>
              <span>50%</span>
              <span>25%</span>
            </div>
            <div className="chart">
              <div className="grid-lines">
                <i />
                <i />
                <i />
                <i />
              </div>
              <div className="bar-group">
                {[78, 84, 74, 92, 86, 98, 78, 88, 82, 94, 71, 88, 84, 96, 76, 91, 80, 99, 87, 93, 77, 89, 82, 97, 73, 89, 83, Math.max(5, attendancePct)].map((v, i) => (
                  <div className="bar-stack" key={i}>
                    <span className="bar late" style={{ height: `${Math.max(3, (100 - v) * 0.65)}%` }} />
                    <span className="bar absent" style={{ height: `${Math.max(3, (100 - v) * 0.38)}%` }} />
                    <span className="bar present" style={{ height: `${v * 0.77}%` }} />
                  </div>
                ))}
              </div>
              <div className="chart-x">
                <span>4 wks ago</span>
                <span>3 wks ago</span>
                <span>2 wks ago</span>
                <span>Last week</span>
                <span>Today</span>
              </div>
            </div>
          </div>
        </section>

        <section className="panel events-panel">
          <div className="panel-heading">
            <div>
              <h2>Upcoming events</h2>
              <p>{dashboard.upcomingEvents} scheduled</p>
            </div>
            <button className="text-button" onClick={() => navigate('calendar')}>
              View calendar <ArrowUpRight size={14} />
            </button>
          </div>
          <div className="events-list">
            {events.slice(0, 4).map((ev, i) => {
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
                      {ev.location ? `${ev.location} · ` : ''}
                      {formatDate(ev.startsAt)}
                    </span>
                  </div>
                  <ChevronRight size={16} />
                </div>
              );
            })}
            {events.length === 0 && <p className="welcome-sub">No upcoming events.</p>}
          </div>
          <button className="add-event" onClick={() => navigate('calendar')}>
            <Plus size={15} /> Add event
          </button>
        </section>

        <section className="panel recent-panel">
          <div className="panel-heading">
            <div>
              <h2>Recent attendance</h2>
              <p>Today’s register</p>
            </div>
            <button className="text-button" onClick={() => navigate('attendance')}>
              View all <ArrowUpRight size={14} />
            </button>
          </div>
          <div className="att-table">
            {register.slice(0, 5).map((item) => (
              <div className="att-row" key={item.id}>
                <div className={`avatar small-avatar mint`}>{item.studentName?.split(' ').map((w) => w[0]).join('').slice(0, 2)}</div>
                <div className="att-name">
                  <b>{item.studentName}</b>
                  <span>{item.studentNumber}</span>
                </div>
                <StatusBadge status={titleCase(item.status)} />
              </div>
            ))}
            {register.length === 0 && <p className="welcome-sub">No register entries yet today.</p>}
          </div>
        </section>

        <section className="panel tasks-panel">
          <div className="panel-heading">
            <div>
              <h2>Quick actions</h2>
              <p>Common tasks, one click away</p>
            </div>
            <Sparkles size={18} className="sparkle" />
          </div>
          <div className="quick-actions">
            <QuickAction icon={Users} label="Enroll student" color="mint" onClick={() => setShowAdd(true)} />
            <QuickAction icon={ClipboardCheck} label="Take attendance" color="lavender" onClick={() => navigate('attendance')} />
            <QuickAction icon={WalletCards} label="Record payment" color="peach" onClick={() => navigate('finance')} />
            <QuickAction icon={Megaphone} label="Send announcement" color="blue-stat" onClick={() => navigate('announcements')} />
          </div>
          <div className="reminder">
            <div className="reminder-icon">
              <Clock3 size={15} />
            </div>
            <div>
              <b>Fees outstanding</b>
              <span>{formatMoney(dashboard.outstanding, dashboard.currency)} waiting to be collected</span>
            </div>
            <ChevronRight size={15} />
          </div>
        </section>

        <section className="panel birthdays-panel">
          <div className="panel-heading">
            <div>
              <h2>Birthdays</h2>
              <p>{birthdaysDemo ? 'Sample data — API unreachable' : 'Students & staff, next 14 days'}</p>
            </div>
            {user?.role === 'ADMIN' && (
              <button className="text-button" onClick={runBirthdays} title="Run the daily celebration automation now">
                <Cake size={14} /> Celebrate
              </button>
            )}
          </div>
          <div className="events-list">
            {birthdays.slice(0, 5).map((b) => {
              const d = new Date(`${b.nextBirthday}T00:00:00`);
              return (
                <div className={`event-row ${b.daysUntil === 0 ? 'birthday-today' : ''}`} key={`${b.kind}-${b.id}`}>
                  <div className={`event-date ${b.daysUntil === 0 ? 'purple' : b.kind === 'STAFF' ? 'green' : 'orange'}`}>
                    <b>{d.getDate()}</b>
                    <span>{d.toLocaleDateString('en-GB', { month: 'short' }).toUpperCase()}</span>
                  </div>
                  <div className="event-info">
                    <b>{b.name}</b>
                    <span>
                      {b.kind === 'STUDENT' ? 'Student' : 'Staff'} · {b.detail} · turns {b.turningAge}{' '}
                      {b.daysUntil === 0 ? 'today 🎂' : b.daysUntil === 1 ? 'tomorrow' : `in ${b.daysUntil} days`}
                    </span>
                  </div>
                  {b.daysUntil === 0 && <Cake size={16} className="birthday-cake" />}
                </div>
              );
            })}
            {birthdays.length === 0 && <p className="welcome-sub">No birthdays in the next 14 days.</p>}
          </div>
        </section>
      </div>

      {showAdd && <AddStudentModal onClose={() => setShowAdd(false)} onSubmit={onAddStudent} />}
    </>
  );
}
