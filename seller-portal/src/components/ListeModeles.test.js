import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import ListeModeles from './ListeModeles.vue'
import { listerModeles } from '../api/catalogApi.js'

vi.mock('../api/catalogApi.js', () => ({
    listerModeles: vi.fn()
}))

const RESULTATS = [
    { id: 'id-1', nom: 'Perceuse XR', categorie: 'Outillage', vendeur: 'vendeur-1', nombreDeVariants: 3 },
    { id: 'id-2', nom: 'Tee-shirt', categorie: 'vêtements', vendeur: 'vendeur-2', nombreDeVariants: 6 }
]

const PAGE_PLEINE = Array.from({ length: 20 }, (_, i) => ({
    id: `id-${i}`,
    nom: `Produit ${i}`,
    categorie: 'Outillage',
    vendeur: 'vendeur-1',
    nombreDeVariants: 1
}))

async function afficher() {
    const composant = mount(ListeModeles)
    await flushPromises()
    return composant
}

async function cliquer(composant, selecteur) {
    await composant.find(selecteur).trigger('click')
    await flushPromises()
}

describe('ListeModeles', () => {
    beforeEach(() => {
        listerModeles.mockReset()
    })

    it('indique le chargement tant que le catalogue n a pas répondu', () => {
        listerModeles.mockReturnValue(new Promise(() => {}))

        const composant = mount(ListeModeles)

        expect(composant.find('[data-test="chargement"]').exists()).toBe(true)
    })

    it('charge la première page sans filtre au démarrage', async () => {
        listerModeles.mockResolvedValue(RESULTATS)

        await afficher()

        expect(listerModeles).toHaveBeenCalledWith({ categorie: '', vendeur: '', page: 0, taille: 20 })
    })

    it('affiche une ligne par modèle avec ses informations', async () => {
        listerModeles.mockResolvedValue(RESULTATS)

        const composant = await afficher()
        const lignes = composant.findAll('[data-test="ligne-modele"]')

        expect(lignes).toHaveLength(2)
        expect(lignes[0].text()).toContain('Perceuse XR')
        expect(lignes[0].text()).toContain('Outillage')
        expect(lignes[0].text()).toContain('vendeur-1')
        expect(lignes[0].text()).toContain('3')
        expect(lignes[1].text()).toContain('Tee-shirt')
        expect(composant.find('[data-test="chargement"]').exists()).toBe(false)
    })

    it('signale qu il n y a aucun produit', async () => {
        listerModeles.mockResolvedValue([])

        const composant = await afficher()

        expect(composant.find('[data-test="aucun-modele"]').exists()).toBe(true)
        expect(composant.find('[data-test="ligne-modele"]').exists()).toBe(false)
    })

    it('affiche une erreur quand le catalogue est injoignable', async () => {
        listerModeles.mockRejectedValue(new Error('indisponible'))

        const composant = await afficher()

        expect(composant.find('[data-test="erreur"]').exists()).toBe(true)
        expect(composant.find('[data-test="ligne-modele"]').exists()).toBe(false)
    })

    it('annonce la sélection d un produit avec son identifiant', async () => {
        listerModeles.mockResolvedValue(RESULTATS)
        const composant = await afficher()

        await composant.findAll('[data-test="voir-modele"]')[1].trigger('click')

        expect(composant.emitted('selection')).toEqual([['id-2']])
    })

    it('applique les filtres de catégorie et de vendeur', async () => {
        listerModeles.mockResolvedValue(RESULTATS)
        const composant = await afficher()

        await composant.find('[data-test="filtre-categorie"]').setValue('Outillage')
        await composant.find('[data-test="filtre-vendeur"]').setValue('vendeur-1')
        await cliquer(composant, '[data-test="filtrer"]')

        expect(listerModeles).toHaveBeenLastCalledWith({
            categorie: 'Outillage',
            vendeur: 'vendeur-1',
            page: 0,
            taille: 20
        })
    })

    it('désactive Précédent sur la première page', async () => {
        listerModeles.mockResolvedValue(PAGE_PLEINE)

        const composant = await afficher()

        expect(composant.find('[data-test="precedent"]').attributes('disabled')).toBeDefined()
    })

    it('désactive Suivant quand la page n est pas pleine', async () => {
        listerModeles.mockResolvedValue(RESULTATS)

        const composant = await afficher()

        expect(composant.find('[data-test="suivant"]').attributes('disabled')).toBeDefined()
    })

    it('passe à la page suivante puis revient à la précédente', async () => {
        listerModeles.mockResolvedValue(PAGE_PLEINE)
        const composant = await afficher()

        await cliquer(composant, '[data-test="suivant"]')
        expect(listerModeles).toHaveBeenLastCalledWith({ categorie: '', vendeur: '', page: 1, taille: 20 })

        await cliquer(composant, '[data-test="precedent"]')
        expect(listerModeles).toHaveBeenLastCalledWith({ categorie: '', vendeur: '', page: 0, taille: 20 })
    })

    it('revient à la première page quand on change de filtre', async () => {
        listerModeles.mockResolvedValue(PAGE_PLEINE)
        const composant = await afficher()
        await cliquer(composant, '[data-test="suivant"]')

        await composant.find('[data-test="filtre-vendeur"]').setValue('vendeur-2')
        await cliquer(composant, '[data-test="filtrer"]')

        expect(listerModeles).toHaveBeenLastCalledWith({
            categorie: '',
            vendeur: 'vendeur-2',
            page: 0,
            taille: 20
        })
    })

    it('relit la page courante quand on clique sur Actualiser', async () => {
        listerModeles.mockResolvedValue(RESULTATS)
        const composant = await afficher()

        await cliquer(composant, '[data-test="actualiser"]')

        expect(listerModeles).toHaveBeenCalledTimes(2)
    })
})