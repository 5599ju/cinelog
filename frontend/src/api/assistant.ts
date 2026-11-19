import { getJson, postJson } from './http'
import type { TitleType } from './watchlist'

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
  synopsis: string | null
  posterUrl: string | null
  country: string | null
  genres: string[]
  directors: string[]
  actors: string[]
}

/** Miroir du record Java AssistantDto.AssistantResponse (choices et personChoices : etape 3) */
export interface AssistantResponse {
  messages: string[]
  titles: TitleDto[]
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

/** 50 derniers messages, ou les 50 avant le message before (du plus ancien au plus recent) */
export function history(userId: number, before?: number): Promise<MessageDto[]> {
  const query = before === undefined ? '' : `?before=${before}`
  return getJson<MessageDto[]>(`/api/users/${userId}/history${query}`)
}
