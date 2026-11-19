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

const MAX_TITLES = 5

const titles = ref<TitleResult[]>([])   // 5 titres tires au hasard
const total = ref(0)                    // nombre total de ses titres
const error = ref('')
const loading = ref(false)             // vrai pendant le chargement de ses titres (spinner)

function pickRandom<T>(list: T[], max: number): T[] {
  return [...list].sort(() => Math.random() - 0.5).slice(0, max)
}

async function load() {
  error.value = ''
  loading.value = true
  titles.value = []
  try {
    const all = await personTitles(props.id)
    total.value = all.length
    titles.value = pickRandom(all, MAX_TITLES)
  } catch (e) {
    error.value = e instanceof Error ? e.message : String(e)
  } finally {
    loading.value = false
  }
}

// au debut, puis quand on passe a une autre personne
watch(() => props.id, load, { immediate: true })

const titleCard = 'bg-[color:var(--cl-primary)] text-[color:var(--cl-quaternary)] ring-[color:var(--cl-quaternary)]'
</script>

<template>
  <div class="flex flex-col gap-3">
    <h3 class="text-2xl font-bold text-[color:var(--cl-tertiary)]">{{ props.name }}</h3>
    <p v-if="error" class="text-sm text-[color:var(--cl-error)]">{{ error }}</p>
    <!-- spinner -->
    <p v-else-if="loading" class="flex items-center gap-2 text-sm opacity-70">
      <UIcon name="i-lucide-loader-circle" class="size-5 animate-spin" /> Chargement de ses titres…
    </p>
    <p v-else class="text-sm opacity-70">{{ titles.length }} titres au hasard sur {{ total }} :</p>

    <div class="flex flex-wrap gap-2">
      <UCard
        v-for="t in titles" :key="t.id" class="w-32 cursor-pointer hover:opacity-80" :class="titleCard"
        :ui="{ body: 'p-2 sm:p-2' }" @click="emit('movie', t.id)"
      >
        <TitlePoster :url="t.posterUrl" :title="t.title" class="w-full aspect-[2/3]" />
        <p class="mt-2 text-sm font-bold truncate" :title="t.title">{{ t.title }}</p>
        <p class="text-xs opacity-70">{{ t.releaseYear ?? '?' }} · {{ t.type === 'MOVIE' ? 'Film' : 'Série' }}</p>
      </UCard>
    </div>
  </div>
</template>
