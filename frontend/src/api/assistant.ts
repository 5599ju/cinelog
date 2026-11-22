import { getJson, postFile, postJson } from './http'
import type { TitleResult, TitleType } from './watchlist'

/** Miroir du record Java AssistantDto.AssistantRequest */
interface AssistantRequest {
  message: string
}

/** Miroir du record Java TitleDto (fiche complete d'un titre) */
export interface TitleDto {
  id: number
  imdbId: string
  title: string
  type: TitleType
  releaseYear: number | null
  duration: number | null
  episodeCount: number | null
  imdbRating: number | null
  imdbVotes: number | null
  synopsis: string | null
  posterUrl: string | null
  country: string | null
  genres: string[]
  directors: string[]
  actors: string[]
  directorIds: number[]   
  actorIds: number[]      
}

/** Action comprise par l'assistant (ADD, SIMILAR...) : le front ne la lit pas, il la renvoie telle quelle avec le choix */
export type AssistantAction = Record<string, unknown>

/** Miroir du record Java AssistantDto.Choice : plusieurs titres possibles pour une action */
export interface Choice {
  action: AssistantAction
  candidates: TitleResult[]
}

/** Miroir du record Java AssistantDto.PersonCandidate : une personne et son titre le plus connu */
export interface PersonCandidate {
  id: number
  name: string
  knownFor: TitleResult
}

/** Miroir du record Java AssistantDto.PersonChoice : plusieurs personnes ont le meme nom */
export interface PersonChoice {
  candidates: PersonCandidate[]
}

/** Miroir du record Java AssistantDto.Undo : une action a annuler, le front la renvoie telle quelle */
export interface Undo {
  label: string            // "l'ajout de Dune"
  before: unknown[]        // etat des titres avant l'action (le front ne le lit pas)
}

/** Miroir du record Java AssistantDto.AssistantResponse */
export interface AssistantResponse {
  messages: string[]
  titles: TitleDto[]
  choices: Choice[]
  personChoices: PersonChoice[]
  undos: Undo[]
}

/** Miroir du record Java AssistantDto.ChoiceRequest */
interface ChoiceRequest {
  action: AssistantAction
  titleId: number
}

/** Miroir du record Java AssistantDto.PersonChoiceRequest */
interface PersonChoiceRequest {
  personId: number
}

/** Miroir du record Java AssistantDto.RecommendAnyRequest : le filtre de l'action RECOMMEND, renvoye tel quel */
interface RecommendAnyRequest {
  filter: unknown
}

/** Miroir du record Java ChatDto.MessageDto */
export interface MessageDto {
  id: number
  role: 'USER' | 'ASSISTANT'
  content: string        // USER : le texte tape ; ASSISTANT : l'AssistantResponse en JSON
  createdAt: string
}

/** Nombre de messages par page d'historique (PAGE_SIZE dans ChatService) */
export const HISTORY_PAGE_SIZE = 50

/** Envoie un message a l'assistant IA */
export function ask(userId: number, message: string): Promise<AssistantResponse> {
  return postJson<AssistantRequest, AssistantResponse>(`/api/users/${userId}/assistant`, { message })
}

/** L'utilisateur a choisi un titre parmi choices : l'assistant execute l'action sur ce titre */
export function choose(userId: number, action: AssistantAction, titleId: number): Promise<AssistantResponse> {
  return postJson<ChoiceRequest, AssistantResponse>(`/api/users/${userId}/assistant/choice`, { action, titleId })
}

/** L'utilisateur a choisi une personne parmi personChoices : l'assistant affiche ses titres */
export function choosePerson(userId: number, personId: number): Promise<AssistantResponse> {
  return postJson<PersonChoiceRequest, AssistantResponse>(`/api/users/${userId}/assistant/person-choice`, { personId })
}

/** Bouton "Ignorer" d'un choix RECOMMEND (passe l'etape) : recommandations a partir de tous les films aimes */
export function recommendAny(userId: number, filter: unknown): Promise<AssistantResponse> {
  return postJson<RecommendAnyRequest, AssistantResponse>(`/api/users/${userId}/assistant/recommend-any`, { filter })
}

/** Lien "Annuler" sous un message : remet la watchlist comme avant cette action */
export function undo(userId: number, action: Undo): Promise<AssistantResponse> {
  return postJson<Undo, AssistantResponse>(`/api/users/${userId}/assistant/undo`, action)
}

/** 50 derniers messages, ou les 50 avant le message before (du plus ancien au plus recent) */
export function history(userId: number, before?: number): Promise<MessageDto[]> {
  const query = before === undefined ? '' : `?before=${before}`
  return getJson<MessageDto[]>(`/api/users/${userId}/history${query}`)
}

/** Importe l'historique Netflix (NetflixViewingHistory.csv)*/
export function importNetflix(userId: number, file: File): Promise<AssistantResponse> {
  return postFile<AssistantResponse>(`/api/users/${userId}/assistant/import-netflix`, file)
}
