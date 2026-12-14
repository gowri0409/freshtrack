/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      colors: {
        // FreshTrack palette: green (fresh / brand), cream ("half white"), orange (expiring), red (expired)
        cream: { DEFAULT: '#FAF9F6', dark: '#F3F1EA' },
        leaf: '#69C369', // the logo's leaf colour
      },
      fontFamily: {
        sans: ['Inter', 'Segoe UI', 'ui-sans-serif', 'system-ui', 'sans-serif'],
      },
      boxShadow: {
        soft: '0 1px 2px rgba(16, 24, 16, 0.04), 0 4px 16px rgba(16, 24, 16, 0.06)',
      },
    },
  },
  plugins: [],
};
