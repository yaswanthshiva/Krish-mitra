import { LANGS } from '../i18n/strings';
import { useLang } from '../context/LangContext';

export default function LanguageSelector({ value, onChange, compact = false }) {
  const { lang, setLang, t } = useLang();
  const v = value ?? lang;
  const set = onChange ?? setLang;
  return (
    <div role="radiogroup" aria-label={t('language')} className="inline-flex rounded-xl border-2 border-paddy/25 bg-white p-1 gap-1">
      {LANGS.map((l) => (
        <button key={l.code} role="radio" aria-checked={v === l.code} onClick={() => set(l.code)}
          className={`rounded-lg px-3 ${compact ? 'py-1 text-sm' : 'py-2'} font-bold transition-colors ${v === l.code ? 'bg-paddy text-white' : 'text-paddy hover:bg-paddy-soft'}`}>
          {l.label}
        </button>
      ))}
    </div>
  );
}
