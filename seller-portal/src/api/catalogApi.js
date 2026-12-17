export class ErreurCatalogue extends Error {
    constructor(statut, corps) {
        super(`Le catalogue a refusé la demande (HTTP ${statut})`)
        this.name = 'ErreurCatalogue'
        this.statut = statut
        this.corps = corps
    }
}

async function lireJson(reponse) {
    const texte = await reponse.text()
    if (!texte) {
        return null
    }
    try {
        return JSON.parse(texte)
    } catch {
        return texte
    }
}

async function envoyerEnPost(url, corps) {
    const reponse = await fetch(url, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(corps)
    })
    const contenu = await lireJson(reponse)
    if (!reponse.ok) {
        throw new ErreurCatalogue(reponse.status, contenu)
    }
    return contenu
}

async function envoyerEnGet(url) {
    const reponse = await fetch(url)
    const contenu = await lireJson(reponse)
    if (!reponse.ok) {
        throw new ErreurCatalogue(reponse.status, contenu)
    }
    return contenu
}

export function soumettreModele(modele) {
    return envoyerEnPost('/modeles', modele)
}

export function ajouterVariant(modeleId, valeurs) {
    return envoyerEnPost(`/modeles/${encodeURIComponent(modeleId)}/variants`, { valeurs })
}

export function listerModeles({ categorie = '', vendeur = '', page = 0, taille = 20 } = {}) {
    const parametres = new URLSearchParams()
    if (categorie) {
        parametres.set('categorie', categorie)
    }
    if (vendeur) {
        parametres.set('vendeur', vendeur)
    }
    parametres.set('page', page)
    parametres.set('taille', taille)
    return envoyerEnGet(`/modeles?${parametres}`)
}

export function lireModele(id) {
    return envoyerEnGet(`/modeles/${encodeURIComponent(id)}`)
}