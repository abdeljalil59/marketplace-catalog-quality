import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { soumettreModele, ajouterVariant, ErreurCatalogue } from './catalogApi.js'

function reponse(statut, corps) {
    return {
        ok: statut >= 200 && statut < 300,
        status: statut,
        text: async () => (corps === undefined ? '' : JSON.stringify(corps))
    }
}

describe('catalogApi', () => {
    let fetchSimule

    beforeEach(() => {
        fetchSimule = vi.fn()
        vi.stubGlobal('fetch', fetchSimule)
    })

    afterEach(() => {
        vi.unstubAllGlobals()
    })

    it('soumettreModele envoie un POST /modeles avec le corps en JSON', async () => {
        fetchSimule.mockResolvedValue(reponse(201, { id: 'abc-123' }))
        const modele = {
            nom: 'Visseuse HD',
            categorie: 'outillage',
            vendeur: 'vendeur-1',
            attributs: { marque: 'Bosch' },
            axes: ['couleur']
        }

        await soumettreModele(modele)

        expect(fetchSimule).toHaveBeenCalledTimes(1)
        const [url, options] = fetchSimule.mock.calls[0]
        expect(url).toBe('/modeles')
        expect(options.method).toBe('POST')
        expect(options.headers['Content-Type']).toBe('application/json')
        expect(JSON.parse(options.body)).toEqual(modele)
    })

    it('soumettreModele retourne le contenu de la réponse (l\'identifiant)', async () => {
        fetchSimule.mockResolvedValue(reponse(201, { id: 'abc-123' }))

        const resultat = await soumettreModele({ nom: 'x' })

        expect(resultat).toEqual({ id: 'abc-123' })
    })

    it('soumettreModele lève une ErreurCatalogue quand le catalogue refuse', async () => {
        fetchSimule.mockResolvedValue(reponse(400, { message: 'nom obligatoire' }))

        const appel = soumettreModele({ nom: '' })

        await expect(appel).rejects.toBeInstanceOf(ErreurCatalogue)
        await expect(appel).rejects.toMatchObject({
            statut: 400,
            corps: { message: 'nom obligatoire' }
        })
    })

    it('ajouterVariant envoie un POST /modeles/{id}/variants avec les valeurs', async () => {
        fetchSimule.mockResolvedValue(reponse(201, {}))

        await ajouterVariant('abc-123', { couleur: 'rouge' })

        const [url, options] = fetchSimule.mock.calls[0]
        expect(url).toBe('/modeles/abc-123/variants')
        expect(options.method).toBe('POST')
        expect(JSON.parse(options.body)).toEqual({ valeurs: { couleur: 'rouge' } })
    })

    it('accepte une réponse sans corps (ex. 204)', async () => {
        fetchSimule.mockResolvedValue(reponse(204))

        const resultat = await ajouterVariant('abc-123', { couleur: 'rouge' })

        expect(resultat).toBeNull()
    })
})