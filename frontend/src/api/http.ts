// Fonctions communes pour appeler l'API Spring en JSON.
// Tous les fichiers de api/ les utilisent : pas de fetch() éparpillé dans les composants.

// GET 
export async function getJson<T>(url: string): Promise<T> {
  const res = await fetch(url, { headers: { Accept: 'application/json' } }) // demande du JSON au serveur
  if (!res.ok) throw new Error(`HTTP ${res.status} sur ${url}`)         // fetch ne signale pas les 404/500 tout seul
  return res.json() as Promise<T>                                       // transforme la réponse en objet JS
}

// POST 
export async function postJson<B, T>(url: string, body: B): Promise<T> {
  const res = await fetch(url, {
    method: 'POST',                                                     // création de données
    headers: { 'Content-Type': 'application/json', Accept: 'application/json' }, // on envoie et on attend du JSON
    body: JSON.stringify(body)                                          // transforme l'objet en texte JSON
  })
  if (!res.ok) throw new Error(`HTTP ${res.status} sur ${url}`)
  return res.json() as Promise<T>
}