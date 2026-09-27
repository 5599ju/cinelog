import vue from '@vitejs/plugin-vue' 
import { defineConfig } from 'vite'
import ui from '@nuxt/ui/vite' 

export default defineConfig({
  // Active les deux plugins (Vue d'abord, Nuxt UI ensuite)
  plugins: [vue(), ui()],

  // Serveur de dev (npm run dev), n'existe pas en prod
  server: {
    proxy: {
      // Toute requête /api/... est transmise à Spring : pas de CORS 
      '/api': 'http://localhost:8080'
    }
  },

  // Build de prod (npm run build)
  build: {
    // Dépose les fichiers compilés dans le dossier que Spring sert automatiquement
    outDir: '../back/target/classes/static',
    // Vide ce dossier avant chaque build (sinon d'anciens fichiers restent)
    emptyOutDir: true
  }
})