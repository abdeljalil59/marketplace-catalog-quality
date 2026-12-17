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

export function soumettreModele(modele) {
    return envoyerEnPost('/modeles', modele)
}

export function ajouterVariant(modeleId, valeurs) {
    return envoyerEnPost(`/modeles/${encodeURIComponent(modeleId)}/variants`, { valeurs })
}