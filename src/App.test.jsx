import { beforeEach, describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import App from './App';
import { saveSession } from './lib/api';

describe('App', () => {
  beforeEach(() => {
    localStorage.clear();
    window.location.hash = '';
  });

  it('shows the sign-in screen when there is no session', () => {
    render(<App />);
    expect(screen.getByRole('heading', { name: /sign in/i })).toBeInTheDocument();
    expect(screen.getByLabelText(/username/i)).toBeInTheDocument();
  });

  it('renders the shell with navigation when a session exists', () => {
    saveSession({ token: null, username: 'demo', displayName: 'Demo User', role: 'ADMIN', demo: true });
    render(<App />);
    expect(screen.getByRole('button', { name: /students/i })).toBeInTheDocument();
    expect(screen.getByText(/demo mode/i)).toBeInTheDocument();
  });
});
