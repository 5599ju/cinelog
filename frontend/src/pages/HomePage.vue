<script setup lang="ts">
import { nextTick, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getPseudo, getUserId } from '../composables/session'
import TitlePoster from '../components/TitlePoster.vue'
import { ask, history, HISTORY_PAGE_SIZE, type AssistantResponse, type MessageDto } from '../api/assistant'

type ChatItem =
  | { role: 'USER', text: string }
  | { role: 'ASSISTANT', response: AssistantResponse }

const router = useRouter()
const pseudo = getPseudo()
const userId = getUserId()

const items = ref<ChatItem[]>([])          // la liste des bulles affichées
const prompt = ref('')                     // texte tape pour envoyer au prompt
const sending = ref(false)                 // vrai pendant que l'assistant reflechit pour afficher spinner 
const error = ref('')
const oldestId = ref<number | null>(null)  // id du plus ancien message charge (pour "Charger plus")
const hasMore = ref(false)                 // si il faut montrer lme boutton " Charger les messages precedents"
const chat = ref<HTMLElement | null>(null) // zone des messages pour le bouger que lui et pas le reste de la page comme header par exemple ou zone d'ecriture

// Lance un appel au back et affiche son message d'erreur s'il echoue
async function run(action: () => Promise<void>) {
  error.value = ''
  try {
    await action()
  } catch (e) {
    error.value = e instanceof Error ? e.message : String(e)
  }
}

function toItem(message: MessageDto): ChatItem {
  return message.role === 'USER'
    ? { role: 'USER', text: message.content }
    : { role: 'ASSISTANT', response: JSON.parse(message.content) }
}

// Ajoute une page d'historique AVANT les bulles deja affiche
async function loadPage(before?: number) {
  const page = await history(userId!, before)
  items.value = [...page.map(toItem), ...items.value]
  oldestId.value = page[0]?.id ?? oldestId.value // si page vide page0 exite pas et devien undefinied 
  // ??(si undefined on garde ancienne valeur)
  hasMore.value = page.length === HISTORY_PAGE_SIZE 
}

// Descend tout en bas du chat apres l'affichage des nouvelles bulles
async function scrollToBottom() {
  await nextTick() //attend que la bulle soit dessiné
  chat.value?.scrollTo({ top: chat.value.scrollHeight })
}

//lancer a l'ouverture de la page fonction vue!
onMounted(async () => {
  if (userId === null) {          // pas connecte retour a la page de login
    await router.push('/')
    return
  }
  await run(() => loadPage())
  await scrollToBottom()
})

const onLoadMore = () => run(() => loadPage(oldestId.value!))

const onSend = () => run(async () => {
  const text = prompt.value.trim()
  if (!text || sending.value) return
  items.value.push({ role: 'USER', text })   // la question s'affiche tout de suite
  prompt.value = ''
  sending.value = true
  await scrollToBottom()
  try {
    const response = await ask(userId!, text)
    items.value.push({ role: 'ASSISTANT', response })
  } finally {
    sending.value = false                     
    await scrollToBottom()
  }
})

const card = 'bg-[color:var(--cl-secondary)] text-[color:var(--cl-quaternary)] border border-[color:var(--cl-quaternary)] shadow-[4px_4px_0_var(--cl-quaternary)]'
const button = 'justify-center bg-[color:var(--cl-tertiary)] hover:bg-[color:var(--cl-tertiary-hover)] active:bg-[color:var(--cl-tertiary-active)] focus-visible:outline-[color:var(--cl-quaternary)] text-[color:var(--cl-white)] border border-[color:var(--cl-quaternary)]'
const titleCard = 'bg-[color:var(--cl-primary)] text-[color:var(--cl-quaternary)] ring-[color:var(--cl-quaternary)]'
const input = 'bg-[color:var(--cl-primary)] text-[color:var(--cl-white)] ring-[color:var(--cl-quaternary)] focus-visible:ring-[color:var(--cl-quaternary)] placeholder:text-[color:var(--cl-white)]'
// comme sa on vas mettre directement :class="input" pour eviter d'ecrire tout le css 
</script>

<template>
  <div class="h-screen flex flex-col text-[color:var(--cl-quaternary)]">
    <header class="p-4 flex items-center justify-between border-b border-[color:var(--cl-quaternary)]">
      <h1 class="text-2xl font-bold text-[color:var(--cl-tertiary)]">CineLog</h1>
      <span>{{ pseudo }}</span>
    </header>
<!-- <main> comme un div juste le sens un peu comme un commentaire -->
    <main ref="chat" class="flex-1 overflow-y-auto p-4 [scrollbar-width:none] [&::-webkit-scrollbar]:hidden">
      <div class="max-w-4xl mx-auto flex flex-col gap-4">

        <UButton v-if="hasMore" size="sm" class="self-center" :class="button" @click="onLoadMore">
          Charger les messages precedents
        </UButton>
        <p v-if="!items.length && !sending" class="text-center opacity-70">
          Demande-moi un film, une serie, une recommandation... ("tu sais faire quoi ?")
        </p>

        <!-- Afficher les messages  -->
        <template v-for="(item, i) in items" :key="i">
                  <!-- Afficher les messages droite USER -->
          <div v-if="item.role === 'USER'"
               class="self-end max-w-[80%] rounded-lg px-4 py-2 bg-[color:var(--cl-tertiary)] text-[color:var(--cl-white)]">
            {{ item.text }}
          </div>
          <div v-else class="self-start rounded-lg px-4 py-2 flex flex-col gap-1" :class="[card, item.response.titles.length ? 'max-w-full' : 'max-w-[80%]']">
            <!-- Afficher message gauche LLM-->
            <p v-for="(line, j) in item.response.messages" :key="j" class="whitespace-pre-line">{{ line }}</p>

            <div v-if="item.response.titles.length" class="mt-2 flex flex-wrap gap-2">
              <UCard v-for="t in item.response.titles" :key="t.id" class="w-36" :class="titleCard" :ui="{ body: 'p-2 sm:p-2' }">
                <TitlePoster :url="t.posterUrl" :title="t.title" class="w-full aspect-[2/3]" />
                <p class="mt-2 text-sm font-bold truncate" :title="t.title">{{ t.title }}</p>
                <p class="text-xs opacity-70">
                  {{ t.releaseYear ?? '?' }} · {{ t.type === 'MOVIE' ? 'Film' : 'Série' }}<template v-if="t.imdbRating"> · {{ t.imdbRating }}/10</template>
                </p>
              </UCard>
            </div>
          </div>
        </template>

        <div v-if="sending" class="self-start rounded-lg px-4 py-2 flex items-center gap-2" :class="card">
          <UIcon name="i-lucide-loader-circle" class="size-5 animate-spin" />
          L'assistant cherche…
        </div>
      </div>
    </main>

   
    <footer class="p-4 border-t border-[color:var(--cl-quaternary)]">
      <p v-if="error" class="max-w-4xl mx-auto mb-2 text-sm text-[color:var(--cl-error)]">{{ error }}</p>
      <form class="max-w-4xl mx-auto flex gap-3" @submit.prevent="onSend">
        <UInput v-model="prompt" placeholder="Ecris ta demande..." maxlength="500" class="flex-1"
                :disabled="sending" :ui="{ base: input }" />
        <UButton type="submit" :class="button" :disabled="sending || !prompt.trim()">Envoyer</UButton>
      </form>
    </footer>
  </div>
</template>
