const KEY = 'cinelog.pseudo'

export function setPseudo(pseudo: string): void {
  localStorage.setItem(KEY, pseudo)
}

export function getPseudo(): string | null {
  return localStorage.getItem(KEY)
}

export function setUserId(id: number): void {
  sessionStorage.setItem('userId', String(id))
}

export function getUserId(): number | null {
  const value = sessionStorage.getItem('userId')
  return value === null ? null : Number(value)
}