import './style.css' 
import ui from '@nuxt/ui/vue-plugin' // plugin Nuxt UI (fonctions globales : toasts, modales...)
import App from './App.vue'
import { router } from './router'
import { createApp } from 'vue'


createApp(App)      // crée l'appli, avec App.vue comme composant racine
  .use(router)      // installe le routeur : suit l'URL, active RouterView et RouterLink
  .use(ui)          // installe les fonctions globales de Nuxt UI
  .mount('#app')    // affiche l'appli dans <div id="app">