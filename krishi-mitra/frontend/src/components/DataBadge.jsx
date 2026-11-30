import { Clock, FlaskConical, Archive } from 'lucide-react';
import { useLang } from '../context/LangContext';

/** Shows where data came from, when, and whether it is simulated or a saved copy. Never hide these. */
export default function DataBadge({ source, time, simulated, stale }) {
  const { t } = useLang();
  return (
    <div className="flex flex-wrap gap-2 text-sm">
      {simulated && <span className="inline-flex items-center gap-1 rounded-full bg-red-600 text-white font-bold px-3 py-1"><FlaskConical size={14} />{t('simulated')}</span>}
      {stale && !simulated && <span className="inline-flex items-center gap-1 rounded-full bg-soil text-white font-bold px-3 py-1"><Archive size={14} />{t('saved')}</span>}
      {source && <span className="rounded-full bg-paddy-soft px-3 py-1 text-paddy-dark font-bold">{source}</span>}
      {time && !simulated && <span className="inline-flex items-center gap-1 rounded-full bg-soil-soft px-3 py-1 text-soil"><Clock size={14} />{time}</span>}
    </div>
  );
}
