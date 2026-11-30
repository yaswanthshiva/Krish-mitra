import { useEffect, useRef, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Send, Trash2 } from 'lucide-react';
import { convApi, voiceApi } from '../api/client';
import { useLang } from '../context/LangContext';
import { useRecorder } from '../hooks/useRecorder';
import { useAudioPlayback } from '../hooks/useAudioPlayback';
import MicButton from '../components/MicButton';
import ChatBubble from '../components/ChatBubble';
import LanguageSelector from '../components/LanguageSelector';
import { ErrorBox } from '../components/UI';

export default function VoiceAssistant() {
  const { lang, setLang, t } = useLang();
  const [params] = useSearchParams();
  const rec = useRecorder();
  const player = useAudioPlayback();
  const [msgs, setMsgs] = useState([]);
  const [convId, setConvId] = useState(null);
  const [phase, setPhase] = useState('idle'); // idle | transcribing | thinking
  const [heard, setHeard] = useState('');
  const [text, setText] = useState('');
  const [error, setError] = useState(null);
  const [autoplay, setAutoplay] = useState(true);
  const [playingId, setPlayingId] = useState(null);
  const audioCache = useRef({});
  const endRef = useRef(null);

  useEffect(() => { endRef.current?.scrollIntoView({ behavior: 'smooth' }); }, [msgs, phase]);

  // Re-open an earlier conversation (?c=ID from the dashboard).
  useEffect(() => {
    const id = params.get('c');
    if (!id) return;
    convApi.get(id).then((c) => {
      setConvId(c.id);
      setMsgs(c.messages.map((m) => ({ id: m.id, role: m.role, text: m.content, simulated: m.simulatedData })));
    }).catch(setError);
  }, [params]);

  const speak = async (msg) => {
    if (playingId === msg.id && player.playing) { player.stop(); setPlayingId(null); return; }
    player.stop();
    setPlayingId(msg.id);
    try {
      let clips = audioCache.current[msg.id];
      if (!clips) { clips = (await voiceApi.synthesize(msg.text, msg.lang || lang)).audios; audioCache.current[msg.id] = clips; }
      await player.playClips(clips);
    } catch {
      // Server voice unavailable or blocked autoplay: fall back to the device's own voice if it has one.
      if (!player.speakFallback(msg.text, msg.lang || lang)) setError(new Error('Could not play audio. You can still read the answer.'));
    } finally { setPlayingId(null); }
  };

  const ask = async (question, language) => {
    setError(null);
    setMsgs((m) => [...m, { id: 'u' + Date.now(), role: 'USER', text: question }]);
    setPhase('thinking');
    try {
      const r = await voiceApi.chat({ text: question, language, conversationId: convId });
      setConvId(r.conversationId);
      const msg = { id: 'a' + Date.now(), role: 'ASSISTANT', text: r.answer, lang: r.language, sources: r.sources, simulated: r.simulatedData, warnings: r.warnings };
      setMsgs((m) => [...m, msg]);
      setPhase('idle');
      if (autoplay) speak(msg);
    } catch (e) { setError(e); setPhase('idle'); }
  };

  const onMic = async () => {
    if (rec.recording) {
      setPhase('transcribing');
      try {
        const wav = await rec.stop();
        const r = await voiceApi.transcribe(wav, lang);
        setHeard(r.transcript);
        await ask(r.transcript, r.language || lang);
      } catch (e) { setError(e); setPhase('idle'); }
    } else {
      player.stop();
      setHeard('');
      await rec.start();
    }
  };

  const sendText = (e) => { e.preventDefault(); const q = text.trim(); if (!q) return; setText(''); ask(q, lang); };
  const newChat = () => { setMsgs([]); setConvId(null); setHeard(''); setError(null); };
  const micErr = rec.error === 'denied' ? t('micDenied') : rec.error ? t('micNone') : null;
  const micState = rec.recording ? 'recording' : phase !== 'idle' ? 'busy' : 'idle';

  return (
    <div className="grid lg:grid-cols-[360px_1fr] gap-6">
      <section className="card flex flex-col items-center text-center h-fit lg:sticky lg:top-4">
        <LanguageSelector />
        <div className="mt-4"><MicButton state={micState} onClick={onMic} label={t('tapToSpeak')} /></div>
        <p className="font-bold text-lg min-h-[1.75rem]" aria-live="polite">
          {rec.recording ? `${t('listening')} (${rec.seconds}s)` : phase === 'transcribing' ? t('transcribing') : phase === 'thinking' ? t('thinking') : t('tapToSpeak')}
        </p>
        {heard && <p className="mt-2 rounded-xl bg-paddy-soft px-3 py-2 text-paddy-dark">“{heard}”</p>}
        {micErr && <p role="alert" className="mt-3 text-red-800">{micErr}</p>}
        <label className="mt-4 flex items-center gap-2 text-sm"><input type="checkbox" checked={autoplay} onChange={(e) => setAutoplay(e.target.checked)} className="w-5 h-5 accent-paddy" />{t('autoplay')}</label>
        <p className="mt-3 text-xs text-ink/55">Your voice is processed to get a transcript and is not stored.</p>
      </section>

      <section className="flex flex-col min-h-[60vh]">
        <div className="flex justify-end mb-2"><button className="btn btn-ghost !min-h-[40px] !py-1" onClick={newChat}><Trash2 size={16} />New</button></div>
        <div className="flex-1 flex flex-col gap-3" aria-live="polite">
          {msgs.length === 0 && <p className="text-ink/60 text-center py-10">{t('tagline')}</p>}
          {msgs.map((m) => <ChatBubble key={m.id} msg={m} onReplay={speak} playing={player.playing && playingId === m.id} />)}
          <div ref={endRef} />
        </div>
        <div className="mt-3"><ErrorBox error={error} t={t} /></div>
        <form onSubmit={sendText} className="mt-3 flex gap-2 sticky bottom-20 md:bottom-4">
          <input className="input" value={text} onChange={(e) => setText(e.target.value)} placeholder={t('typeHere')} aria-label={t('typeHere')} maxLength={2000} />
          <button className="btn btn-primary" disabled={phase !== 'idle' || !text.trim()} aria-label={t('send')}><Send size={20} /></button>
        </form>
      </section>
    </div>
  );
}
