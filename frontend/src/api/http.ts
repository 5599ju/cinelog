async function errorFrom(res: Response, url: string): Promise<Error> {
  const body = await res.json().catch(() => null)                     // pas du JSON (ex : 500 brut) → null
  return new Error(body?.detail ?? `HTTP ${res.status} sur ${url}`)  // message du back ({"message": ...}), sinon message générique
}

// GET
export async function getJson<T>(url: string): Promise<T> {
  const res = await fetch(url, { headers: { Accept: 'application/json' } }) // demande du JSON au serveur
  if (!res.ok) throw await errorFrom(res, url)                              // fetch ne signale pas les 404/500 tout seul
  return res.json() as Promise<T>                                           // transforme la réponse en objet JS
}

// POST
export async function postJson<B, T>(url: string, body: B): Promise<T> {
  const res = await fetch(url, {
    method: 'POST',                                                         // création de données
    headers: { 'Content-Type': 'application/json', Accept: 'application/json' }, // on envoie et on attend du JSON
    body: JSON.stringify(body)                                              // transforme l'objet en texte JSON
  })
  if (!res.ok) throw await errorFrom(res, url)
  return res.json() as Promise<T>
}

// PATCH, PUT
export async function sendJson<B, T>(method: 'PATCH' | 'PUT', url: string, body: B): Promise<T> {
  const res = await fetch(url, {
    method,                                                                 // modification de données
    headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
    body: JSON.stringify(body)
  })
  if (!res.ok) throw await errorFrom(res, url)
  return res.json() as Promise<T>
}

// DELETE
export async function deleteJson(url: string): Promise<void> {
  const res = await fetch(url, { method: 'DELETE' })
  if (!res.ok) throw await errorFrom(res, url)                              // 204 : pas de corps à lire
}

export async function postFile<T>(url: string, file: File): Promise<T> {
  const form = new FormData()
  form.append('file', file)
  const res = await fetch(url, { method: 'POST', headers: { Accept: 'application/json' }, body: form })
  if (!res.ok) throw await errorFrom(res, url)
  return res.json() as Promise<T>
}
