// Offline sample data, shaped exactly like the API responses so pages render
// identically whether they are reading the live API or these fallbacks.
// Used only when the API is unreachable (demo mode) or for unauthenticated previews.

export const mockStudents = [
  { id: 'm-1', studentNumber: 'NS-2401', firstName: 'Olivia', lastName: 'Bennett', email: 'olivia.bennett@northstar.edu', grade: 'Grade 8', className: '8A · Blue', status: 'ACTIVE', createdAt: '2026-09-08T08:00:00Z' },
  { id: 'm-2', studentNumber: 'NS-2402', firstName: 'Ethan', lastName: 'Carter', email: 'ethan.carter@northstar.edu', grade: 'Grade 6', className: '6B · Green', status: 'ACTIVE', createdAt: '2026-09-08T08:00:00Z' },
  { id: 'm-3', studentNumber: 'NS-2403', firstName: 'Amara', lastName: 'Okafor', email: 'amara.okafor@northstar.edu', grade: 'Grade 9', className: '9A · Gold', status: 'ACTIVE', createdAt: '2026-09-08T08:00:00Z' },
  { id: 'm-4', studentNumber: 'NS-2404', firstName: 'Noah', lastName: 'Williams', email: 'noah.williams@northstar.edu', grade: 'Grade 7', className: '7C · Blue', status: 'ACTIVE', createdAt: '2026-09-08T08:00:00Z' },
  { id: 'm-5', studentNumber: 'NS-2405', firstName: 'Mia', lastName: 'Chen', email: 'mia.chen@northstar.edu', grade: 'Grade 5', className: '5A · Green', status: 'ACTIVE', createdAt: '2026-09-08T08:00:00Z' },
  { id: 'm-6', studentNumber: 'NS-2406', firstName: 'Lucas', lastName: 'Martin', email: 'lucas.martin@northstar.edu', grade: 'Grade 8', className: '8B · Gold', status: 'INACTIVE', createdAt: '2026-09-08T08:00:00Z' },
];

export const mockStaff = [
  { id: 's-1', staffNumber: 'ST-010', firstName: 'Maya', lastName: 'Thompson', email: 'maya.thompson@northstar.edu', title: 'Head of Science', department: 'Science', hiredOn: '2022-09-01', status: 'ACTIVE' },
  { id: 's-2', staffNumber: 'ST-011', firstName: 'Daniel', lastName: 'Reed', email: 'daniel.reed@northstar.edu', title: 'Mathematics Teacher', department: 'Mathematics', hiredOn: '2024-09-01', status: 'ACTIVE' },
  { id: 's-3', staffNumber: 'ST-012', firstName: 'Aisha', lastName: 'Bello', email: 'aisha.bello@northstar.edu', title: 'English Teacher', department: 'Languages', hiredOn: '2025-09-01', status: 'ON_LEAVE' },
  { id: 's-4', staffNumber: 'ST-013', firstName: 'Sofia', lastName: 'Patel', email: 'sofia.patel@northstar.edu', title: 'School Counselor', department: 'Wellbeing', hiredOn: '2023-09-01', status: 'ACTIVE' },
];

export function mockRegister(date) {
  return [
    { id: 'a-1', studentId: 'm-1', studentName: 'Olivia Bennett', studentNumber: 'NS-2401', date, status: 'PRESENT', markedAt: `${date}T08:02:00Z`, note: null },
    { id: 'a-2', studentId: 'm-2', studentName: 'Ethan Carter', studentNumber: 'NS-2402', date, status: 'PRESENT', markedAt: `${date}T08:11:00Z`, note: null },
    { id: 'a-3', studentId: 'm-3', studentName: 'Amara Okafor', studentNumber: 'NS-2403', date, status: 'ABSENT', markedAt: `${date}T08:30:00Z`, note: 'Family notified' },
    { id: 'a-4', studentId: 'm-4', studentName: 'Noah Williams', studentNumber: 'NS-2404', date, status: 'LATE', markedAt: `${date}T08:24:00Z`, note: 'Arrived 08:24' },
  ];
}

export function mockSummary(date) {
  const entries = mockRegister(date);
  return {
    date,
    present: entries.filter((e) => e.status === 'PRESENT').length,
    absent: entries.filter((e) => e.status === 'ABSENT').length,
    late: entries.filter((e) => e.status === 'LATE').length,
    excused: entries.filter((e) => e.status === 'EXCUSED').length,
  };
}

export const mockInvoices = [
  { id: 'i-1', invoiceNumber: 'INV-1024', studentId: 'm-1', description: 'Term 1 tuition', amount: 125000, amountPaid: 125000, currency: 'NGN', dueDate: '2027-01-20', status: 'PAID', issuedAt: '2026-12-15T09:42:00Z' },
  { id: 'i-2', invoiceNumber: 'INV-1022', studentId: 'm-2', description: 'Transport', amount: 30000, amountPaid: 10000, currency: 'NGN', dueDate: '2027-01-04', status: 'PARTIALLY_PAID', issuedAt: '2026-12-14T15:16:00Z' },
  { id: 'i-3', invoiceNumber: 'INV-1018', studentId: 'm-4', description: 'Term 1 tuition', amount: 125000, amountPaid: 0, currency: 'NGN', dueDate: '2026-12-16', status: 'ISSUED', issuedAt: '2026-12-12T11:05:00Z' },
  { id: 'i-4', invoiceNumber: 'INV-1012', studentId: 'm-5', description: 'Library & materials', amount: 18500, amountPaid: 18500, currency: 'NGN', dueDate: '2026-12-11', status: 'PAID', issuedAt: '2026-12-11T14:23:00Z' },
];

export const mockPayments = [
  { id: 'p-1', studentId: 'm-1', studentName: 'Olivia Bennett', invoiceId: 'i-1', receiptNumber: 'NS-RCPT-0001', description: 'Term 1 tuition', amount: 125000, currency: 'NGN', status: 'PAID', paidAt: '2026-12-15T09:42:00Z' },
  { id: 'p-2', studentId: 'm-2', studentName: 'Ethan Carter', invoiceId: 'i-2', receiptNumber: 'NS-RCPT-0002', description: 'Transport — part payment', amount: 10000, currency: 'NGN', status: 'PAID', paidAt: '2026-12-14T15:16:00Z' },
  { id: 'p-3', studentId: 'm-5', studentName: 'Mia Chen', invoiceId: 'i-4', receiptNumber: 'NS-RCPT-0003', description: 'Library & materials', amount: 18500, currency: 'NGN', status: 'PAID', paidAt: '2026-12-11T14:23:00Z' },
];

export const mockDashboard = {
  totalStudents: 1284,
  activeStudents: 1268,
  staffMembers: 86,
  attendanceToday: { present: 3, absent: 1, late: 1, excused: 0 },
  totalInvoiced: 10200000,
  totalCollected: 8420000,
  outstanding: 1780000,
  currency: 'NGN',
  upcomingEvents: 3,
  publishedAnnouncements: 12,
};

/** Upcoming birthdays relative to today — same shape as GET /api/v1/birthdays/upcoming. */
function birthdayEntry(kind, id, name, detail, offset, turningAge) {
  const iso = (d) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  const next = new Date();
  next.setDate(next.getDate() + offset);
  const dob = new Date(next);
  dob.setFullYear(next.getFullYear() - turningAge);
  return { kind, id, name, detail, dateOfBirth: iso(dob), nextBirthday: iso(next), turningAge, daysUntil: offset };
}

export function mockBirthdays() {
  return [
    birthdayEntry('STUDENT', 'm-1', 'Olivia Bennett', 'Grade 8 · 8A · Blue', 0, 13),
    birthdayEntry('STAFF', 's-1', 'Maya Thompson', 'Head of Science', 0, 34),
    birthdayEntry('STUDENT', 'm-2', 'Ethan Carter', 'Grade 6 · 6B · Green', 1, 12),
    birthdayEntry('STAFF', 's-2', 'Daniel Reed', 'Mathematics Teacher', 3, 29),
    birthdayEntry('STUDENT', 'm-3', 'Amara Okafor', 'Grade 9 · 9A · Gold', 5, 15),
    birthdayEntry('STAFF', 's-3', 'Aisha Bello', 'English Teacher', 7, 31),
  ];
}

export const mockEvents = [
  { id: 'e-1', title: 'Winter concert', description: 'Annual winter concert', location: 'Auditorium', startsAt: '2026-12-22T16:00:00Z', endsAt: null, audience: 'ALL' },
  { id: 'e-2', title: 'Grade 8 science fair', description: 'Science fair for Grade 8', location: 'Innovation hall', startsAt: '2026-12-23T10:30:00Z', endsAt: null, audience: 'ALL' },
  { id: 'e-3', title: 'Term break begins', description: 'School-wide break', location: null, startsAt: '2026-12-24T00:00:00Z', endsAt: null, audience: 'ALL' },
];

export const mockAnnouncements = [
  { id: 'n-1', title: 'Winter concert details', body: 'Join us for the winter concert in the auditorium at 4 PM.', audience: 'ALL', status: 'PUBLISHED', publishAt: '2026-12-21T09:00:00Z', createdAt: '2026-12-21T09:00:00Z' },
  { id: 'n-2', title: 'End-of-term reports', body: 'Families will receive term reports by email on Friday.', audience: 'PARENTS', status: 'PUBLISHED', publishAt: '2026-12-12T11:30:00Z', createdAt: '2026-12-12T11:30:00Z' },
  { id: 'n-3', title: 'Uniform shop hours', body: 'The uniform shop opens 8–10 AM on Wednesdays.', audience: 'PARENTS', status: 'DRAFT', publishAt: null, createdAt: '2026-12-10T08:00:00Z' },
];

export const mockYears = [
  { id: 'y-1', name: '2026–27', startDate: '2026-09-07', endDate: '2027-07-16', current: true },
];

export const mockSubjects = [
  { id: 'sub-1', code: 'MATH', title: 'Mathematics' },
  { id: 'sub-2', code: 'BIO', title: 'Biology' },
  { id: 'sub-3', code: 'ENG', title: 'English' },
];

export const mockClasses = [
  { id: 'c-1', name: '8A · Blue', gradeLevel: 'Grade 8', classTeacherId: 's-1' },
  { id: 'c-2', name: '9A · Gold', gradeLevel: 'Grade 9', classTeacherId: null },
  { id: 'c-3', name: '6B · Green', gradeLevel: 'Grade 6', classTeacherId: null },
];

export const mockTimetable = [
  { id: 't-1', classId: 'c-1', subjectId: 'sub-1', teacherId: 's-1', dayOfWeek: 1, startTime: '08:00', endTime: '09:30', room: 'Room 4' },
  { id: 't-2', classId: 'c-1', subjectId: 'sub-3', teacherId: null, dayOfWeek: 1, startTime: '09:45', endTime: '11:15', room: 'Room 2' },
  { id: 't-3', classId: 'c-1', subjectId: 'sub-2', teacherId: 's-1', dayOfWeek: 2, startTime: '08:00', endTime: '09:30', room: 'Lab 1' },
  { id: 't-4', classId: 'c-1', subjectId: 'sub-1', teacherId: 's-1', dayOfWeek: 3, startTime: '10:00', endTime: '11:30', room: 'Room 4' },
  { id: 't-5', classId: 'c-1', subjectId: 'sub-3', teacherId: null, dayOfWeek: 4, startTime: '08:00', endTime: '09:30', room: 'Room 2' },
  { id: 't-6', classId: 'c-1', subjectId: 'sub-2', teacherId: 's-1', dayOfWeek: 5, startTime: '09:45', endTime: '11:15', room: 'Lab 1' },
];

/** Demo parent (Grace) sees Olivia; demo student sees their own record. */
export function mockPortalMe(role) {
  return { role, students: role === 'STUDENT' || role === 'PARENT' ? [mockStudents[0]] : [] };
}

export function mockPortalAttendance() {
  return {
    present: 54,
    absent: 2,
    late: 3,
    excused: 1,
    recent: [
      { id: 'pa-1', studentId: 'm-1', date: '2026-12-21', status: 'PRESENT', markedAt: '2026-12-21T08:02:00Z', note: null },
      { id: 'pa-2', studentId: 'm-1', date: '2026-12-18', status: 'LATE', markedAt: '2026-12-18T08:21:00Z', note: 'Arrived 08:21' },
      { id: 'pa-3', studentId: 'm-1', date: '2026-12-17', status: 'PRESENT', markedAt: '2026-12-17T08:01:00Z', note: null },
    ],
  };
}

export function mockPortalGrades() {
  return [
    { assessment: 'Algebra mid-term', subject: 'Mathematics', term: 'Term 1', assessmentDate: '2026-12-11', score: 88, maxScore: 100, percent: 88.0 },
    { assessment: 'Geometry quiz', subject: 'Mathematics', term: 'Term 1', assessmentDate: '2026-12-04', score: 39, maxScore: 50, percent: 78.0 },
  ];
}

export function mockPortalFinance() {
  return {
    invoices: mockInvoices.filter((i) => i.studentId === 'm-1'),
    payments: mockPayments.filter((p) => p.studentId === 'm-1'),
    outstanding: 0,
    totalPaid: 125000,
  };
}

/** Maps an API student record to the view model used by the directory. */
export function mapStudent(s, i = 0) {
  return {
    ...s,
    name: `${s.firstName} ${s.lastName}`,
    initials: `${s.firstName?.[0] ?? ''}${s.lastName?.[0] ?? ''}`.toUpperCase(),
    color: colorForIndexHelper(i),
    statusLabel: s.status === 'ACTIVE' ? 'Active' : s.status === 'INACTIVE' ? 'Inactive' : 'Graduated',
  };
}

function colorForIndexHelper(i) {
  const colors = ['rose', 'blue', 'lilac', 'mint', 'peach', 'sky'];
  return colors[i % colors.length];
}
