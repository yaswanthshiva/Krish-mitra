import { useEffect, useState } from 'react';
import { Bar, BarChart, CartesianGrid, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { Droplets, Thermometer, TriangleAlert } from 'lucide-react';
import { weatherApi } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useLang } from '../context/LangContext';
import DataBadge from '../components/DataBadge';
import SourceList from '../components/SourceList';
import { ErrorBox, PageTitle, Spinner } from '../components/UI';

export default function Weather() {
  const { farmer } = useAuth();
  const { lang, t } = useLang();
  const [district, setDistrict] = useState(farmer.district || '');
  const [data, setData] = useState(null);
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState(null);

  const load = async (d) => {
    setBusy(true); setErr(null);
    try { setData(await weatherApi.advisory(d || undefined, undefined, lang)); } catch (x) { setErr(x); setData(null); } finally { setBusy(false); }
  };
  useEffect(() => { load(district); /* eslint-disable-next-line */ }, [lang]);

  const r = data?.report;
  const days = (r?.days || []).map((d) => ({ day: d.date.slice(5), rain: d.rainMm ?? 0, max: d.tMax, min: d.tMin }));
  return (
    <div>
      <PageTitle>{t('weather')}</PageTitle>
      <form className="flex gap-2 mb-4 max-w-md" onSubmit={(e) => { e.preventDefault(); load(district); }}>
        <input className="input" value={district} onChange={(e) => setDistrict(e.target.value)} placeholder={t('district')} aria-label={t('district')} />
        <button className="btn btn-primary">OK</button>
      </form>
      {busy && <Spinner />}
      <ErrorBox error={err} t={t} />
      {r && (
        <div className="grid lg:grid-cols-2 gap-5">
          <section className="card">
            <h2 className="text-xl font-bold">{r.location}</h2>
            <p className="my-2 flex flex-wrap gap-5 text-3xl font-bold">
              <span className="flex items-center gap-1"><Thermometer />{r.temperatureC != null ? Math.round(r.temperatureC) + '°C' : '—'}</span>
              <span className="flex items-center gap-1"><Droplets />{r.humidity != null ? r.humidity + '%' : '—'}</span>
            </p>
            <DataBadge source={r.source} time={r.observedAt} stale={r.stale} />
            {r.warnings.length > 0 && (
              <ul className="mt-3 rounded-xl bg-turmeric/20 p-3 flex flex-col gap-1">
                {r.warnings.map((w) => <li key={w} className="flex gap-2"><TriangleAlert size={18} className="shrink-0 mt-1" />{w}</li>)}
              </ul>
            )}
            <p className="mt-3 text-sm text-ink/60">{r.note}</p>
          </section>
          <section className="card">
            <h2 className="text-xl font-bold mb-2">Rain (mm)</h2>
            <div className="h-44"><ResponsiveContainer><BarChart data={days}><CartesianGrid strokeDasharray="3 3" vertical={false} /><XAxis dataKey="day" /><YAxis /><Tooltip /><Bar dataKey="rain" fill="#1F5B3A" radius={[6, 6, 0, 0]} /></BarChart></ResponsiveContainer></div>
            <h2 className="text-xl font-bold mt-3 mb-2">Temperature (°C)</h2>
            <div className="h-40"><ResponsiveContainer><LineChart data={days}><CartesianGrid strokeDasharray="3 3" vertical={false} /><XAxis dataKey="day" /><YAxis domain={['dataMin - 2', 'dataMax + 2']} /><Tooltip /><Line dataKey="max" stroke="#E5A117" strokeWidth={3} dot /><Line dataKey="min" stroke="#6B4A2B" strokeWidth={3} dot /></LineChart></ResponsiveContainer></div>
          </section>
          <section className="card lg:col-span-2">
            <h2 className="text-xl font-bold mb-2">Agricultural advisory</h2>
            <p className="whitespace-pre-line">{data.advisory}</p>
            <SourceList sources={data.sources} />
          </section>
        </div>
      )}
    </div>
  );
}
