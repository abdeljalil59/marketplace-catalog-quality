import { afterEach, describe, expect, it, vi } from 'vitest'
import { ErreurCatalogue, listerModeles, lireModele } from './catalogApi.js'

const RESUMES = [
    { id: 'id-1', nom: 'Perceuse XR', categorie: 'Outillage', vendeur: 'vendeur-1', nombreDeVariants: 3 }
]

const DETAIL = {
    id: 'id-1',
    nom: 'Perceuse XR',
    categorie: 'Outillage',
    vendeur: 'vendeur-1',
    attributs: { marque: 'Bosch' },
    axes: ['puissance', 'couleur'],
    variants: [{ puissance: '18 V', couleur: 'rouge' }]
}

function reponse(statut, corps) {
    return {
        ok: statut >= 200 && statut < 300,
        status: statut,
        text: async () => (corps === null ? '' : JSON.stringify(corps))
    }
}

function simulerFetch(statut, corps) {
    const fetchSimule = vi.fn().mockResolvedValue(reponse(statut, corps))
    vi.stubGlobal('fetch', fetchSimule)
    return fetchSimule
}

afterEach(() => {
    vi.unstubAllGlobals()
})

describe('catalogApi : lecture', () => {
    it('liste les modèles sans filtre avec la page 0 et la taille 20', async () => {
        const fetchSimule = simulerFetch(200, RESUMES)

        const modeles = await listerModeles()

        expect(fetchSimule).toHaveBeenCalledWith('/modeles?page=0&taille=20')
        expect(modeles).toEqual(RESUMES)
    })

    it('transmet les filtres, la page et la taille', async () => {
        const fetchSimule = simulerFetch(200, RESUMES)

        await listerModeles({ categorie: 'Outillage', vendeur: 'vendeur-1', page: 2, taille: 10 })

        expect(fetchSimule).toHaveBeenCalledWith(
            '/modeles?categorie=Outillage&vendeur=vendeur-1&page=2&taille=10'
        )
    })

    it('ignore les filtres vides et encode les accents', async () => {
        const fetchSimule = simulerFetch(200, [])

        await listerModeles({ categorie: 'vêtements', vendeur: '' })

        expect(fetchSimule).toHaveBeenCalledWith('/modeles?categorie=v%C3%AAtements&page=0&taille=20')
    })

    it('lève une ErreurCatalogue quand la liste est refusée', async () => {
        simulerFetch(500, null)

        const appel = listerModeles()

        await expect(appel).rejects.toBeInstanceOf(ErreurCatalogue)
        await expect(appel).rejects.toMatchObject({ statut: 500 })
    })

    it('lit le détail d un modèle avec GET /modeles/{id}', async () => {
        const fetchSimule = simulerFetch(200, DETAIL)

        const detail = await lireModele('id-1')

        expect(fetchSimule).toHaveBeenCalledWith('/modeles/id-1')
        expect(detail).toEqual(DETAIL)
    })

    it('lève une ErreurCatalogue 404 pour un modèle inconnu', async () => {
        simulerFetch(404, null)

        const appel = lireModele('inconnu')

        await expect(appel).rejects.toBeInstanceOf(ErreurCatalogue)
        await expect(appel).rejects.toMatchObject({ statut: 404 })
    })
})