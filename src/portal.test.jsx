import { beforeEach, describe, expect, it, vi, afterEach } from 'vitest';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import App from './App';
import { saveSession } from './lib/api';

describe('Portal roles', () => {
  beforeEach(() => {
    localStorage.clear();
    window.location.hash = '';
  });
  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('parent accounts land on the family portal with scoped navigation', async () => {
    saveSession({ token: 'tok', username: 'parent', displayName: 'Grace Bennett', role: 'PARENT' });
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('offline')));
    render(<App />);
    expect(screen.getByRole('button', { name: 'My students' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Students', exact: true })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Fees & finance' })).not.toBeInTheDocument();
    await waitFor(() => expect(screen.getAllByText(/olivia bennett/i).length).toBeGreaterThan(0));
  });

  it('MFA-enabled logins ask for the authenticator code', async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      new Response(JSON.stringify({ mfaRequired: true, mfaToken: 'challenge-1', token: null }), {
        status: 200,
        headers: { 'Content-Type': 'application/json' },
      })
    );
    vi.stubGlobal('fetch', fetchMock);
    render(<App />);
    fireEvent.change(screen.getByLabelText(/username/i), { target: { value: 'admin' } });
    fireEvent.change(screen.getByLabelText(/password/i), { target: { value: 'admin123' } });
    fireEvent.click(screen.getByRole('button', { name: /sign in/i }));
    await waitFor(() => expect(screen.getByRole('heading', { name: /two-factor check/i })).toBeInTheDocument());
    expect(screen.getByLabelText(/authenticator code/i)).toBeInTheDocument();
  });
});
