import { Volume2, Square } from 'lucide-react';
import SourceList from './SourceList';
import { useLang } from '../context/LangContext';

export default function ChatBubble({ msg, onReplay, playing }) {
  const { t } = useLang();
  const user = msg.role === 'USER';
  return (
    <div className={`flex ${user ? 'justify-end' : 'justify-start'}`}>
      <div className={`max-w-[92%] md:max-w-[75%] rounded-2xl px-4 py-3 ${user ? 'bg-paddy text-white rounded-br-sm' : 'bg-white border border-paddy/15 rounded-bl-sm'}`}>
        {msg.simulated && <p className="mb-1 inline-block rounded bg-red-600 text-white text-xs font-bold px-2 py-0.5">{t('simulated')}</p>}
        <p className="whitespace-pre-line">{msg.text}</p>
        {!user && msg.warnings?.length > 0 && <p className="mt-2 text-sm text-soil">{msg.warnings.join(' ')}</p>}
        {!user && <SourceList sources={msg.sources} />}
        {!user && (
          <button onClick={() => onReplay(msg)} className="mt-2 inline-flex items-center gap-1 rounded-lg bg-paddy-soft text-paddy font-bold px-3 py-1.5 text-sm">
            {playing ? <Square size={14} /> : <Volume2 size={16} />}{t('replay')}
          </button>
        )}
      </div>
    </div>
  );
}
