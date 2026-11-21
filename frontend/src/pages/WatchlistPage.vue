<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { getPseudo } from '../composables/session'
import TitlePoster from '../components/TitlePoster.vue'
import {
  addToWatchlist, changeStatus, changeWatchedDate, getUserId, listWatchlist, rate, removeFromWatchlist, searchTitles,
  STATUSES, type TitleResult, type WatchlistEntry, type WatchlistStatus
} from '../api/watchlist'

const emit = defineEmits<{
  movie: [titleId: number]   // clic sur un titre : HomePage ouvre sa fiche
}>()

const statusLabel =(s: WatchlistStatus) => STATUSES.find(x => x.value === s)!.label

const router = useRouter()
const pseudo = getPseudo()
const userId = ref<number | null>(null)
const entries = ref<WatchlistEntry[]>([])
const filter = ref<WatchlistStatus | 'ALL'>('ALL')
const loading = ref(true)
const error = ref('')

const query = ref('')
const results = ref<TitleResult[]>([])
const searched = ref(false)

const shown = computed(() =>
  filter.value === 'ALL' ? entries.value : entries.value.filter(e => e.status === filter.value))
const count = (s: WatchlistStatus | 'ALL') =>
  s === 'ALL' ? entries.value.length : entries.value.filter(e => e.status === s).length
const inWatchlist = (titleId: number) => entries.value.some(e => e.titleId === titleId)

// Lance un appel au back et affiche son message d'erreur s'il échoue
async function run(action: () => Promise<void>) {
  error.value = ''
  try {
    await action()
  } catch (e) {
    error.value = e instanceof Error ? e.message : String(e)
  }
}

// Remplace la ligne modifiée par celle renvoyée par le back
function replace(updated: WatchlistEntry) {
  entries.value = entries.value.map(e => e.titleId === updated.titleId ? updated : e)
}

onMounted(async () => {
  if (!pseudo) {
    await router.push('/')
    return
  }
  await run(async () => {
    userId.value = await getUserId(pseudo)
    entries.value = await listWatchlist(userId.value)
  })
  loading.value = false
})

const MIN_SEARCH_LENGTH = 2

const onSearch = () => run(async () => {
  const text = query.value.trim()
  searched.value = text.length >= MIN_SEARCH_LENGTH
  results.value = searched.value ? await searchTitles(text) : []
})

// Recherche pendant la frappe, 300 ms après la dernière touche
let timer: ReturnType<typeof setTimeout> | undefined
watch(query, () => {
  clearTimeout(timer)
  timer = setTimeout(onSearch, 300)
})

const onAdd = (t: TitleResult) => run(async () => {
  entries.value = [await addToWatchlist(userId.value!, t.id, 'TO_WATCH'), ...entries.value]
})

const onStatus = (e: WatchlistEntry, status: WatchlistStatus) => run(async () => {
  replace(await changeStatus(userId.value!, e.titleId, status))
})

// Date choisie dans le calendrier ("AAAA-MM-JJ"), vide si l'utilisateur l'efface : on ignore
const onWatchedDate = (e: WatchlistEntry, date: string) => run(async () => {
  if (date) replace(await changeWatchedDate(userId.value!, e.titleId, date))
})

// Aujourd'hui en heure locale au format "AAAA-MM-JJ" (toISOString serait en UTC : décalé la nuit)
function today(): string {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

const onRate = (e: WatchlistEntry, stars: number) => run(async () => {
  replace(await rate(userId.value!, e.titleId, stars))
})

const onRemove = (e: WatchlistEntry) => run(async () => {
  await removeFromWatchlist(userId.value!, e.titleId)
  entries.value = entries.value.filter(x => x.titleId !== e.titleId)
})

const formatDate = (d: string) => new Date(d).toLocaleDateString('fr-FR')

const card = 'bg-[color:var(--cl-secondary)] text-[color:var(--cl-quaternary)] ring-[color:var(--cl-quaternary)] shadow-[8px_8px_0_var(--cl-quaternary)]'
const button = 'justify-center bg-[color:var(--cl-tertiary)] hover:bg-[color:var(--cl-tertiary-hover)] active:bg-[color:var(--cl-tertiary-active)] focus-visible:outline-[color:var(--cl-quaternary)] text-[color:var(--cl-white)] border border-[color:var(--cl-quaternary)]'
const input = 'bg-[color:var(--cl-primary)] text-[color:var(--cl-white)] ring-[color:var(--cl-quaternary)] focus-visible:ring-[color:var(--cl-quaternary)] placeholder:text-[color:var(--cl-white)]'
</script>

<template>
  <!-- @container : les colonnes dependent de la largeur du panneau, pas de celle de l'ecran -->
  <div class="@container min-h-screen p-4 flex flex-col gap-6 max-w-5xl mx-auto text-[color:var(--cl-quaternary)]">
    <UCard :class="card">
      <form class="flex flex-col sm:flex-row gap-3" @submit.prevent="onSearch">
        <UInput v-model="query" placeholder="Rechercher un titre" class="flex-1" :ui="{ base: input }" />
        <UButton type="submit" :class="button">Rechercher</UButton>
      </form>
      <ul v-if="results.length" class="mt-4 flex flex-col gap-2 max-h-80 overflow-y-auto pr-2">
        <li v-for="t in results" :key="t.id" class="flex items-center justify-between gap-3">
          <!-- clic sur le titre seulement (pas le li) : le bouton Ajouter n'ouvre pas la fiche -->
          <span class="cursor-pointer hover:underline" @click="emit('movie', t.id)">{{ t.title }} <span class="opacity-70">({{ t.releaseYear ?? '?' }}, {{ t.type === 'MOVIE' ? 'film' : 'série' }}<template v-if="t.imdbRating">, {{ t.imdbRating }}/10</template>)</span></span>
          <UButton size="sm" :class="button" :disabled="inWatchlist(t.id)" @click="onAdd(t)">
            {{ inWatchlist(t.id) ? 'Ajouté' : 'Ajouter' }}
          </UButton>
        </li>
      </ul>
      <p v-else-if="searched" class="mt-4 text-sm opacity-70">Aucun titre trouvé.</p>
    </UCard>

    <p v-if="error" class="text-sm text-[color:var(--cl-error)]">{{ error }}</p>

    <nav class="flex flex-wrap gap-2">
      <button
        v-for="f in [{ value: 'ALL' as const, label: 'Tous' }, ...STATUSES]" :key="f.value"
        class="px-3 py-1 rounded border border-[color:var(--cl-quaternary)]"
        :class="filter === f.value ? 'bg-[color:var(--cl-quaternary)] text-[color:var(--cl-primary)]' : 'bg-[color:var(--cl-secondary)]'"
        @click="filter = f.value"
      >{{ f.label }} ({{ count(f.value) }})</button>
    </nav>

    <p v-if="loading">Chargement…</p>
    <p v-else-if="!shown.length" class="opacity-70">Rien ici pour l'instant.</p>

    <!-- Hauteur fixe (h-60) : tous les blocs ont la meme taille, quel que soit le statut ou la longueur du titre -->
    <div class="grid gap-4 grid-cols-2 @2xl:grid-cols-3">
      <UCard v-for="e in shown" :key="e.titleId" class="h-60 overflow-hidden" :class="card" :ui="{ body: 'p-3 sm:p-3 h-full flex flex-col' }">
        <div class="flex gap-3">
          <!-- affiche et titre cliquables, pas toute la carte : le clic sur le select ou les etoiles remonterait jusqu'a elle -->
          <TitlePoster :url="e.posterUrl" :title="e.title" class="w-14 h-21 shrink-0 cursor-pointer" @click="emit('movie', e.titleId)" />

          <div class="flex flex-col gap-1.5 min-w-0 flex-1">
            <!-- toujours 2 lignes reservees ([2lh]) : un titre court ou long prend la meme place -->
            <h2 class="font-bold text-sm leading-tight h-[2lh] line-clamp-2 break-words cursor-pointer hover:underline" :title="e.title"
                @click="emit('movie', e.titleId)">{{ e.title }}</h2>
            <p class="text-xs opacity-70">{{ e.releaseYear ?? '?' }} · {{ e.type === 'MOVIE' ? 'Film' : 'Série' }}</p>

            <select
              :value="e.status"
              class="w-full rounded px-2 py-0.5 text-sm bg-[color:var(--cl-primary)] text-[color:var(--cl-white)] border border-[color:var(--cl-quaternary)]"
              @change="onStatus(e, ($event.target as HTMLSelectElement).value as WatchlistStatus)"
            >
              <option v-for="s in STATUSES" :key="s.value" :value="s.value">{{ s.label }}</option>
            </select>

            <label v-if="e.status === 'WATCHED'" class="flex flex-col gap-1 text-xs">
              Vu le
              <input
                type="date" :value="e.watchedAt?.slice(0, 10)" :max="today()"
                class="w-full rounded px-2 py-0.5 text-sm bg-[color:var(--cl-primary)] text-[color:var(--cl-white)] border border-[color:var(--cl-quaternary)] [color-scheme:dark]"
                @change="onWatchedDate(e, ($event.target as HTMLInputElement).value)"
              />
            </label>

            <div v-if="e.status === 'WATCHED'" class="flex gap-1" aria-label="Note">
              <button
                v-for="n in 5" :key="n" class="text-lg leading-none"
                :class="(e.rating ?? 0) >= n ? 'text-[color:var(--cl-tertiary)]' : 'opacity-40'"
                :title="`${n} / 5`" @click="onRate(e, n)"
              >★</button>
            </div>
          </div>
        </div>

        <!-- mt-auto : la ligne du bas reste collee en bas du bloc -->
        <div class="mt-auto pt-2 flex items-end justify-between gap-3 text-xs opacity-80">
          <span class="min-w-0 truncate">
            {{ statusLabel(e.status) }} · ajouté le {{ formatDate(e.addedAt) }}
          </span>
          <button class="shrink-0 underline hover:text-[color:var(--cl-error)]" @click="onRemove(e)">Retirer</button>
        </div>
      </UCard>
    </div>
  </div>
</template>
