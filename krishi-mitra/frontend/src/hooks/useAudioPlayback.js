import { useRef, useState, useCallback } from 'react';
import { LANGS } from '../i18n/strings';

/** Plays a list of base64 WAV clips in order. Falls back to the browser's own speech synthesis if needed. */
export function useAudioPlayback() {
  const [playing, setPlaying] = useState(false);
  const current = useRef(null), cancelled = useRef(false);

  const stop = useCallback(() => {
    cancelled.current = true;
    current.current?.pause();
    window.speechSynthesis?.cancel();
    setPlaying(false);
  }, []);

  const playClips = useCallback(async (clips) => {
    cancelled.current = false;
    setPlaying(true);
    try {
      for (const b64 of clips) {
        if (cancelled.current) break;
        const audio = new Audio(`data:audio/wav;base64,${b64}`);
        current.current = audio;
        await new Promise((resolve, reject) => { audio.onended = resolve; audio.onerror = reject; audio.play().catch(reject); });
      }
    } finally { setPlaying(false); }
  }, []);

  const speakFallback = useCallback((text, lang) => {
    if (!window.speechSynthesis) return false;
    window.speechSynthesis.cancel();
    const u = new SpeechSynthesisUtterance(text);
    u.lang = LANGS.find((l) => l.code === lang)?.speech || 'en-IN';
    u.onend = () => setPlaying(false);
    setPlaying(true);
    window.speechSynthesis.speak(u);
    return true;
  }, []);

  return { playing, playClips, speakFallback, stop };
}
