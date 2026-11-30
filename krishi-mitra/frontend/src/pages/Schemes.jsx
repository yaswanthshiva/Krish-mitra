import { useEffect, useState } from 'react';
import { ExternalLink, Search } from 'lucide-react';
import { schemeApi } from '../api/client';
import { useLang } from '../context/LangContext';
import { ErrorBox, PageTitle, Spinner } from '../components/UI';

export default function Schemes() {
  const { t } = useLang();
  const [q, setQ] = useState('');
  const [list, setList] = useState(null);
  const [err, setErr] = useState(null);
  const load = (query) => schemeApi.list(query || undefined).then(setList).catch(setErr);
  useEffect(() => { load(''); }, []);

  return (
    <div>
      <PageTitle sub="Summaries of official scheme information. Always confirm current rules on the official website before applying.">{t('schemes')}</PageTitle>
      <form className="flex gap-2 max-w-md mb-5" onSubmit={(e) => { e.preventDefault(); load(q); }}>
        <input className="input" value={q} onChange={(e) => setQ(e.target.value)} placeholder="PM-KISAN, insurance…" aria-label="Search schemes" />
        <button className="btn btn-primary" aria-label="Search"><Search size={20} /></button>
      </form>
      <ErrorBox error={err} t={t} />
      {!list && !err && <Spinner />}
      <div className="grid md:grid-cols-2 gap-5">
        {list?.map((s) => (
          <article key={s.id} className="card">
            <h2 className="text-xl font-bold">{s.name}</h2>
            <p className="mt-1">{s.description}</p>
            <dl className="mt-3 grid gap-2 text-[15px]">
              <div><dt className="font-bold text-soil">Eligibility</dt><dd>{s.eligibility}</dd></div>
              <div><dt className="font-bold text-soil">Documents</dt><dd>{s.documents}</dd></div>
              <div><dt className="font-bold text-soil">How to apply</dt><dd>{s.procedure}</dd></div>
            </dl>
            {s.officialUrl && <a className="btn btn-ghost mt-4" href={s.officialUrl} target="_blank" rel="noreferrer noopener">Official site<ExternalLink size={16} /></a>}
          </article>
        ))}
        {list?.length === 0 && <p>No schemes match your search.</p>}
      </div>
    </div>
  );
}
