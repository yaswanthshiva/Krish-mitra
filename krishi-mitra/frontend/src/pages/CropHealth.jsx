import { useEffect, useRef, useState } from 'react';
import { Camera, Search, ShieldAlert } from 'lucide-react';
import { cropApi } from '../api/client';
import { useLang } from '../context/LangContext';
import SourceList from '../components/SourceList';
import { ErrorBox, Field, PageTitle, Spinner } from '../components/UI';

const STAGES = ['Seedling', 'Vegetative', 'Flowering', 'Fruiting / grain filling', 'Harvest'];
const SYMPTOMS = ['Yellow leaves', 'Brown spots on leaves', 'Leaf curling', 'Wilting', 'Holes in leaves', 'White powdery coating', 'Stunted growth', 'Fruit or boll rot', 'Insects visible'];

export default function CropHealth() {
  const { lang, t } = useLang();
  const [crops, setCrops] = useState([]);
  const [crop, setCrop] = useState('');
  const [stage, setStage] = useState('');
  const [picked, setPicked] = useState([]);
  const [desc, setDesc] = useState('');
  const [file, setFile] = useState(null);
  const [preview, setPreview] = useState(null);
  const [busy, setBusy] = useState(false);
  const [res, setRes] = useState(null);
  const [err, setErr] = useState(null);
  const fileRef = useRef();

  useEffect(() => { cropApi.list().then((l) => { setCrops(l); setCrop(l[0]?.name || ''); }).catch(setErr); }, []);
  useEffect(() => { if (!file) return setPreview(null); const u = URL.createObjectURL(file); setPreview(u); return () => URL.revokeObjectURL(u); }, [file]);

  const toggle = (s) => setPicked((p) => (p.includes(s) ? p.filter((x) => x !== s) : [...p, s]));

  const submit = async (e) => {
    e.preventDefault(); setBusy(true); setErr(null); setRes(null);
    try {
      if (file) {
        const f = new FormData();
        f.append('image', file); f.append('crop', crop); f.append('language', lang);
        if (stage) f.append('growthStage', stage);
        const d = [...picked, desc].filter(Boolean).join('. ');
        if (d) f.append('description', d);
        setRes(await cropApi.upload(f));
      } else {
        setRes(await cropApi.analyze({ crop, growthStage: stage || null, symptoms: picked, description: desc, language: lang }));
      }
    } catch (x) { setErr(x); } finally { setBusy(false); }
  };

  return (
    <div className="grid lg:grid-cols-2 gap-6">
      <div>
        <PageTitle sub="Describe what you see. You get possible causes with sources, not a confirmed diagnosis.">{t('crop')}</PageTitle>
        <form onSubmit={submit} className="card flex flex-col gap-4">
          <div className="grid grid-cols-2 gap-3">
            <Field label={t('crops')}><select className="input" value={crop} onChange={(e) => setCrop(e.target.value)}>{crops.map((c) => <option key={c.code}>{c.name}</option>)}</select></Field>
            <Field label="Growth stage"><select className="input" value={stage} onChange={(e) => setStage(e.target.value)}><option value="">—</option>{STAGES.map((s) => <option key={s}>{s}</option>)}</select></Field>
          </div>
          <fieldset>
            <legend className="label">What do you see?</legend>
            <div className="flex flex-wrap gap-2">
              {SYMPTOMS.map((s) => (
                <button type="button" key={s} onClick={() => toggle(s)} aria-pressed={picked.includes(s)}
                  className={`rounded-full border-2 px-3 py-1.5 font-bold ${picked.includes(s) ? 'bg-paddy text-white border-paddy' : 'bg-white text-paddy border-paddy/30'}`}>{s}</button>
              ))}
            </div>
          </fieldset>
          <Field label="Tell us more (any language)"><textarea className="input" rows={3} value={desc} onChange={(e) => setDesc(e.target.value)} maxLength={1000} /></Field>
          <div>
            <input ref={fileRef} type="file" accept="image/jpeg,image/png,image/webp" capture="environment" className="hidden" onChange={(e) => setFile(e.target.files[0] || null)} />
            <button type="button" className="btn btn-ghost" onClick={() => fileRef.current.click()}><Camera size={20} />{file ? file.name : 'Add a photo (optional)'}</button>
            {preview && <img src={preview} alt="Selected crop" className="mt-3 max-h-48 rounded-xl border" />}
          </div>
          <ErrorBox error={err} t={t} />
          <button className="btn btn-primary" disabled={busy || !crop}><Search size={20} />{t('analyze')}</button>
        </form>
      </div>

      <div>
        {busy && <Spinner label={t('thinking')} />}
        {res && (
          <article className="card" aria-live="polite">
            <h2 className="text-xl font-bold mb-2">{res.status === 'OK' ? 'Possible causes' : 'No reliable guidance found'}</h2>
            {res.visualObservations && <p className="mb-3 rounded-xl bg-soil-soft p-3 text-sm"><b>From your photo:</b> {res.visualObservations}</p>}
            <p className="whitespace-pre-line">{res.summary}</p>
            <SourceList sources={res.sources} />
            <p className="mt-4 flex gap-2 rounded-xl bg-turmeric/20 p-3 text-sm"><ShieldAlert size={18} className="shrink-0 mt-0.5" />{res.disclaimer}</p>
          </article>
        )}
      </div>
    </div>
  );
}
