import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import StatistiquesCatalogue from './StatistiquesCatalogue.vue'
import { lireStatistiques } from '../api/reportingApi.js'

vi.mock('../api/reportingApi.js', () => ({
    lireStatistiques: vi.fn()
}))

const STATISTIQUES = {
    modelesParCategorie: { Outillage: 3, vêtements: 2 },
    modelesParVendeur: { 'vendeur-1': 4, 'vendeur-2': 1 },
    variants: 5
}

const VIDES = { modelesParCategorie: {}, modelesParVendeur: {}, variants: 0 }

async function afficher() {
    const composant = mount(StatistiquesCatalogue)
    await flushPromises()
    return composant
}

describe('StatistiquesCatalogue', () => {
    beforeEach(() => {
        lireStatistiques.mockReset()
    })

    it('indique le chargement tant que le reporting n a pas répondu', () => {
        lireStatistiques.mockReturnValue(new Promise(() => {}))

        const composant = mount(StatistiquesCatalogue)

        expect(composant.find('[data-test="chargement"]').exists()).toBe(true)
    })

    it('affiche le nombre de modèles par catégorie', async () => {
        lireStatistiques.mockResolvedValue(STATISTIQUES)

        const composant = await afficher()
        const lignes = composant.findAll('[data-test="ligne-categorie"]')

        expect(lignes).toHaveLength(2)
        expect(lignes[0].text()).toContain('Outillage')
        expect(lignes[0].text()).toContain('3')
        expect(lignes[1].text()).toContain('vêtements')
        expect(composant.find('[data-test="chargement"]').exists()).toBe(false)
    })

    it('affiche le nombre de modèles par vendeur', async () => {
        lireStatistiques.mockResolvedValue(STATISTIQUES)

        const composant = await afficher()
        const lignes = composant.findAll('[data-test="ligne-vendeur"]')

        expect(lignes).toHaveLength(2)
        expect(lignes[0].text()).toContain('vendeur-1')
        expect(lignes[0].text()).toContain('4')
    })

    it('affiche le nombre de variants', async () => {
        lireStatistiques.mockResolvedValue(STATISTIQUES)

        const composant = await afficher()

        expect(composant.find('[data-test="variants"]').text()).toContain('5')
    })

    it('signale qu il n y a pas encore de données', async () => {
        lireStatistiques.mockResolvedValue(VIDES)

        const composant = await afficher()

        expect(composant.find('[data-test="aucune-donnee"]').exists()).toBe(true)
        expect(composant.find('[data-test="ligne-categorie"]').exists()).toBe(false)
    })

    it('affiche une erreur quand le reporting est injoignable', async () => {
        lireStatistiques.mockRejectedValue(new Error('indisponible'))

        const composant = await afficher()

        expect(composant.find('[data-test="erreur"]').exists()).toBe(true)
        expect(composant.find('[data-test="ligne-categorie"]').exists()).toBe(false)
    })

    it('relit les statistiques quand on clique sur Actualiser', async () => {
        lireStatistiques.mockResolvedValue(STATISTIQUES)
        const composant = await afficher()

        await composant.find('[data-test="actualiser"]').trigger('click')
        await flushPromises()

        expect(lireStatistiques).toHaveBeenCalledTimes(2)
    })
})