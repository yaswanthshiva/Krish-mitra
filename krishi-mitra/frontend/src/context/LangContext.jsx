import { createContext, useContext, useEffect, useState, useCallback } from 'react';
import { STRINGS } from '../i18n/strings';

const Ctx = createContext(null);
export const useLang = () => useContext(Ctx);

export function LangProvider({ children }) {
  const [lang, setLangState] = useState(localStorage.getItem('km_lang') || 'te');
  const setLang = useCallback((l) => { localStorage.setItem('km_lang', l); setLangState(l); }, []);
  useEffect(() => { document.documentElement.lang = lang; }, [lang]);
  const t = useCallback((k) => STRINGS[lang]?.[k] ?? STRINGS.en[k] ?? k, [lang]);
  return <Ctx.Provider value={{ lang, setLang, t }}>{children}</Ctx.Provider>;
}
