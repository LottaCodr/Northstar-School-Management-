import { apiFetch } from './api';
import { mapStudent } from './mock';

/** Builds the API payload from the add/edit form values. */
export function buildStudentPayload({ name, grade, className, email, dateOfBirth }, existingCount = 0) {
  const parts = name.trim().split(/\s+/);
  const first = parts[0] ?? '';
  const last = parts.slice(1).join(' ') || first;
  const nextNumber = 2500 + existingCount + 1;
  return {
    studentNumber: `NS-${nextNumber}`,
    firstName: first,
    lastName: last,
    email: email?.trim() || `ns-${nextNumber}@northstar.edu`,
    grade,
    className,
    dateOfBirth: dateOfBirth || null,
  };
}

export async function createStudent(payload) {
  const saved = await apiFetch('/api/v1/students', { method: 'POST', body: payload });
  return mapStudent(saved);
}

export async function updateStudent(id, payload) {
  const saved = await apiFetch(`/api/v1/students/${id}`, {
    method: 'PUT',
    body: {
      firstName: payload.firstName,
      lastName: payload.lastName,
      email: payload.email,
      grade: payload.grade,
      className: payload.className,
      status: payload.status ?? 'ACTIVE',
      dateOfBirth: payload.dateOfBirth ?? null,
    },
  });
  return mapStudent(saved);
}

export async function deleteStudent(id) {
  await apiFetch(`/api/v1/students/${id}`, { method: 'DELETE' });
}

/** Offline row used only when the API is unreachable (demo mode). */
export function createLocalStudent(payload) {
  return mapStudent({ id: `local-${Date.now()}`, ...payload, status: 'ACTIVE', createdAt: new Date().toISOString() });
}

/** Translates API/authorization failures into a friendly toast message. Returns null when handled. */
export function studentErrorMessage(e) {
  if (e.status === 403) return 'Only administrators can change student records';
  if (e.status === 409) return 'That student number already exists';
  return e.message || 'Could not save the student';
}
