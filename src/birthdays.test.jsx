import { beforeEach, describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import App from './App';
import { saveSession } from './lib/api';

describe('Birthday automation UI', () => {
  beforeEach(() => {
    localStorage.clear();
    window.location.hash = '';
  });

  it('shows the birthdays panel with today’s celebrants and the admin trigger', async () => {
    saveSession({ token: null, username: 'demo', displayName: 'Demo User', role: 'ADMIN', demo: true });
    render(<App />);
    expect(await screen.findByRole('heading', { name: 'Birthdays' })).toBeInTheDocument();
    // Sample data always has Olivia celebrating today (offset 0).
    expect((await screen.findAllByText(/Olivia Bennett/)).length).toBeGreaterThan(0);
    expect(screen.getByRole('button', { name: /celebrate/i })).toBeInTheDocument();
  });

  it('hides the manual celebrate trigger for non-admin roles', async () => {
    saveSession({ token: null, username: 'demo', displayName: 'Demo Teacher', role: 'TEACHER', demo: true });
    render(<App />);
    expect(await screen.findByRole('heading', { name: 'Birthdays' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /celebrate/i })).not.toBeInTheDocument();
  });
});
