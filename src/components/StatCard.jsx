import { ArrowUpRight } from 'lucide-react';
import Sparkline from './Sparkline';

export default function StatCard({ label, value, change, sub, icon: Icon, kind, chart }) {
  return (
    <div className="stat-card">
      <div className="stat-top">
        <span>{label}</span>
        <div className={`stat-icon ${kind}`}>
          <Icon size={17} />
        </div>
      </div>
      <div className="stat-value">{value}</div>
      <div className="stat-foot">
        {change && (
          <span className="stat-change">
            <ArrowUpRight size={13} />
            {change}
          </span>
        )}
        <span>{sub}</span>
        <Sparkline type={chart} />
      </div>
    </div>
  );
}
