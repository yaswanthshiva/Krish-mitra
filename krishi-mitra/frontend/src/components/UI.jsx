import { Loader2, AlertTriangle } from 'lucide-react';

export const Spinner = ({ label }) => (
  <div role="status" className="flex items-center gap-2 text-paddy"><Loader2 className="animate-spin" size={22} />{label && <span>{label}</span>}</div>
);

export const ErrorBox = ({ error, t }) => {
  if (!error) return null;
  const msg = error.offline ? t('offline') : error.message || String(error);
  return (
    <div role="alert" className="flex gap-2 items-start rounded-xl border-2 border-red-300 bg-red-50 text-red-900 p-3">
      <AlertTriangle size={20} className="mt-1 shrink-0" /><span>{msg}</span>
    </div>
  );
};

export const Field = ({ label, children }) => (
  <label className="block"><span className="label">{label}</span>{children}</label>
);

export const PageTitle = ({ children, sub }) => (
  <header className="mb-5"><h1 className="text-3xl font-bold">{children}</h1>{sub && <p className="text-ink/70">{sub}</p>}</header>
);
