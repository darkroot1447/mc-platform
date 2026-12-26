/** @type {import('tailwindcss').Config} */
export default {
  content: ["./index.html", "./src/**/*.{js,ts,jsx,tsx}"],
  theme: {
    extend: {
      colors: {
        brand: {
          50: "#eefcf3",
          100: "#d6f7e2",
          500: "#1fa35a",
          600: "#188346",
          700: "#146a39",
          900: "#0d3f22",
        },
      },
    },
  },
  plugins: [],
};
