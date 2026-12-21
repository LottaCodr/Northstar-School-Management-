import { CloudOff } from 'lucide-react';

export default function DemoBanner({ visible }) {
  if (!visible) return null;
  return (
    <div className="demo-banner" role="note">
      <CloudOff size={13} />
      Demo mode — the API is unreachable, so you’re viewing sample data. Changes stay in this browser.
    </div>
  );
}
