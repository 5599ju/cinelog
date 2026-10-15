import { createRouter, createWebHashHistory } from 'vue-router'
import HomePage from './pages/HomePage.vue'
import LoginPage from './pages/LoginPage.vue'
import WatchlistPage from './pages/WatchlistPage.vue'


export const router = createRouter({
    history: createWebHashHistory(),
    routes: [
    { path: '/', component: LoginPage },      // première page
    { path: '/home', component: HomePage },   // page principale
    { path: '/watchlist', component: WatchlistPage },
  ],
})