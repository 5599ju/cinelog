<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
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

// Un choix qui attend l'utilisateur (affiche dans le chat, apres la question) : des titres ou des personnes
type Pending =
  | { kind: 'TITLE', choice: Choice }
  | { kind: 'PERSON', choice: PersonChoice }

// Une fiche du panneau de droite : un titre (TitleDetailsMovie) ou une personne (TitleDetailsActor)
type Sheet =
  | { kind: 'MOVIE', title: TitleDto }
  | { kind: 'ACTOR', id: number, name: string }

const router = useRouter()
const pseudo = getPseudo()
const userId = getUserId()

const items = ref<ChatItem[]>([])          // la liste des bulles affichées
const prompt = ref('')                     // texte tape pour envoyer au prompt
const sending = ref(false)                 // vrai pendant que l'assistant reflechit pour afficher spinner 
const error = ref('')
const oldestId = ref<number | null>(null)  // id du plus ancien message charge (pour "Charger plus")
const hasMore = ref(false)                 // si il faut montrer lme boutton " Charger les messages precedents"
// Fiches ouvertes dans le panneau de droite, de la plus ancienne a celle affichee (la derniere).
// On empile a chaque clic (titre -> personne -> titre...), le bouton retour depile.
const sheets = ref<Sheet[]>([])
const selected = computed(() => sheets.value.at(-1) ?? null)  // fiche affichee, null si aucune
const showDetails = ref(false)            // panneau de droite deplie ou replie (replie : les fiches sont gardees)
const showWatchlist = ref(false)          // panneau Watchlist ouvert ou ferme
const watchlistRefresh = ref(0)            // +1 apres chaque reponse : la page Watchlist est recreee (rechargee)
const pending = ref<Pending[]>([])         // choix a faire, le chat montre le premier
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

// Attend la reponse de l'assistant (spinner), l'ajoute au chat et met ses choix dans la file (affichee dans le chat).
// call = l'appel au back : ask (message tape), choose ou choosePerson (clic sur un choix du chat)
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

// Clic sur un titre ou une personne propose dans le chat : on retire ce choix de la file puis on envoie
const onChooseTitle = (choice: Choice, titleId: number) => run(async () => {
  pending.value = pending.value.slice(1)
  await answer(() => choose(userId!, choice.action, titleId))
})

const onChoosePerson = (personId: number) => run(async () => {
  pending.value = pending.value.slice(1)
  await answer(() => choosePerson(userId!, personId))
})

// Affiche une fiche a droite et replie la watchlist pour garder de la place.
// history = false : on repart de zero (clic dans le chat), true : on l'empile (clic dans une fiche, retour possible)
function showSheet(sheet: Sheet, history: boolean) {
  sheets.value = history ? [...sheets.value, sheet] : [sheet]
  showDetails.value = true
  showWatchlist.value = false
}

// Clic sur un acteur ou un realisateur dans la fiche d'un titre : on empile sa fiche
function openActor(id: number, name: string) {
  showSheet({ kind: 'ACTOR', id, name }, true)
}

// Clic sur un titre : on charge sa fiche complete au back (elle contient les ids des acteurs,
// meme pour un ancien message de l'historique). Depuis le chat on repart de zero, depuis une fiche on empile.
const loadMovie = (titleId: number, history: boolean) => run(async () => {
  showSheet({ kind: 'MOVIE', title: await getTitle(titleId) }, history)
})
const openMovie = (titleId: number) => loadMovie(titleId, false)
const openMovieFromSheet = (titleId: number) => loadMovie(titleId, true)

// Bouton retour : on revient a la fiche precedente
function back() {
  sheets.value = sheets.value.slice(0, -1)
}

// Croix : on ferme le panneau et on oublie ses fiches
function closeDetails() {
  sheets.value = []
  showDetails.value = false
}

// Bouton Watchlist ou bord du panneau : ouvre / ferme le panneau de gauche, et replie celui de droite s'il s'ouvre
function toggleWatchlist() {
  showWatchlist.value = !showWatchlist.value
  if (showWatchlist.value) showDetails.value = false
}

// Bord du panneau de droite : le replie (les fiches sont gardees) ou le deplie, en repliant la watchlist
function toggleDetails() {
  showDetails.value = !showDetails.value
  if (showDetails.value) showWatchlist.value = false
}

// Bouton "Ignorer" : on abandonne tous les choix en attente
function onSkipChoices() {
  pending.value = []
}

const card = 'bg-[color:var(--cl-secondary)] text-[color:var(--cl-quaternary)] border border-[color:var(--cl-quaternary)] shadow-[4px_4px_0_var(--cl-quaternary)]'
const button = 'justify-center bg-[color:var(--cl-tertiary)] hover:bg-[color:var(--cl-tertiary-hover)] active:bg-[color:var(--cl-tertiary-active)] focus-visible:outline-[color:var(--cl-quaternary)] text-[color:var(--cl-white)] border border-[color:var(--cl-quaternary)]'
const titleCard = 'bg-[color:var(--cl-primary)] text-[color:var(--cl-quaternary)] ring-[color:var(--cl-quaternary)]'
// petit onglet colle au bord d'un panneau, centre en hauteur, pour le deplier / replier
const edge = 'absolute top-1/2 -translate-y-1/2 z-10 px-0.5 py-4 bg-[color:var(--cl-tertiary)] hover:bg-[color:var(--cl-tertiary-hover)] text-[color:var(--cl-white)] border border-[color:var(--cl-quaternary)]'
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
             :class="showWatchlist ? 'w-[40vw] border-r border-[color:var(--cl-quaternary)]' : 'w-0'">
        <div class="w-[40vw] h-full overflow-y-auto [scrollbar-width:none] [&::-webkit-scrollbar]:hidden">
          <!-- @movie : clic sur un titre de la watchlist ou de la recherche, on ouvre sa fiche a droite -->
          <WatchlistPage :key="watchlistRefresh" @movie="openMovie" />
        </div>
      </aside>

      <!-- relative : les onglets des bords se placent par rapport a cette colonne -->
      <div class="relative flex-1 flex flex-col min-w-0">
        <!-- bord gauche : deplie / replie la watchlist -->
        <UButton :icon="showWatchlist ? 'i-lucide-chevron-left' : 'i-lucide-chevron-right'" size="xs"
                 :class="[edge, 'left-0 rounded-l-none border-l-0']"
                 :aria-label="showWatchlist ? 'Replier la watchlist' : 'Deplier la watchlist'" @click="toggleWatchlist" />
        <!-- bord droit : deplie / replie la fiche (seulement s'il y a une fiche a montrer) -->
        <UButton v-if="selected" :icon="showDetails ? 'i-lucide-chevron-right' : 'i-lucide-chevron-left'" size="xs"
                 :class="[edge, 'right-0 rounded-r-none border-r-0']"
                 :aria-label="showDetails ? 'Replier la fiche' : 'Deplier la fiche'" @click="toggleDetails" />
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

            <!-- Choix en attente : affiche dans le chat, juste apres la question de l'assistant (le premier de la file) -->
            <div v-if="pending.length && !sending" class="self-start max-w-full rounded-lg px-4 py-2 flex flex-col gap-2" :class="card">
              <p class="font-bold text-[color:var(--cl-tertiary)]">
                {{ pending[0]?.kind === 'PERSON' ? 'Plusieurs personnes portent ce nom' : 'Plusieurs titres correspondent' }} : clique sur celui que tu veux.
              </p>

              <!-- Choix d'un titre -->
              <div v-if="pending[0]?.kind === 'TITLE'" class="flex flex-wrap gap-2">
                <UCard v-for="t in pending[0].choice.candidates" :key="t.id" class="w-36 cursor-pointer hover:opacity-80" :class="titleCard"
                       :ui="{ body: 'p-2 sm:p-2' }" @click="onChooseTitle(pending[0].choice, t.id)">
                  <TitlePoster :url="t.posterUrl" :title="t.title" class="w-full aspect-[2/3]" />
                  <p class="mt-2 text-sm font-bold truncate" :title="t.title">{{ t.title }}</p>
                  <p class="text-xs opacity-70">{{ t.releaseYear ?? '?' }} · {{ t.type === 'MOVIE' ? 'Film' : 'Série' }}</p>
                </UCard>
              </div>

              <!-- Choix d'une personne -->
              <div v-else-if="pending[0]?.kind === 'PERSON'" class="flex flex-wrap gap-2">
                <UCard v-for="p in pending[0].choice.candidates" :key="p.id" class="w-36 cursor-pointer hover:opacity-80" :class="titleCard"
                       :ui="{ body: 'p-2 sm:p-2' }" @click="onChoosePerson(p.id)">
                  <TitlePoster :url="p.knownFor.posterUrl" :title="p.knownFor.title" class="w-full aspect-[2/3]" />
                  <p class="mt-2 text-sm font-bold truncate" :title="p.name">{{ p.name }}</p>
                  <p class="text-xs opacity-70 truncate">connu pour {{ p.knownFor.title }}</p>
                </UCard>
              </div>

              <UButton size="sm" variant="ghost" class="self-start underline text-[color:var(--cl-quaternary)]" @click="onSkipChoices">
                Ignorer
              </UButton>
            </div>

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

      <!-- Fiche du titre clique -->
      <aside class="shrink-0 overflow-hidden transition-all duration-300 bg-[color:var(--cl-secondary)]"
             :class="showDetails && selected ? 'w-[45vw] border-l border-[color:var(--cl-quaternary)]' : 'w-0'">
        <div v-if="selected" class="w-[45vw] h-full overflow-y-auto p-4 flex flex-col gap-4 text-[color:var(--cl-quaternary)] [scrollbar-width:none] [&::-webkit-scrollbar]:hidden">
          <div class="flex items-center">
            <!-- retour a la fiche precedente (s'il y en a une) -->
            <UButton v-if="sheets.length > 1" icon="i-lucide-arrow-left" variant="ghost" class="text-[color:var(--cl-quaternary)]"
                     aria-label="Fiche precedente" @click="back" />
            <UButton icon="i-lucide-x" variant="ghost" class="ml-auto text-[color:var(--cl-quaternary)]"
                     aria-label="Fermer" @click="closeDetails" />
          </div>
          <!-- on navigue entre les deux fiches : chaque clic empile une fiche -->
          <!-- @watchlist : la fiche a ajoute, change ou note un titre, on recharge la watchlist -->
          <TitleDetailsMovie v-if="selected.kind === 'MOVIE'" :title="selected.title" @actor="openActor"
                             @watchlist="watchlistRefresh++" />
          <TitleDetailsActor v-else :id="selected.id" :name="selected.name" @movie="openMovieFromSheet" />
        </div>
      </aside>
    </div>
  </div>
</template>
