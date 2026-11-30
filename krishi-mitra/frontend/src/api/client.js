import axios from 'axios';

const http = axios.create({ baseURL: import.meta.env.VITE_API_URL || '/api', timeout: 90000 });

http.interceptors.request.use((cfg) => {
  const token = localStorage.getItem('km_token');
  if (token) cfg.headers.Authorization = `Bearer ${token}`;
  return cfg;
});

// Unwrap the backend envelope {success, data, error} and turn failures into readable Errors.
http.interceptors.response.use(
  (res) => res.data.data,
  (err) => {
    if (!err.response) return Promise.reject(Object.assign(new Error('offline'), { offline: true }));
    if (err.response.status === 401 && !err.config.url.includes('/auth/')) {
      localStorage.removeItem('km_token');
      window.location.assign('/login');
    }
    const msg = err.response.data?.error || 'Something went wrong. Please try again.';
    return Promise.reject(Object.assign(new Error(msg), { status: err.response.status }));
  },
);

export const authApi = {
  register: (b) => http.post('/auth/register', b),
  login: (b) => http.post('/auth/login', b),
};
export const farmerApi = {
  profile: () => http.get('/farmers/profile'),
  update: (b) => http.put('/farmers/profile', b),
  farms: () => http.get('/farmers/farms'),
  addFarm: (b) => http.post('/farmers/farms', b),
  addCrop: (farmId, b) => http.post(`/farmers/farms/${farmId}/crops`, b),
};
export const voiceApi = {
  transcribe: (wavBlob, language) => {
    const f = new FormData();
    f.append('audio', wavBlob, 'speech.wav');
    if (language) f.append('language', language);
    return http.post('/voice/transcribe', f);
  },
  chat: (b) => http.post('/voice/chat', b),
  synthesize: (text, language) => http.post('/voice/synthesize', { text, language }),
};
export const cropApi = {
  list: () => http.get('/crops'),
  analyze: (b) => http.post('/crops/analyze', b),
  upload: (form) => http.post('/crops/upload-image', form),
};
export const weatherApi = {
  current: (district) => http.get('/weather/current', { params: { district } }),
  advisory: (district, crop, language) => http.get('/weather/advisory', { params: { district, crop, language } }),
};
export const marketApi = {
  prices: (commodity, state, district) => http.get('/market/prices', { params: { commodity, state, district } }),
  compare: (commodity) => http.get('/market/compare', { params: { commodity } }),
};
export const schemeApi = { list: (query) => http.get('/schemes', { params: { query } }), search: (b) => http.post('/agents/schemes/search', b) };
export const convApi = {
  list: () => http.get('/conversations'),
  get: (id) => http.get(`/conversations/${id}`),
  remove: (id) => http.delete(`/conversations/${id}`),
};
export const advisoryApi = { list: () => http.get('/advisories') };
