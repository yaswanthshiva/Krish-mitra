import { useEffect, useState } from 'react';
import { Plus } from 'lucide-react';
import { farmerApi } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useLang } from '../context/LangContext';
import LanguageSelector from '../components/LanguageSelector';
import { ErrorBox, Field, PageTitle } from '../components/UI';

const IRRIGATION = ['Rainfed', 'Borewell', 'Canal', 'Drip', 'Sprinkler', 'Tank / pond'];

export default function Profile() {
  const { farmer, setFarmer } = useAuth();
  const { setLang, t } = useLang();
  const [p, setP] = useState({ ...farmer });
  const [farms, setFarms] = useState([]);
  const [nf, setNf] = useState({ name: '', landAreaAcres: '', irrigationMethod: 'Rainfed', village: '', district: '' });
  const [cropForm, setCropForm] = useState({});
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState(null);

  useEffect(() => { farmerApi.farms().then(setFarms).catch(setErr); }, []);
  const run = async (fn) => { setErr(null); setMsg(''); try { await fn(); setMsg('✓'); } catch (e) { setErr(e); } };

  const saveProfile = (e) => { e.preventDefault(); run(async () => {
    const u = await farmerApi.update({ name: p.name, village: p.village, district: p.district, state: p.state, preferredLanguage: p.preferredLanguage });
    setFarmer(u); setLang(u.preferredLanguage);
  }); };
  const addFarm = (e) => { e.preventDefault(); run(async () => {
    const f = await farmerApi.addFarm({ ...nf, landAreaAcres: nf.landAreaAcres ? Number(nf.landAreaAcres) : null });
    setFarms([...farms, f]); setNf({ name: '', landAreaAcres: '', irrigationMethod: 'Rainfed', village: '', district: '' });
  }); };
  const addCrop = (farmId) => (e) => { e.preventDefault(); const c = cropForm[farmId]; if (!c?.name) return; run(async () => {
    const f = await farmerApi.addCrop(farmId, { name: c.name, growthStage: c.stage || null });
    setFarms(farms.map((x) => (x.id === farmId ? f : x))); setCropForm({ ...cropForm, [farmId]: {} });
  }); };

  return (
    <div className="grid lg:grid-cols-2 gap-6">
      <div>
        <PageTitle>{t('profile')}</PageTitle>
        <form onSubmit={saveProfile} className="card flex flex-col gap-3">
          <Field label={t('name')}><input className="input" value={p.name || ''} onChange={(e) => setP({ ...p, name: e.target.value })} /></Field>
          <Field label={t('mobile')}><input className="input bg-mist" value={p.mobile} disabled /></Field>
          <div className="grid grid-cols-3 gap-3">
            <Field label={t('village')}><input className="input" value={p.village || ''} onChange={(e) => setP({ ...p, village: e.target.value })} /></Field>
            <Field label={t('district')}><input className="input" value={p.district || ''} onChange={(e) => setP({ ...p, district: e.target.value })} /></Field>
            <Field label={t('state')}><input className="input" value={p.state || ''} onChange={(e) => setP({ ...p, state: e.target.value })} /></Field>
          </div>
          <div><span className="label">{t('language')}</span><LanguageSelector value={p.preferredLanguage} onChange={(l) => setP({ ...p, preferredLanguage: l })} /></div>
          <ErrorBox error={err} t={t} />
          <button className="btn btn-primary">{t('save')} {msg}</button>
        </form>
      </div>

      <div className="flex flex-col gap-5">
        <PageTitle>{t('farm')}</PageTitle>
        {farms.map((f) => (
          <section key={f.id} className="card">
            <h2 className="text-xl font-bold">{f.name}</h2>
            <p className="text-ink/70">{[f.landAreaAcres && `${f.landAreaAcres} acres`, f.irrigationMethod, f.district].filter(Boolean).join(' · ')}</p>
            <ul className="my-2 flex flex-wrap gap-2">{f.crops.map((c) => <li key={c.id} className="rounded-full bg-paddy-soft text-paddy-dark font-bold px-3 py-1">{c.name}{c.growthStage ? ` (${c.growthStage})` : ''}</li>)}</ul>
            <form onSubmit={addCrop(f.id)} className="flex gap-2">
              <input className="input" placeholder={t('crops')} value={cropForm[f.id]?.name || ''} onChange={(e) => setCropForm({ ...cropForm, [f.id]: { ...cropForm[f.id], name: e.target.value } })} />
              <button className="btn btn-ghost" aria-label={t('add')}><Plus size={20} /></button>
            </form>
          </section>
        ))}
        <form onSubmit={addFarm} className="card flex flex-col gap-3">
          <h2 className="text-lg font-bold">{t('add')} {t('farm').toLowerCase()}</h2>
          <Field label={t('name')}><input className="input" required value={nf.name} onChange={(e) => setNf({ ...nf, name: e.target.value })} /></Field>
          <div className="grid grid-cols-2 gap-3">
            <Field label="Acres"><input className="input" type="number" min="0" step="0.1" value={nf.landAreaAcres} onChange={(e) => setNf({ ...nf, landAreaAcres: e.target.value })} /></Field>
            <Field label="Irrigation"><select className="input" value={nf.irrigationMethod} onChange={(e) => setNf({ ...nf, irrigationMethod: e.target.value })}>{IRRIGATION.map((i) => <option key={i}>{i}</option>)}</select></Field>
          </div>
          <Field label={t('district')}><input className="input" value={nf.district} onChange={(e) => setNf({ ...nf, district: e.target.value })} /></Field>
          <button className="btn btn-primary"><Plus size={20} />{t('add')}</button>
        </form>
      </div>
    </div>
  );
}
