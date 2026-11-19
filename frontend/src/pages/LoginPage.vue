<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { login, register } from '../api/user'
import { setPseudo, setUserId } from '../composables/session'

const router = useRouter()                 
const pseudo = ref('')                     
const errorMsg = ref('')

async function onSubmit() {
  errorMsg.value = '' 
  try {
    const user = await login(pseudo.value) 
    setPseudo(user.pseudo)
    setUserId(user.id)          
    await router.push('/home')           
  } catch (e: any) {
  errorMsg.value = e.message
    }
}
const PSEUDO_REGEX = /^[A-Za-z0-9_-]{3,20}$/   // même règle que le back

const showRegister = ref(false)    // carte ouverte ou fermée
const newPseudo = ref('')          // pseudo tapé dans la carte
const registerError = ref('')      // message d'erreur ('' = pas d'erreur)

function openRegister() {
  newPseudo.value = ''
  registerError.value = ''
  errorMsg.value=''
  showRegister.value = true
}

async function onRegister() {
  registerError.value = ''
  if (!PSEUDO_REGEX.test(newPseudo.value)) {
    registerError.value = '3 à 20 caractères : lettres, chiffres, _ ou -'
    return                                 
  }
  try {
    await register(newPseudo.value)
    setPseudo(newPseudo.value)
    showRegister.value = false
  } catch (e: any){
    registerError.value = e.message
  }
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

        <p v-if="errorMsg" class="text-sm text-center text-[color:var(--cl-error)]">{{errorMsg}}</p>
        
        <div class="flex justify-end">
          <button type="button" class="text-xs hover:text-[color:var(--cl-tertiary)]" @click="openRegister">
            Nouveau compte
          </button>
        </div>

      </form>
    </UCard>
    <UModal
      v-model:open="showRegister"
      title="Nouveau compte"
      :ui="{
        content: 'bg-[color:var(--cl-secondary)] text-[color:var(--cl-quaternary)] ring-[color:var(--cl-quaternary)] shadow-[8px_8px_0_var(--cl-quaternary)] divide-[color:var(--cl-quaternary)]',
        title: 'text-xl font-bold text-[color:var(--cl-tertiary)]',
        close: 'text-[color:var(--cl-quaternary)]'
      }"
    >
      <template #body>
        <form class="flex flex-col gap-4" @submit.prevent="onRegister">
          <UInput
            v-model="newPseudo"
            placeholder="Choisis un pseudo"
            maxlength="20"
            class="w-full"
            :ui="{ base: 'bg-[color:var(--cl-primary)] text-[color:var(--cl-white)] ring-[color:var(--cl-quaternary)] focus-visible:ring-[color:var(--cl-quaternary)] placeholder:text-[color:var(--cl-white)]' }"
          />

          <p v-if="registerError" class="text-sm text-[color:var(--cl-error)]">{{ registerError }}</p>

          <UButton
            type="submit"
            class="justify-center bg-[color:var(--cl-tertiary)] hover:bg-[color:var(--cl-tertiary-hover)] active:bg-[color:var(--cl-tertiary-active)] focus-visible:outline-[color:var(--cl-quaternary)] text-[color:var(--cl-white)] border border-[color:var(--cl-quaternary)]"
          >Créer mon compte</UButton>
        </form>
      </template>
    </UModal>
  </div>
</template>

