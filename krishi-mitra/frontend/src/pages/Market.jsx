import { useEffect, useState } from 'react';
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { cropApi, marketApi } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useLang } from '../context/LangContext';
import DataBadge from '../components/DataBadge';
import { ErrorBox, Field, PageTitle, Spinner } from '../components/UI';

export default function Market() {
  const { farmer } = useAuth();
  const { t } = useLang();
  const [crops, setCrops] = useState([]);
  const [crop, setCrop] = useState('Cotton');
  const [state, setState] = useState(farmer.state || '');
  const [rep, setRep] = useState(null);
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState(null);

  useEffect(() => { cropApi.list().then(setCrops).catch(() => {}); }, []);
  const load = async () => {
    setBusy(true); setErr(null);
    try { setRep(await marketApi.prices(crop, state || undefined)); } catch (x) { setErr(x); setRep(null); } finally { setBusy(false); }
  };
  useEffect(() => { load(); /* eslint-disable-next-line */ }, [crop]);

  const latest = rep?.rows?.[0]?.reportedDate;
  const chart = (rep?.rows || []).slice(0, 8).map((r) => ({ market: r.market, modal: r.modal ?? 0 }));
  return (
    <div>
      <PageTitle sub="Rupees per quintal, as reported to AGMARKNET.">{t('market')}</PageTitle>
      <form className="grid sm:grid-cols-[1fr_1fr_auto] gap-3 max-w-2xl mb-5" onSubmit={(e) => { e.preventDefault(); load(); }}>
        <Field label={t('crops')}><select className="input" value={crop} onChange={(e) => setCrop(e.target.value)}>{(crops.length ? crops : [{ name: 'Cotton', code: 'c' }]).map((c) => <option key={c.code}>{c.name}</option>)}</select></Field>
        <Field label={t('state')}><input className="input" value={state} onChange={(e) => setState(e.target.value)} /></Field>
        <button className="btn btn-primary self-end">OK</button>
      </form>
      {busy && <Spinner />}
      <ErrorBox error={err} t={t} />
      {rep && (
        <div className="grid gap-5">
          <section className="card">
            <DataBadge source={rep.source} time={latest ? `Latest report: ${latest}` : null} simulated={rep.simulated} stale={rep.cached} />
            {rep.note && <p className="mt-2 text-soil">{rep.note}</p>}
            <div className="mt-3 overflow-x-auto">
              <table className="w-full text-left min-w-[560px]">
                <thead><tr className="border-b-2 border-paddy/20 text-paddy-dark"><th className="py-2">Market</th><th>District</th><th>Date</th><th>Min</th><th>Max</th><th>Modal</th></tr></thead>
                <tbody>{rep.rows.slice(0, 20).map((r, i) => (
                  <tr key={i} className="border-b border-paddy/10"><td className="py-2 font-bold">{r.market}</td><td>{r.district}</td><td>{r.reportedDate}</td><td>{r.min ?? '—'}</td><td>{r.max ?? '—'}</td><td className="font-bold">{r.modal ?? '—'}</td></tr>))}</tbody>
              </table>
            </div>
          </section>
          <section className="card">
            <h2 className="text-xl font-bold mb-2">Modal price by market</h2>
            <div className="h-56"><ResponsiveContainer><BarChart data={chart}><CartesianGrid strokeDasharray="3 3" vertical={false} /><XAxis dataKey="market" tick={{ fontSize: 12 }} /><YAxis /><Tooltip /><Bar dataKey="modal" fill={rep.simulated ? '#B3B3B3' : '#1F5B3A'} radius={[6, 6, 0, 0]} /></BarChart></ResponsiveContainer></div>
          </section>
        </div>
      )}
    </div>
  );
}
