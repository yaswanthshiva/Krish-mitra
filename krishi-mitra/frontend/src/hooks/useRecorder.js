import { useRef, useState, useCallback } from 'react';
import { blobToWav16k } from '../utils/wav';

const MAX_SECONDS = 28; // speech-to-text REST calls accept roughly 30 s of audio

/** Microphone recording. start() -> boolean (false if blocked); stop() -> WAV Blob. error: 'denied' | 'none' | 'unsupported' | null */
export function useRecorder() {
  const [recording, setRecording] = useState(false);
  const [seconds, setSeconds] = useState(0);
  const [error, setError] = useState(null);
  const rec = useRef(null), chunks = useRef([]), stream = useRef(null), timer = useRef(null), resolver = useRef(null);

  const cleanup = () => {
    clearInterval(timer.current);
    stream.current?.getTracks().forEach((t) => t.stop());
    setRecording(false);
  };

  const stop = useCallback(() => new Promise((resolve, reject) => {
    if (!rec.current || rec.current.state === 'inactive') return reject(new Error('Not recording'));
    resolver.current = { resolve, reject };
    rec.current.stop();
  }), []);

  const start = useCallback(async () => {
    setError(null);
    if (!navigator.mediaDevices?.getUserMedia || typeof MediaRecorder === 'undefined') { setError('unsupported'); return false; }
    try {
      stream.current = await navigator.mediaDevices.getUserMedia({ audio: { echoCancellation: true, noiseSuppression: true } });
    } catch (e) {
      setError(e.name === 'NotFoundError' ? 'none' : 'denied');
      return false;
    }
    chunks.current = [];
    const r = new MediaRecorder(stream.current);
    r.ondataavailable = (e) => e.data.size && chunks.current.push(e.data);
    r.onstop = async () => {
      cleanup();
      try { resolver.current?.resolve(await blobToWav16k(new Blob(chunks.current, { type: r.mimeType }))); }
      catch (e) { resolver.current?.reject(new Error('Could not process the recording.')); }
    };
    rec.current = r;
    r.start();
    setRecording(true);
    setSeconds(0);
    timer.current = setInterval(() => setSeconds((s) => {
      if (s + 1 >= MAX_SECONDS && r.state === 'recording') r.stop();
      return s + 1;
    }), 1000);
    return true;
  }, []);

  return { recording, seconds, error, start, stop };
}
