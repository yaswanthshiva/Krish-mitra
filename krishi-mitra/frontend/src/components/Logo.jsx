export default function Logo({ light = false }) {
  const c = light ? '#fff' : '#1F5B3A';
  return (
    <span className="inline-flex items-center gap-2 font-display font-bold text-xl" style={{ color: c }}>
      <svg width="30" height="30" viewBox="0 0 32 32" aria-hidden="true">
        <circle cx="16" cy="16" r="15" fill={light ? '#E5A117' : '#1F5B3A'} />
        <path d="M16 26V11M16 11c-3 0-5-2-5-5 3 0 5 2 5 5zm0 0c3 0 5-2 5-5-3 0-5 2-5 5zm0 7c-3 0-5-2-5-5 3 0 5 2 5 5zm0 0c3 0 5-2 5-5-3 0-5 2-5 5z" stroke={light ? '#1C2A22' : '#fff'} strokeWidth="1.8" fill="none" strokeLinecap="round" />
      </svg>
      Krishi Mitra
    </span>
  );
}
