import { Link } from 'react-router-dom';
import { Mic, Sprout, CloudSun, Store, Landmark, Languages } from 'lucide-react';
import Logo from '../components/Logo';
import LanguageSelector from '../components/LanguageSelector';
import { useLang } from '../context/LangContext';
import { useAuth } from '../context/AuthContext';

const FEATURES = [
  { icon: Mic, title: 'Speak, don\u2019t type', text: 'Ask in Telugu, Hindi or English. Answers are read back to you.' },
  { icon: Sprout, title: 'Crop problems', text: 'Possible causes for paddy, cotton, tomato, chilli and maize, with the source shown.' },
  { icon: CloudSun, title: 'Local weather', text: 'Rain and heat outlook for your district, with the time it was fetched.' },
  { icon: Store, title: 'Mandi prices', text: 'Latest reported prices with the date, never old data passed off as today\u2019s.' },
  { icon: Landmark, title: 'Government schemes', text: 'PM-KISAN, crop insurance and more: who can apply and what you need.' },
];

export default function Landing() {
  const { t } = useLang();
  const { farmer } = useAuth();
  return (
    <div>
      <header className="bg-paddy">
        <div className="mx-auto max-w-6xl px-4 py-3 flex items-center justify-between gap-3">
          <Logo light />
          <div className="flex items-center gap-2">
            <LanguageSelector compact />
            {farmer ? <Link className="btn btn-accent" to="/app">{t('home')}</Link> : <Link className="btn btn-accent" to="/login">{t('login')}</Link>}
          </div>
        </div>
      </header>

      <section className="bg-paddy text-white">
        <div className="mx-auto max-w-6xl px-4 pt-8 pb-16 grid md:grid-cols-2 gap-10 items-center">
          <div>
            <h1 className="font-display text-4xl md:text-6xl font-bold !text-white leading-tight">{t('appName')}</h1>
            <p className="mt-4 text-xl text-white/90 max-w-prose">{t('tagline')}</p>
            <div className="mt-7 flex flex-wrap gap-3">
              <Link to={farmer ? '/app/assistant' : '/register'} className="btn btn-accent text-lg"><Mic size={22} />{t('getStarted')}</Link>
              {!farmer && <Link to="/login" className="btn bg-white/10 text-white border-2 border-white/40 hover:bg-white/20">{t('login')}</Link>}
            </div>
            <p className="mt-6 flex items-center gap-2 text-white/80"><Languages size={18} />తెలుగు · हिन्दी · English</p>
          </div>

          {/* Illustrative sample, labelled as such: what a conversation looks like. */}
          <figure className="bg-white text-ink rounded-3xl p-5 shadow-xl" aria-label="Example conversation">
            <figcaption className="text-xs font-bold text-soil mb-3">Example conversation</figcaption>
            <div className="flex justify-end"><p className="bg-paddy text-white rounded-2xl rounded-br-sm px-4 py-3 max-w-[85%]">నా పత్తి ఆకులు పసుపు రంగులోకి మారుతున్నాయి. ఏం చేయాలి?</p></div>
            <div className="mt-3 flex"><p className="bg-mist border border-paddy/15 rounded-2xl rounded-bl-sm px-4 py-3 max-w-[90%]">
              ఆకులు పసుపు రంగులోకి మారడానికి కొన్ని కారణాలు ఉండవచ్చు. పాత ఆకులా లేక కొత్త ఆకులా ముందు పసుపు అవుతున్నాయో చూడండి, ఆకుల కింద తెల్లదోమ ఉందో పరిశీలించండి.
            </p></div>
            <p className="mt-3 text-sm text-ink/60">Crop agent + weather agent · sources shown · read aloud in Telugu</p>
          </figure>
        </div>
      </section>

      <section className="mx-auto max-w-6xl px-4 py-12">
        <ul className="grid sm:grid-cols-2 lg:grid-cols-3 gap-4">
          {FEATURES.map(({ icon: I, title, text }) => (
            <li key={title} className="card flex gap-3">
              <span className="shrink-0 w-11 h-11 rounded-xl bg-paddy-soft text-paddy flex items-center justify-center"><I size={22} /></span>
              <div><h2 className="text-lg font-bold">{title}</h2><p className="text-ink/75">{text}</p></div>
            </li>
          ))}
        </ul>
        <p className="mt-8 text-sm text-ink/60 max-w-prose">
          Krishi Mitra gives guidance on possible causes and official information. It does not replace your agriculture officer or Krishi Vigyan Kendra.
        </p>
      </section>
    </div>
  );
}
