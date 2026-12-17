export class ErreurReporting extends Error {
    constructor(statut) {
        super(`Le reporting a refusé la demande (HTTP ${statut})`)
        this.name = 'ErreurReporting'
        this.statut = statut
    }
}

export async function lireStatistiques() {
    const reponse = await fetch('/statistiques')
    if (!reponse.ok) {
        throw new ErreurReporting(reponse.status)
    }
    return reponse.json()
}