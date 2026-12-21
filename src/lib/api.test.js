import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { apiFetch, getSession, saveSession } from './api';

describe('apiFetch', () => {
  beforeEach(() => {
    localStorage.clear();
  });
  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('returns parsed JSON on success and attaches the bearer token', async () => {
    saveSession({ token: 'tok-123', username: 'admin', displayName: 'Admin', role: 'ADMIN' });
    const fetchMock = vi.fn().mockResolvedValue(
      new Response(JSON.stringify({ ok: true }), { status: 200, headers: { 'Content-Type': 'application/json' } })
    );
    vi.stubGlobal('fetch', fetchMock);

    const data = await apiFetch('/api/v1/students');
    expect(data).toEqual({ ok: true });
    expect(fetchMock.mock.calls[0][1].headers.Authorization).toBe('Bearer tok-123');
  });

  it('flags network failures so the UI can fall back to demo data', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('fetch failed')));
    await expect(apiFetch('/api/v1/students')).rejects.toMatchObject({ network: true, status: 0 });
  });

  it('surfaces the server error message and clears the session on 401', async () => {
    saveSession({ token: 'tok', username: 'a', displayName: 'A', role: 'ADMIN' });
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        new Response(JSON.stringify({ message: 'Authentication required' }), { status: 401 })
      )
    );
    await expect(apiFetch('/api/v1/students')).rejects.toMatchObject({ status: 401, message: 'Authentication required' });
    expect(getSession()).toBeNull();
  });

  it('returns null for 204 No Content', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response(null, { status: 204 })));
    await expect(apiFetch('/api/v1/students/x', { method: 'DELETE' })).resolves.toBeNull();
  });
});
