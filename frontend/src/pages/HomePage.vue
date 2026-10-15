<script setup lang="ts">
import { getPseudo } from '../composables/session'

const pseudo = getPseudo()
</script>

<template>
  <div class="min-h-screen p-4 flex flex-col gap-4">
    <h1 class="text-2xl font-bold">{{ pseudo }}</h1>
    <UButton
      to="/watchlist"
      class="self-start bg-[color:var(--cl-tertiary)] hover:bg-[color:var(--cl-tertiary-hover)] active:bg-[color:var(--cl-tertiary-active)] text-[color:var(--cl-white)] border border-[color:var(--cl-quaternary)]"
    >Ma watchlist</UButton>
  </div>
</template>
