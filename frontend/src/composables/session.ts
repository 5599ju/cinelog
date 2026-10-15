const KEY = 'cinelog.pseudo'

export function setPseudo(pseudo: string): void {
  localStorage.setItem(KEY, pseudo)
}

export function getPseudo(): string | null {
  return localStorage.getItem(KEY)
}