import { deleteJson, getJson, postJson, sendJson } from './http'
import type { User } from './user'
import type { TitleDto } from './assistant'

export type WatchlistStatus = 'TO_WATCH' | 'WATCHING' | 'WATCHED'

// Les statuts dans l'ordre affiche, avec leur libelle (watchlist et fiche d'un titre)
export const STATUSES: { value: WatchlistStatus, label: string }[] = [
  { value: 'TO_WATCH', label: 'À voir' },
  { value: 'WATCHING', label: 'En cours' },
  { value: 'WATCHED', label: 'Vu' },
]
export type TitleType = 'MOVIE' | 'SERIE'

/** Miroir du record Java WatchlistDto */
export interface WatchlistEntry {
  titleId: number
  title: string
  type: TitleType
  releaseYear: number | null
  posterUrl: string | null
  status: WatchlistStatus
  rating: number | null
  addedAt: string
  watchedAt: string | null
  ratedAt: string | null
}

/** Miroir du record Java TitleSummaryDto */
export interface TitleResult {
  id: number
  title: string
  type: TitleType
  releaseYear: number | null
  imdbRating: number | null
  posterUrl: string | null
}

const base = (userId: number) => `/api/users/${userId}/watchlist`

// Le front ne garde que le pseudo : on retrouve l'id dans la liste des utilisateurs
export async function getUserId(pseudo: string): Promise<number> {
  const users = await getJson<User[]>('/api/user/list')
  const user = users.find(u => u.pseudo === pseudo)
  if (!user) throw new Error(`Utilisateur inconnu : ${pseudo}`)
  return user.id
}

export function listWatchlist(userId: number): Promise<WatchlistEntry[]> {
  return getJson<WatchlistEntry[]>(base(userId))
}

export function addToWatchlist(userId: number, titleId: number, status: WatchlistStatus): Promise<WatchlistEntry> {
  return postJson(base(userId), { titleId, status })
}

export function changeStatus(userId: number, titleId: number, status: WatchlistStatus): Promise<WatchlistEntry> {
  return sendJson('PATCH', `${base(userId)}/${titleId}/status`, { status })
}

// date au format "AAAA-MM-JJ" (valeur d'un <input type="date">)
export function changeWatchedDate(userId: number, titleId: number, watchedAt: string): Promise<WatchlistEntry> {
  return sendJson('PUT', `${base(userId)}/${titleId}/watched-at`, { watchedAt })
}

export function rate(userId: number, titleId: number, rating: number): Promise<WatchlistEntry> {
  return sendJson('PUT', `${base(userId)}/${titleId}/rating`, { rating })
}

export function removeFromWatchlist(userId: number, titleId: number): Promise<void> {
  return deleteJson(`${base(userId)}/${titleId}`)
}

// Titres contenant le texte (sans tenir compte de la casse), les plus votés d'abord
export function searchTitles(text: string): Promise<TitleResult[]> {
  return getJson<TitleResult[]>(`/api/titles/search?q=${encodeURIComponent(text)}`)
}

// Fiche complete d'un titre (panneau de droite, quand on clique sur un film d'un acteur)
export function getTitle(id: number): Promise<TitleDto> {
  return getJson<TitleDto>(`/api/titles/${id}`)
}

// Titres d'une personne (acteur ou realisateur), les plus votes d'abord
export function personTitles(personId: number): Promise<TitleResult[]> {
  return getJson<TitleResult[]>(`/api/persons/${personId}/titles`)
}
