import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Mic, MapPin, Wheat, Thermometer, Droplets, MessageSquare } from 'lucide-react';
import { advisoryApi, convApi, farmerApi, weatherApi } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useLang } from '../context/LangContext';
import DataBadge from '../components/DataBadge';
import { Spinner } from '../components/UI';

export default function Dashboard() {
  const { farmer } = useAuth();
  const { t } = useLang();
  const [state, setState] = useState({ loading: true });

  useEffect(() => {
    Promise.allSettled([farmerApi.farms(), weatherApi.current(), convApi.list(), advisoryApi.list()]).then(([farms, weather, convs, adv]) =>
      setState({ loading: false, farms: farms.value || [], weather: weather.value, weatherErr: weather.reason, convs: convs.value || [], adv: adv.value || [] }));
  }, []);

  const crops = [...new Set((state.farms || []).flatMap((f) => f.crops.map((c) => c.name)))];
  const w = state.weather;
  return (
    <div className="grid gap-5">
      <section className="rounded-3xl bg-paddy text-white p-6 flex flex-wrap items-center justify-between gap-4">
        <div>
          <p className="text-white/80">{t('hello')},</p>
          <h1 className="font-display text-3xl !text-white">{farmer.name}</h1>
          <p className="mt-1 flex items-center gap-1 text-white/85"><MapPin size={16} />{[farmer.village, farmer.district, farmer.state].filter(Boolean).join(', ') || '—'}</p>
        </div>
        <Link to="/app/assistant" className="btn btn-accent text-lg"><Mic size={22} />{t('tapToSpeak')}</Link>
      </section>

      {state.loading ? <Spinner /> : (
        <div className="grid md:grid-cols-2 gap-5">
          <section className="card">
            <h2 className="text-xl font-bold mb-2">{t('weather')}</h2>
            {w ? (<>
              <p className="flex flex-wrap items-center gap-4 text-2xl font-bold">
                <span className="flex items-center gap-1"><Thermometer />{w.temperatureC != null ? Math.round(w.temperatureC) + '°C' : '—'}</span>
                <span className="flex items-center gap-1"><Droplets />{w.humidity != null ? w.humidity + '%' : '—'}</span>
                <span className="text-base font-normal text-ink/70">{w.location}</span>
              </p>
              {w.warnings?.length > 0 && <ul className="mt-2 text-soil list-disc pl-5">{w.warnings.slice(0, 2).map((x) => <li key={x}>{x}</li>)}</ul>}
              <div className="mt-3"><DataBadge source={w.source} time={w.observedAt} stale={w.stale} /></div>
            </>) : <p className="text-ink/70">{state.weatherErr?.message || '—'} <Link className="underline text-paddy font-bold" to="/app/profile">{t('profile')}</Link></p>}
          </section>

          <section className="card">
            <h2 className="text-xl font-bold mb-2">{t('crops')}</h2>
            {crops.length ? <ul className="flex flex-wrap gap-2">{crops.map((c) => <li key={c} className="inline-flex items-center gap-1 rounded-full bg-paddy-soft text-paddy-dark font-bold px-3 py-1"><Wheat size={16} />{c}</li>)}</ul>
              : <p className="text-ink/70">— <Link className="underline text-paddy font-bold" to="/app/profile">{t('add')}</Link></p>}
          </section>

          <section className="card">
            <h2 className="text-xl font-bold mb-2">{t('recent')}</h2>
            {state.convs.length ? <ul className="divide-y divide-paddy/10">{state.convs.slice(0, 5).map((c) => (
              <li key={c.id}><Link className="flex items-center gap-2 py-2 hover:text-paddy" to={`/app/assistant?c=${c.id}`}><MessageSquare size={16} className="shrink-0" /><span className="truncate">{c.title}</span></Link></li>))}</ul> : <p className="text-ink/70">—</p>}
          </section>

          <section className="card">
            <h2 className="text-xl font-bold mb-2">{t('advisories')}</h2>
            {state.adv.length ? <ul className="flex flex-col gap-2">{state.adv.slice(0, 3).map((a) => (
              <li key={a.id}><p className="font-bold">{a.title}</p><p className="text-sm text-ink/70 line-clamp-2">{a.body}</p></li>))}</ul> : <p className="text-ink/70">—</p>}
          </section>
        </div>
      )}
    </div>
  );
}
