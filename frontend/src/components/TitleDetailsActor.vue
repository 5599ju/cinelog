<script setup lang="ts">
import { ref, watch } from 'vue'
import TitlePoster from './TitlePoster.vue'
import { personTitles, type TitleResult } from '../api/watchlist'


const props = defineProps<{
  id: number
  name: string
}>()

const emit = defineEmits<{
  movie: [titleId: number]
}>()

const titles = ref<TitleResult[]>([])   // tous ses titres, les plus connus d'abord
const error = ref('')
const loading = ref(false)              // vrai pendant le chargement de ses titres (spinner)

async function load() {
  const id = props.id
  error.value = ''
  loading.value = true
  titles.value = []
  try {
    const answer = await personTitles(id)
    if (id === props.id) titles.value = answer   // on a pu passer a une autre personne pendant l'attente
  } catch (e) {
    error.value = e instanceof Error ? e.message : String(e)
  } finally {
    loading.value = false
  }
}

// au debut, puis quand on revient en arriere sur une autre personne
watch(() => props.id, load, { immediate: true })

// style d'un nom cliquable (lien souligne), comme dans la fiche d'un titre
const nameLink = 'p-0 text-left align-baseline underline text-[color:var(--cl-quaternary)] hover:text-[color:var(--cl-tertiary)]'
</script>

<template>
  <div class="flex flex-col gap-3">
    <h3 class="text-2xl font-bold text-[color:var(--cl-tertiary)]">{{ props.name }}</h3>
    <p v-if="error" class="text-sm text-[color:var(--cl-error)]">{{ error }}</p>
    <!-- spinner -->
    <p v-else-if="loading" class="flex items-center gap-2 text-sm opacity-70">
      <UIcon name="i-lucide-loader-circle" class="size-5 animate-spin" /> Chargement de ses titres…
    </p>
    <p v-else class="text-sm opacity-70">{{ titles.length }} titres :</p>

    <!-- une ligne par titre : affiche, nom cliquable (ouvre la fiche du titre), annee, type et note IMDb -->
    <ul class="flex flex-col gap-2 text-sm">
      <li v-for="t in titles" :key="t.id" class="flex items-center gap-3">
        <TitlePoster :url="t.posterUrl" :title="t.title" class="w-10 aspect-[2/3] shrink-0" />
        <div class="min-w-0">
          <UButton variant="link" :class="nameLink" @click="emit('movie', t.id)">{{ t.title }}</UButton>
          <p class="text-xs opacity-70">
            {{ t.releaseYear ?? '?' }} · {{ t.type === 'MOVIE' ? 'Film' : 'Série' }}<template v-if="t.imdbRating"> · {{ t.imdbRating }}/10</template>
          </p>
        </div>
      </li>
    </ul>
  </div>
</template>
