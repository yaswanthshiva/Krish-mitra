import { NavLink, useNavigate } from 'react-router-dom';
import { Home, Mic, Sprout, CloudSun, Store, Landmark, User, LogOut } from 'lucide-react';
import Logo from './Logo';
import LanguageSelector from './LanguageSelector';
import { useAuth } from '../context/AuthContext';
import { useLang } from '../context/LangContext';

const NAV = [
  { to: '/app', end: true, icon: Home, key: 'home' },
  { to: '/app/assistant', icon: Mic, key: 'assistant' },
  { to: '/app/crop', icon: Sprout, key: 'crop' },
  { to: '/app/weather', icon: CloudSun, key: 'weather' },
  { to: '/app/market', icon: Store, key: 'market' },
  { to: '/app/schemes', icon: Landmark, key: 'schemes' },
  { to: '/app/profile', icon: User, key: 'profile' },
];

export default function Layout({ children }) {
  const { logout } = useAuth();
  const { t } = useLang();
  const nav = useNavigate();
  const link = ({ isActive }) => `flex items-center gap-2 rounded-xl px-3 py-2 font-bold ${isActive ? 'bg-turmeric text-ink' : 'text-white/90 hover:bg-white/10'}`;
  return (
    <div className="min-h-screen pb-24 md:pb-0">
      <header className="bg-paddy text-white">
        <div className="mx-auto max-w-6xl px-4 py-3 flex items-center gap-4 justify-between">
          <Logo light />
          <nav className="hidden md:flex gap-1" aria-label="Main">
            {NAV.map(({ to, end, icon: I, key }) => <NavLink key={to} to={to} end={end} className={link}><I size={18} />{t(key)}</NavLink>)}
          </nav>
          <div className="flex items-center gap-2">
            <LanguageSelector compact />
            <button className="rounded-xl p-2 hover:bg-white/10" aria-label={t('logout')} title={t('logout')} onClick={() => { logout(); nav('/'); }}><LogOut size={20} /></button>
          </div>
        </div>
      </header>
      <main className="mx-auto max-w-6xl px-4 py-6">{children}</main>
      <nav className="md:hidden fixed bottom-0 inset-x-0 bg-white border-t-2 border-paddy/15 grid grid-cols-7 z-20" aria-label="Main">
        {NAV.map(({ to, end, icon: I, key }) => (
          <NavLink key={to} to={to} end={end} aria-label={t(key)}
            className={({ isActive }) => `flex flex-col items-center py-2 text-[11px] leading-tight ${isActive ? 'text-paddy font-bold' : 'text-ink/60'}`}>
            {({ isActive }) => (<><span className={`rounded-full p-1.5 ${isActive ? 'bg-turmeric' : ''}`}><I size={20} /></span><span className="truncate max-w-full px-0.5">{t(key)}</span></>)}
          </NavLink>
        ))}
      </nav>
    </div>
  );
}
