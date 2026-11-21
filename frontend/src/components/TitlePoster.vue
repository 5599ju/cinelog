<script setup lang="ts">

// 2 paramètres que le parent passe, l'adresse de l'affiche et le nom du titre
defineProps<{
  url: string | null
  title: string
}>()
</script>

<template>
  <img v-if="url" :src="url" :alt="title" class="object-cover rounded" />
  <div v-else class="rounded border border-[color:var(--cl-quaternary)] bg-[color:var(--cl-primary)] flex items-center justify-center text-[10px] text-center opacity-70">
    Pas d'affiche
  </div>
</template>
