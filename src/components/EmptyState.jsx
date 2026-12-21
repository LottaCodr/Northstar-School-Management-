import { Search } from 'lucide-react';

export default function EmptyState({ title = 'Nothing here yet', hint = 'Try a different search or filter.' }) {
  return (
    <div className="empty-state">
      <Search size={22} />
      <b>{title}</b>
      <span>{hint}</span>
    </div>
  );
}
