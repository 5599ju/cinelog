<script setup lang="ts">
import { ref, watch } from 'vue'
import TitlePoster from './TitlePoster.vue'
import type { TitleDto } from '../api/assistant'
import { getUserId } from '../composables/session'
import {
  addToWatchlist, changeStatus, listWatchlist, rate, removeFromWatchlist, STATUSES, type WatchlistEntry, type WatchlistStatus
} from '../api/watchlist'

const props = defineProps<{
  title: TitleDto
}>()

const emit = defineEmits<{
  actor: [id: number, name: string]
  watchlist: []   // le titre a ete ajoute, change de statut ou note : HomePage recharge la watchlist
}>()

const userId = getUserId()
const entry = ref<WatchlistEntry | null>(null)   // ce titre dans la watchlist, null s'il n'y est pas
const error = ref('')

// Lance un appel au back et affiche son message d'erreur s'il echoue
async function run(action: () => Promise<void>) {
  error.value = ''
  try {
    await action()
  } catch (e) {
    error.value = e instanceof Error ? e.message : String(e)
  }
}

// Cherche le titre dans la watchlist (il n'y a pas d'appel pour une seule ligne)
async function loadEntry() {
  const id = props.title.id
  entry.value = null
  if (userId === null) return
  const all = await listWatchlist(userId)
  if (id === props.title.id) entry.value = all.find(e => e.titleId === id) ?? null   // on a pu changer de fiche entre-temps
}

// au debut, puis quand on passe a un autre titre (retour arriere)
watch(() => props.title.id, () => run(loadEntry), { immediate: true })

// Chaque action remplace entry par la ligne renvoyee par le back, puis previent HomePage
const save = (call: () => Promise<WatchlistEntry>) => run(async () => {
  entry.value = await call()
  emit('watchlist')
})
const onAdd = (status: WatchlistStatus) => save(() => addToWatchlist(userId!, props.title.id, status))
const onStatus = (status: WatchlistStatus) => save(() => changeStatus(userId!, props.title.id, status))
const onRate = (stars: number) => save(() => rate(userId!, props.title.id, stars))

// Retirer ne renvoie pas de ligne (pas de save) : la fiche revient aux boutons "Ajouter"
const onRemove = () => run(async () => {
  await removeFromWatchlist(userId!, props.title.id)
  entry.value = null
  emit('watchlist')
})

// Clic sur le statut actuel : on retire le titre ; sur un autre : on change le statut
const onStatusClick = (status: WatchlistStatus) =>
  entry.value?.status === status ? onRemove() : onStatus(status)

const button = 'justify-center bg-[color:var(--cl-tertiary)] hover:bg-[color:var(--cl-tertiary-hover)] active:bg-[color:var(--cl-tertiary-active)] focus-visible:outline-[color:var(--cl-quaternary)] text-[color:var(--cl-white)] border border-[color:var(--cl-quaternary)]'

// style d'un nom cliquable (lien souligne)
const nameLink = 'p-0 align-baseline underline text-[color:var(--cl-quaternary)] hover:text-[color:var(--cl-tertiary)]'

const MAX_ACTORS = 5   

function length(t: TitleDto): string {
  if (t.type === 'SERIE') return t.episodeCount ? `${t.episodeCount} épisodes` : ''
  if (!t.duration) return ''
  return `${Math.floor(t.duration / 60)} h ${String(t.duration % 60).padStart(2, '0')} min `
}
</script>

<template>
  <div class="flex gap-4">
    <TitlePoster :url="props.title.posterUrl" :title="props.title.title" class="w-32 aspect-[2/3] shrink-0 self-start" />

    <div class="flex flex-col gap-2 min-w-0 text-sm">
      <h3 class="text-lg font-bold text-[color:var(--cl-tertiary)]">{{ props.title.title }}</h3>

      <p class="opacity-70">
        {{ props.title.releaseYear ?? '?' }} · {{ props.title.type === 'MOVIE' ? 'Film' : 'Série' }}
        <template v-if="length(props.title)"> · {{ length(props.title) }} <br> </template>
        <template v-if="props.title.imdbRating"> Note IMDb: {{ props.title.imdbRating }}/10</template>
        <!-- toLocaleString : 1 234 567 au lieu de 1234567 -->
        <template v-if="props.title.imdbVotes"> · {{ props.title.imdbVotes.toLocaleString('fr-FR') }} votes</template>
      </p>

      <!-- Watchlist : pas encore ajoute -> un bouton par statut ; deja ajoute -> son statut, et la note s'il est vu -->
      <div v-if="userId !== null" class="flex flex-col gap-2">
        <div v-if="!entry" class="flex flex-wrap items-center gap-2">
          <span class="font-bold">Ajouter à ma watchlist :</span>
          <UButton v-for="s in STATUSES" :key="s.value" size="xs" :class="button" @click="onAdd(s.value)">
            {{ s.value === 'WATCHED' ? 'Déjà vu' : s.label }}
          </UButton>
        </div>
        <template v-else>
          <div class="flex flex-wrap items-center gap-2">
            <span class="font-bold">Dans ma watchlist :</span>
            <!-- le statut actuel est en couleur inversee (un clic le retire), les autres le changent au clic -->
            <button
              v-for="s in STATUSES" :key="s.value" class="px-2 py-0.5 rounded border border-[color:var(--cl-quaternary)]"
              :class="entry.status === s.value ? 'bg-[color:var(--cl-quaternary)] text-[color:var(--cl-primary)]' : 'bg-[color:var(--cl-secondary)]'"
              :title="entry.status === s.value ? 'Cliquer pour retirer de la watchlist' : ''"
              @click="onStatusClick(s.value)"
            >{{ s.label }}</button>
          </div>
          <div v-if="entry.status === 'WATCHED'" class="flex items-center gap-2">
            <span class="font-bold">Ma note :</span>
            <div class="flex gap-1" aria-label="Note">
              <button
                v-for="n in 5" :key="n" class="text-lg leading-none"
                :class="(entry.rating ?? 0) >= n ? 'text-[color:var(--cl-tertiary)]' : 'opacity-40'"
                :title="`${n} / 5`" @click="onRate(n)"
              >★</button>
            </div>
          </div>
        </template>
        <p v-if="error" class="text-[color:var(--cl-error)]">{{ error }}</p>
      </div>

      <div v-if="props.title.genres.length" class="flex flex-wrap gap-1">
        <UBadge v-for="g in props.title.genres" :key="g" variant="outline"
                class="text-[color:var(--cl-quaternary)] ring-[color:var(--cl-quaternary)]">{{ g }}</UBadge>
      </div>

      <!-- Noms separes par des virgules, cliquables si le back a envoye leurs ids (pas dans les anciens messages) -->
      <p v-if="props.title.directors.length">
        <span class="font-bold">Réalisation : </span>
        <template v-for="(name, i) in props.title.directors" :key="i">
          <template v-if="i > 0">, </template>
          <UButton v-if="props.title.directorIds" variant="link" :class="nameLink"
                   @click="emit('actor', props.title.directorIds[i]!, name)">{{ name }}</UButton>
          <span v-else>{{ name }}</span>
        </template>
      </p>
      <p v-if="props.title.actors.length">
        <span class="font-bold">Avec : </span>
        <template v-for="(name, i) in props.title.actors.slice(0, MAX_ACTORS)" :key="i">
          <template v-if="i > 0">, </template>
          <UButton v-if="props.title.actorIds" variant="link" :class="nameLink"
                   @click="emit('actor', props.title.actorIds[i]!, name)">{{ name }}</UButton>
          <span v-else>{{ name }}</span>
        </template>
      </p>
      <p v-if="props.title.country"><span class="font-bold">Pays :</span> {{ props.title.country }}</p>
      <p v-if="props.title.synopsis" class="mt-1">{{ props.title.synopsis }}</p>
    </div>
  </div>
</template>
