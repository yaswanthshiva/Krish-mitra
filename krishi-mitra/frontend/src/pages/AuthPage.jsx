import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useLang } from '../context/LangContext';
import Logo from '../components/Logo';
import LanguageSelector from '../components/LanguageSelector';
import { ErrorBox, Field } from '../components/UI';

export default function AuthPage({ mode }) {
  const reg = mode === 'register';
  const { login, register } = useAuth();
  const { t, lang } = useLang();
  const nav = useNavigate();
  const [f, setF] = useState({ name: '', mobile: '', password: '', village: '', district: '', state: '' });
  const [err, setErr] = useState(null);
  const [busy, setBusy] = useState(false);
  const set = (k) => (e) => setF({ ...f, [k]: e.target.value });

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true); setErr(null);
    try {
      await (reg ? register({ ...f, preferredLanguage: lang }) : login({ mobile: f.mobile, password: f.password }));
      nav('/app');
    } catch (x) { setErr(x); } finally { setBusy(false); }
  };

  return (
    <div className="min-h-screen bg-paddy flex items-center justify-center p-4">
      <div className="w-full max-w-md bg-white rounded-3xl p-6 shadow-xl">
        <div className="flex items-center justify-between mb-4"><Link to="/"><Logo /></Link><LanguageSelector compact /></div>
        <h1 className="text-2xl font-bold mb-4">{reg ? t('register') : t('login')}</h1>
        <form onSubmit={submit} className="flex flex-col gap-3">
          {reg && <Field label={t('name')}><input className="input" required value={f.name} onChange={set('name')} autoComplete="name" /></Field>}
          <Field label={t('mobile')}><input className="input" required inputMode="numeric" pattern="[6-9][0-9]{9}" maxLength={10} value={f.mobile} onChange={set('mobile')} autoComplete="tel" /></Field>
          <Field label={t('password')}><input className="input" required type="password" minLength={8} value={f.password} onChange={set('password')} autoComplete={reg ? 'new-password' : 'current-password'} /></Field>
          {reg && (<>
            <Field label={t('village')}><input className="input" value={f.village} onChange={set('village')} /></Field>
            <div className="grid grid-cols-2 gap-3">
              <Field label={t('district')}><input className="input" value={f.district} onChange={set('district')} /></Field>
              <Field label={t('state')}><input className="input" value={f.state} onChange={set('state')} placeholder="Telangana" /></Field>
            </div>
          </>)}
          <ErrorBox error={err} t={t} />
          <button className="btn btn-primary mt-1" disabled={busy}>{reg ? t('register') : t('login')}</button>
        </form>
        <p className="mt-4 text-center">
          {reg ? <Link className="underline text-paddy font-bold" to="/login">{t('login')}</Link> : <Link className="underline text-paddy font-bold" to="/register">{t('register')}</Link>}
        </p>
      </div>
    </div>
  );
}
