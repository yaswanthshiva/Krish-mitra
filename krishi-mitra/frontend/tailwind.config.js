/** Palette: paddy green, new-leaf green, turmeric (the one loud accent: the microphone), soil brown, field-mist white. */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        paddy: { DEFAULT: '#1F5B3A', dark: '#143E27', soft: '#E3EEDF' },
        leaf: '#4B9A55',
        turmeric: { DEFAULT: '#E5A117', dark: '#B97F08' },
        soil: { DEFAULT: '#6B4A2B', soft: '#EFE6DA' },
        mist: '#F4F7F1',
        ink: '#1C2A22',
      },
      fontFamily: {
        display: ['Bitter', 'Noto Sans Telugu', 'Noto Sans Devanagari', 'serif'],
        body: ['Mukta', 'Noto Sans Telugu', 'Noto Sans Devanagari', 'system-ui', 'sans-serif'],
      },
    },
  },
  plugins: [],
};
