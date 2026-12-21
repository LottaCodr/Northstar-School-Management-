import { Search } from 'lucide-react';

export default function EmptyState({ title = 'Nothing here yet', hint = 'Try a different search or filter.', icon: Icon = Search }) {
  return (
    <div className="empty-state">
      <Icon size={22} />
      <b>{title}</b>
      <span>{hint}</span>
    </div>
  );
}
