import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import App from './App.vue'
import { listerModeles, lireModele } from './api/catalogApi.js'
import { lireStatistiques } from './api/reportingApi.js'

vi.mock('./api/catalogApi.js', () => ({
    listerModeles: vi.fn(),
    lireModele: vi.fn(),
    soumettreModele: vi.fn(),
    ajouterVariant: vi.fn()
}))

vi.mock('./api/reportingApi.js', () => ({
    lireStatistiques: vi.fn()
}))

const RESUME = {
    id: 'id-1',
    nom: 'Perceuse XR',
    categorie: 'Outillage',
    vendeur: 'vendeur-1',
    nombreDeVariants: 1
}

const DETAIL = {
    id: 'id-1',
    nom: 'Perceuse XR',
    categorie: 'Outillage',
    vendeur: 'vendeur-1',
    attributs: { marque: 'Bosch' },
    axes: ['couleur'],
    variants: [{ couleur: 'rouge' }]
}

async function afficher() {
    const composant = mount(App)
    await flushPromises()
    return composant
}

describe('App : liste et détail des produits', () => {
    beforeEach(() => {
        listerModeles.mockReset()
        lireModele.mockReset()
        lireStatistiques.mockReset()
        listerModeles.mockResolvedValue([RESUME])
        lireModele.mockResolvedValue(DETAIL)
        lireStatistiques.mockResolvedValue({
            modelesParCategorie: {},
            modelesParVendeur: {},
            variants: 0
        })
    })

    it('affiche la liste des produits', async () => {
        const composant = await afficher()

        expect(composant.find('[data-test="ligne-modele"]').text()).toContain('Perceuse XR')
    })

    it('n affiche aucun détail au départ', async () => {
        const composant = await afficher()

        expect(composant.find('[data-test="titre"]').exists()).toBe(false)
    })

    it('ouvre le détail du produit choisi dans la liste', async () => {
        const composant = await afficher()

        await composant.find('[data-test="voir-modele"]').trigger('click')
        await flushPromises()

        expect(lireModele).toHaveBeenCalledWith('id-1')
        expect(composant.find('[data-test="titre"]').text()).toContain('Perceuse XR')
    })

    it('ferme le détail quand on clique sur Fermer', async () => {
        const composant = await afficher()
        await composant.find('[data-test="voir-modele"]').trigger('click')
        await flushPromises()

        await composant.find('[data-test="fermer"]').trigger('click')

        expect(composant.find('[data-test="titre"]').exists()).toBe(false)
    })
})