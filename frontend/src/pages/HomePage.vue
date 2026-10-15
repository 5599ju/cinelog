<script setup lang="ts">
import { getPseudo } from '../composables/session'

const pseudo = getPseudo()
</script>

<template>
  <div class="min-h-screen p-4">
    <h1 class="text-2xl font-bold">{{ pseudo }}</h1>
  </div>
</template>