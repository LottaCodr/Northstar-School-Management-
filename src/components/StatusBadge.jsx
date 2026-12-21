export default function StatusBadge({ status }) {
  const cls = String(status).toLowerCase().replaceAll('_', '-').replaceAll(' ', '-');
  const label = String(status).toLowerCase().replaceAll('_', ' ').replace(/^\w/, (c) => c.toUpperCase());
  return (
    <span className={`status-badge ${cls}`}>
      <i />
      {label}
    </span>
  );
}
