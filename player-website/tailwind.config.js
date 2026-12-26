/** @type {import('tailwindcss').Config} */
module.exports = {
  content: ["./app/**/*.{js,ts,jsx,tsx,mdx}"],
  theme: {
    extend: {
      colors: {
        brand: {
          500: "#1fa35a",
          600: "#188346",
          700: "#146a39",
        },
      },
    },
  },
  plugins: [],
};
