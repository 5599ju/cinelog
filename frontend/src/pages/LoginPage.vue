<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { login } from '../api/user'
import { setPseudo } from '../composables/session'

const router = useRouter()                 
const pseudo = ref('')                     
const hasError = ref(false) 

async function onSubmit() {
  hasError.value = false 
  try {
    await login(pseudo.value)   
    setPseudo(pseudo.value)          
    await router.push('/home')           
  } catch (e) {
    hasError.value = true   } 
}
</script>

<template>
  <div class="min-h-screen flex items-center justify-center p-4">
    <UCard class="w-full max-w-sm bg-[color:var(--cl-secondary)] text-[color:var(--cl-quaternary)] ring-[color:var(--cl-quaternary)] shadow-[8px_8px_0_var(--cl-quaternary)]">
      <form class="flex flex-col gap-4" @submit.prevent="onSubmit">
        <h1 class="text-2xl font-bold text-center text-[color:var(--cl-tertiary)]">CineLog</h1>
        <p class="text-center">Votre assistant IA pour gérer votre bibliothèque cinématographique et recommander les films que vous aimerez.</p>

        <UInput
          v-model="pseudo"
          placeholder="Votre pseudo"
          autocomplete="username"
          class="w-full"
          :ui="{ base: 'bg-[color:var(--cl-primary)] text-[color:var(--cl-white)] ring-[color:var(--cl-quaternary)] focus-visible:ring-[color:var(--cl-quaternary)] placeholder:text-[color:var(--cl-white)]' }"        />

        <UButton
          type="submit"
          class="justify-center bg-[color:var(--cl-tertiary)] hover:bg-[color:var(--cl-tertiary-hover)] active:bg-[color:var(--cl-tertiary-active)] focus-visible:outline-[color:var(--cl-quaternary)] text-[color:var(--cl-white)] border border-[color:var(--cl-quaternary)]"
        >Entrer en salle</UButton>

        <p v-if="hasError" class="text-sm text-center text-[color:var(--cl-error)]">Login n'existe pas !</p>
      </form>
    </UCard>
  </div>
</template>