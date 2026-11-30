import { Mic, Square, Loader2 } from 'lucide-react';

/** The one loud element of the interface: a large turmeric microphone with rings that pulse while recording. */
export default function MicButton({ state, onClick, label }) {
  const recording = state === 'recording';
  const busy = state === 'busy';
  return (
    <div className="relative inline-flex items-center justify-center w-40 h-40">
      {recording && <><span className="mic-ring absolute inset-0 rounded-full bg-turmeric" /><span className="mic-ring absolute inset-0 rounded-full bg-turmeric" style={{ animationDelay: '.6s' }} /></>}
      <button onClick={onClick} disabled={busy} aria-label={label} aria-pressed={recording}
        className={`relative w-32 h-32 rounded-full flex items-center justify-center shadow-lg border-4 border-white transition-transform active:scale-95 disabled:opacity-70 ${recording ? 'bg-red-600 text-white' : 'bg-turmeric text-ink hover:bg-turmeric-dark'}`}>
        {busy ? <Loader2 size={52} className="animate-spin" /> : recording ? <Square size={44} fill="currentColor" /> : <Mic size={56} />}
      </button>
    </div>
  );
}
