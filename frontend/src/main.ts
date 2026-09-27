import './style.css' 
import { createApp } from 'vue' // fonction qui crée l'appli Vue
import { createRouter, createWebHashHistory } from 'vue-router' // outils du routeur
import ui from '@nuxt/ui/vue-plugin' // plugin Nuxt UI (fonctions globales : toasts, modales...)
import App from './App.vue' 
import HomePage from './pages/HomePage.vue'

const router = createRouter({
  history: createWebHashHistory(), // URL avec # 
  routes: [
    { path: '/', component: HomePage } // "/" affiche la page d'accueil
  ]
})

createApp(App)      // crée l'appli, avec App.vue comme composant racine
  .use(router)      // installe le routeur : suit l'URL, active RouterView et RouterLink
  .use(ui)          // installe les fonctions globales de Nuxt UI
  .mount('#app')    // affiche l'appli dans <div id="app">