<script setup lang="ts">
import TitlePoster from './TitlePoster.vue'
import type { TitleDto } from '../api/assistant'

const props = defineProps<{
  title: TitleDto
}>()

const emit = defineEmits<{
  actor: [id: number, name: string]
}>()

// style d'un nom cliquable (lien souligne)
const nameLink = 'p-0 align-baseline underline text-[color:var(--cl-quaternary)] hover:text-[color:var(--cl-tertiary)]'

const MAX_ACTORS = 5   

function length(t: TitleDto): string {
  if (t.type === 'SERIE') return t.episodeCount ? `${t.episodeCount} épisodes` : ''
  if (!t.duration) return ''
  return `${Math.floor(t.duration / 60)} h ${String(t.duration % 60).padStart(2, '0')}`
}
</script>

<template>
  <div class="flex gap-4">
    <TitlePoster :url="props.title.posterUrl" :title="props.title.title" class="w-32 aspect-[2/3] shrink-0 self-start" />

    <div class="flex flex-col gap-2 min-w-0 text-sm">
      <h3 class="text-lg font-bold text-[color:var(--cl-tertiary)]">{{ props.title.title }}</h3>

      <p class="opacity-70">
        {{ props.title.releaseYear ?? '?' }} · {{ props.title.type === 'MOVIE' ? 'Film' : 'Série' }}
        <template v-if="length(props.title)"> · {{ length(props.title) }}</template>
        <template v-if="props.title.imdbRating"> · {{ props.title.imdbRating }}/10</template>
      </p>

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
