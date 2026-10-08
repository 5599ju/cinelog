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

  // Build de prod (npm run build) : les fichiers compilés vont dans dist/ (valeur par défaut),
  // puis Maven (maven-resources-plugin, voir backend/pom.xml) les copie dans
  // target/classes/static, le dossier que Spring sert automatiquement.
  build: {
    // Vide ce dossier avant chaque build (sinon d'anciens fichiers restent)
    emptyOutDir: true
  }
})