<script setup lang="ts">
import { nextTick, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getPseudo, getUserId } from '../composables/session'
import TitlePoster from '../components/TitlePoster.vue'
import TitleDetailsMovie from '../components/TitleDetailsMovie.vue'
import TitleDetailsActor from '../components/TitleDetailsActor.vue'
import { getTitle } from '../api/watchlist'
import WatchlistPage from './WatchlistPage.vue'
import {
  ask, choose, choosePerson, history, HISTORY_PAGE_SIZE,
  type AssistantResponse, type Choice, type MessageDto, type PersonChoice, type TitleDto
} from '../api/assistant'

type ChatItem =
  | { role: 'USER', text: string }
  | { role: 'ASSISTANT', response: AssistantResponse }

// Un choix qui attend l'utilisateur (affiche dans la popup) : des titres ou des personnes
type Pending =
  | { kind: 'TITLE', choice: Choice }
  | { kind: 'PERSON', choice: PersonChoice }

const router = useRouter()
const pseudo = getPseudo()
const userId = getUserId()

const items = ref<ChatItem[]>([])          // la liste des bulles affichées
const prompt = ref('')                     // texte tape pour envoyer au prompt
const sending = ref(false)                 // vrai pendant que l'assistant reflechit pour afficher spinner 
const error = ref('')
const oldestId = ref<number | null>(null)  // id du plus ancien message charge (pour "Charger plus")
const hasMore = ref(false)                 // si il faut montrer lme boutton " Charger les messages precedents"
// ce qu'affiche le panneau de droite un film (TitleDetailsMovie), un acteur (TitleDetailsActor), ou rien (ferme)
const selected = ref<{ kind: 'MOVIE', title: TitleDto } | { kind: 'ACTOR', id: number, name: string } | null>(null)
const showWatchlist = ref(false)          // panneau Watchlist ouvert ou ferme
const watchlistRefresh = ref(0)            // +1 apres chaque reponse : la page Watchlist est recreee (rechargee)
const pending = ref<Pending[]>([])         // choix a faire, la popup montre le premier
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

// Attend la reponse de l'assistant (spinner), l'ajoute au chat et met ses choix dans la file de la popup.
// call = l'appel au back : ask (message tape), choose ou choosePerson (clic dans la popup)
async function answer(call: () => Promise<AssistantResponse>) {
  sending.value = true
  await scrollToBottom()
  try {
    const response = await call()
    items.value.push({ role: 'ASSISTANT', response })
    pending.value = [
      ...pending.value,
      ...response.choices.map(choice => ({ kind: 'TITLE' as const, choice })),
      ...response.personChoices.map(choice => ({ kind: 'PERSON' as const, choice })),
    ]
  } finally {
    sending.value = false
    watchlistRefresh.value++                 // l'assistant a peut-etre ajoute, retire ou note un titre
    await scrollToBottom()
  }
}

const onSend = () => run(async () => {
  const text = prompt.value.trim()
  if (!text || sending.value) return
  items.value.push({ role: 'USER', text })   // la question s'affiche tout de suite
  prompt.value = ''
  await answer(() => ask(userId!, text))
})

// Clic sur un titre ou une personne de la popup  on retire ce choix de la file puis on envoie
const onChooseTitle = (choice: Choice, titleId: number) => run(async () => {
  pending.value = pending.value.slice(1)
  await answer(() => choose(userId!, choice.action, titleId))
})

const onChoosePerson = (personId: number) => run(async () => {
  pending.value = pending.value.slice(1)
  await answer(() => choosePerson(userId!, personId))
})

// Clic sur un acteur dans la fiche d'un film  on affiche sa fiche
function openActor(id: number, name: string) {
  selected.value = { kind: 'ACTOR', id, name }
}

// Clic sur un titre (carte du chat ou titre d'un acteur) : on charge sa fiche complete au back
// (elle contient les ids des acteurs, meme pour un ancien message de l'historique), puis on l'affiche
// a droite et on ferme la watchlist pour garder de la place
const openMovie = (titleId: number) => run(async () => {
  selected.value = { kind: 'MOVIE', title: await getTitle(titleId) }
  showWatchlist.value = false
})

// Bouton Watchlist : ouvre / ferme le panneau de gauche, et ferme la fiche de droite s'il s'ouvre
function toggleWatchlist() {
  showWatchlist.value = !showWatchlist.value
  if (showWatchlist.value) selected.value = null
}

// Croix de la popup on abandonne tous les choix en attente
function onCloseChoice(open: boolean) {
  if (!open) pending.value = []
}

const card = 'bg-[color:var(--cl-secondary)] text-[color:var(--cl-quaternary)] border border-[color:var(--cl-quaternary)] shadow-[4px_4px_0_var(--cl-quaternary)]'
const button = 'justify-center bg-[color:var(--cl-tertiary)] hover:bg-[color:var(--cl-tertiary-hover)] active:bg-[color:var(--cl-tertiary-active)] focus-visible:outline-[color:var(--cl-quaternary)] text-[color:var(--cl-white)] border border-[color:var(--cl-quaternary)]'
const titleCard = 'bg-[color:var(--cl-primary)] text-[color:var(--cl-quaternary)] ring-[color:var(--cl-quaternary)]'
const input = 'bg-[color:var(--cl-primary)] text-[color:var(--cl-white)] ring-[color:var(--cl-quaternary)] focus-visible:ring-[color:var(--cl-quaternary)] placeholder:text-[color:var(--cl-white)]'
// comme sa on vas mettre directement :class="input" pour eviter d'ecrire tout le css 
</script>

<template>
  <div class="h-screen flex flex-col text-[color:var(--cl-quaternary)]">
    <header class="p-4 flex items-center justify-between border-b border-[color:var(--cl-quaternary)]">
      <div class="flex items-center gap-3">
        <!-- ouvre / ferme le panneau Watchlist -->
        <UButton :class="button" @click="toggleWatchlist">Watchlist</UButton>
        <h1 class="text-2xl font-bold text-[color:var(--cl-tertiary)]">CineLog</h1>
      </div>
      <span>{{ pseudo }}</span>
    </header>
    <div class="flex-1 flex min-h-0">
      <!-- Panneau qui coulisse aside comme main juste le sens c'est comme div-->
      <aside class="shrink-0 overflow-hidden transition-all duration-300 bg-[color:var(--cl-secondary)]"
             :class="showWatchlist ? 'w-[45vw] border-r border-[color:var(--cl-quaternary)]' : 'w-0'">
        <div class="w-[45vw] h-full overflow-y-auto [scrollbar-width:none] [&::-webkit-scrollbar]:hidden">
          <WatchlistPage :key="watchlistRefresh" />
        </div>
      </aside>

      <div class="flex-1 flex flex-col min-w-0">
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

                <div v-if="item.response.titles.length === 1" class="mt-2 cursor-pointer hover:opacity-80"
                     @click="openMovie(item.response.titles[0]!.id)">
                  <p class="font-bold text-[color:var(--cl-tertiary)]">{{ item.response.titles[0]!.title }}</p>
                  <p v-if="item.response.titles[0]!.synopsis" class="text-sm">{{ item.response.titles[0]!.synopsis }}</p>
                </div>
                <div v-else-if="item.response.titles.length" class="mt-2 flex flex-wrap gap-2">
                  <UCard v-for="t in item.response.titles" :key="t.id" class="w-36 cursor-pointer hover:opacity-80" :class="titleCard"
                         :ui="{ body: 'p-2 sm:p-2' }" @click="openMovie(t.id)">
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

        <!-- Popup de choix  -->
        <UModal
          :open="pending.length > 0"
          :title="pending[0]?.kind === 'PERSON' ? 'Choix : plusieurs personnes portent ce nom' : 'Choix : plusieurs titres correspondent'"
          description="Clique sur celui que tu veux."
          :ui="{
            content: 'bg-[color:var(--cl-secondary)] text-[color:var(--cl-quaternary)] ring-[color:var(--cl-quaternary)] shadow-[8px_8px_0_var(--cl-quaternary)] divide-[color:var(--cl-quaternary)] sm:max-w-3xl',
            title: 'text-xl font-bold text-[color:var(--cl-tertiary)]',
            description: 'text-[color:var(--cl-quaternary)] opacity-70',
            close: 'text-[color:var(--cl-quaternary)]'
          }"
          @update:open="onCloseChoice"
        >
          <template #body>
            <!-- Choix d'un titre -->
            <div v-if="pending[0]?.kind === 'TITLE'" class="flex justify-center gap-2 overflow-x-auto">
              <UButton
                v-for="t in pending[0].choice.candidates" :key="t.id" variant="ghost"
                class="w-32 shrink-0 flex-col items-stretch p-2 text-left text-[color:var(--cl-quaternary)] hover:bg-[color:var(--cl-primary)]"
                @click="onChooseTitle(pending[0].choice, t.id)"
              >
                <TitlePoster :url="t.posterUrl" :title="t.title" class="w-full aspect-[2/3]" />
                <span class="text-sm font-bold truncate">{{ t.title }}</span>
                <span class="text-xs opacity-70">{{ t.releaseYear ?? '?' }} · {{ t.type === 'MOVIE' ? 'Film' : 'Série' }}</span>
              </UButton>
            </div>

            <!-- Choix d'une personne-->
            <div v-else-if="pending[0]?.kind === 'PERSON'" class="flex justify-center gap-2 overflow-x-auto">
              <UButton
                v-for="p in pending[0].choice.candidates" :key="p.id" variant="ghost"
                class="w-32 shrink-0 flex-col items-stretch p-2 text-left text-[color:var(--cl-quaternary)] hover:bg-[color:var(--cl-primary)]"
                @click="onChoosePerson(p.id)"
              >
                <TitlePoster :url="p.knownFor.posterUrl" :title="p.knownFor.title" class="w-full aspect-[2/3]" />
                <span class="text-sm font-bold truncate">{{ p.name }}</span>
                <span class="text-xs opacity-70 truncate">connu pour {{ p.knownFor.title }}</span>
              </UButton>
            </div>
          </template>
        </UModal>

   
        <footer class="p-4 border-t border-[color:var(--cl-quaternary)]">
          <p v-if="error" class="max-w-4xl mx-auto mb-2 text-sm text-[color:var(--cl-error)]">{{ error }}</p>
          <form class="max-w-4xl mx-auto flex gap-3" @submit.prevent="onSend">
            <UInput v-model="prompt" placeholder="Ecris ta demande..." maxlength="500" class="flex-1"
                    :disabled="sending" :ui="{ base: input }" />
            <UButton type="submit" :class="button" :disabled="sending || !prompt.trim()">Envoyer</UButton>
          </form>
        </footer>
      </div>

      <!-- Fiche du titre clique -->
      <aside class="shrink-0 overflow-hidden transition-all duration-300 bg-[color:var(--cl-secondary)]"
             :class="selected ? 'w-[45vw] border-l border-[color:var(--cl-quaternary)]' : 'w-0'">
        <div v-if="selected" class="w-[45vw] h-full overflow-y-auto p-4 flex flex-col gap-4 text-[color:var(--cl-quaternary)] [scrollbar-width:none] [&::-webkit-scrollbar]:hidden">
          <UButton icon="i-lucide-x" variant="ghost" class="self-end text-[color:var(--cl-quaternary)]" @click="selected = null" />
          <!-- on navigue entre les deux fiches  -->
          <TitleDetailsMovie v-if="selected.kind === 'MOVIE'" :title="selected.title" @actor="openActor" />
          <TitleDetailsActor v-else :id="selected.id" :name="selected.name" @movie="openMovie" />
        </div>
      </aside>
    </div>
  </div>
</template>
