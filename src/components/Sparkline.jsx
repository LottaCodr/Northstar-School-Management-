const PATTERNS = {
  students: [12, 17, 15, 23, 20, 27, 25, 34, 29, 42, 38, 48],
  staff: [8, 13, 11, 19, 16, 25, 22, 31, 28, 39, 36, 45],
  attendance: [24, 20, 23, 18, 20, 15, 17, 11, 15, 8, 10, 5],
  fees: [30, 26, 31, 20, 24, 15, 18, 10, 14, 7, 10, 3],
};

export default function Sparkline({ type }) {
  const points = (PATTERNS[type] ?? PATTERNS.students)
    .map((y, i) => `${i * 7.8},${28 - y * 0.48}`)
    .join(' ');
  return (
    <svg className="sparkline" viewBox="0 0 86 30" preserveAspectRatio="none" aria-hidden="true">
      <polyline
        points={points}
        fill="none"
        stroke={type === 'fees' ? '#87a9eb' : '#70c5a3'}
        strokeWidth="2"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}
