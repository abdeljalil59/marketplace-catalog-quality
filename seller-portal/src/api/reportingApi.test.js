import { afterEach, describe, expect, it, vi } from 'vitest'
import { ErreurReporting, lireStatistiques } from './reportingApi.js'

const STATISTIQUES = {
    modelesParCategorie: { Outillage: 3 },
    modelesParVendeur: { 'vendeur-1': 3 },
    variants: 5
}

function reponse(statut, corps) {
    return {
        ok: statut >= 200 && statut < 300,
        status: statut,
        json: async () => corps
    }
}

afterEach(() => {
    vi.unstubAllGlobals()
})

describe('reportingApi', () => {
    it('lit les statistiques avec GET /statistiques', async () => {
        const fetchSimule = vi.fn().mockResolvedValue(reponse(200, STATISTIQUES))
        vi.stubGlobal('fetch', fetchSimule)

        const statistiques = await lireStatistiques()

        expect(fetchSimule).toHaveBeenCalledWith('/statistiques')
        expect(statistiques).toEqual(STATISTIQUES)
    })

    it('lève une ErreurReporting avec le statut quand le service refuse', async () => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValue(reponse(503, null)))

        const appel = lireStatistiques()

        await expect(appel).rejects.toBeInstanceOf(ErreurReporting)
        await expect(appel).rejects.toMatchObject({ statut: 503 })
    })
})