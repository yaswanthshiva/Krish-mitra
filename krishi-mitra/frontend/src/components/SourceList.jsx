import { BookOpen, ExternalLink } from 'lucide-react';
import { useLang } from '../context/LangContext';

export default function SourceList({ sources }) {
  const { t } = useLang();
  if (!sources?.length) return null;
  return (
    <div className="mt-3">
      <p className="text-sm font-bold text-soil flex items-center gap-1"><BookOpen size={15} />{t('sources')}</p>
      <ul className="mt-1 flex flex-col gap-1">
        {sources.map((s, i) => (
          <li key={i} className="text-sm text-ink/80">
            {s.url ? <a className="underline inline-flex items-center gap-1" href={s.url} target="_blank" rel="noreferrer noopener">{s.title}<ExternalLink size={12} /></a> : s.title}
            {s.organization && <span className="text-ink/60"> — {s.organization}</span>}
          </li>
        ))}
      </ul>
    </div>
  );
}
