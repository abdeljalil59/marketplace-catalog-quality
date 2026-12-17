import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import DetailModele from './DetailModele.vue'
import { lireModele } from '../api/catalogApi.js'

vi.mock('../api/catalogApi.js', () => ({
    lireModele: vi.fn()
}))

const DETAIL = {
    id: 'id-1',
    nom: 'Perceuse XR',
    categorie: 'Outillage',
    vendeur: 'vendeur-1',
    attributs: { marque: 'Bosch', garantie: '2 ans' },
    axes: ['puissance', 'couleur'],
    variants: [
        { puissance: '18 V', couleur: 'rouge' },
        { puissance: '12 V', couleur: 'bleu' }
    ]
}

async function afficher() {
    const composant = mount(DetailModele, { props: { modeleId: 'id-1' } })
    await flushPromises()
    return composant
}

describe('DetailModele', () => {
    beforeEach(() => {
        lireModele.mockReset()
    })

    it('indique le chargement tant que le catalogue n a pas répondu', () => {
        lireModele.mockReturnValue(new Promise(() => {}))

        const composant = mount(DetailModele, { props: { modeleId: 'id-1' } })

        expect(composant.find('[data-test="chargement"]').exists()).toBe(true)
    })

    it('lit le modèle demandé', async () => {
        lireModele.mockResolvedValue(DETAIL)

        await afficher()

        expect(lireModele).toHaveBeenCalledWith('id-1')
    })

    it('affiche le nom, la catégorie et le vendeur', async () => {
        lireModele.mockResolvedValue(DETAIL)

        const composant = await afficher()

        expect(composant.find('[data-test="titre"]').text()).toContain('Perceuse XR')
        expect(composant.find('[data-test="categorie"]').text()).toContain('Outillage')
        expect(composant.find('[data-test="vendeur"]').text()).toContain('vendeur-1')
        expect(composant.find('[data-test="chargement"]').exists()).toBe(false)
    })

    it('affiche la fiche technique, une ligne par caractéristique', async () => {
        lireModele.mockResolvedValue(DETAIL)

        const composant = await afficher()
        const lignes = composant.findAll('[data-test="ligne-attribut"]')

        expect(lignes).toHaveLength(2)
        expect(lignes[0].text()).toContain('marque')
        expect(lignes[0].text()).toContain('Bosch')
        expect(lignes[1].text()).toContain('garantie')
    })

    it('affiche les variants avec une colonne par axe, dans l ordre des axes', async () => {
        lireModele.mockResolvedValue(DETAIL)

        const composant = await afficher()
        const entetes = composant.findAll('[data-test="entete-axe"]')
        const lignes = composant.findAll('[data-test="ligne-variant"]')

        expect(entetes.map(e => e.text())).toEqual(['puissance', 'couleur'])
        expect(lignes).toHaveLength(2)
        expect(lignes[0].findAll('td').map(c => c.text())).toEqual(['18 V', 'rouge'])
        expect(lignes[1].findAll('td').map(c => c.text())).toEqual(['12 V', 'bleu'])
    })

    it('signale qu il n y a pas encore de variant', async () => {
        lireModele.mockResolvedValue({ ...DETAIL, variants: [] })

        const composant = await afficher()

        expect(composant.find('[data-test="aucun-variant"]').exists()).toBe(true)
        expect(composant.find('[data-test="ligne-variant"]').exists()).toBe(false)
    })

    it('indique qu un produit est introuvable quand le catalogue répond 404', async () => {
        lireModele.mockRejectedValue(Object.assign(new Error('absent'), { statut: 404 }))

        const composant = await afficher()

        expect(composant.find('[data-test="introuvable"]').exists()).toBe(true)
        expect(composant.find('[data-test="erreur"]').exists()).toBe(false)
    })

    it('affiche une erreur quand le catalogue est injoignable', async () => {
        lireModele.mockRejectedValue(new Error('indisponible'))

        const composant = await afficher()

        expect(composant.find('[data-test="erreur"]').exists()).toBe(true)
        expect(composant.find('[data-test="introuvable"]').exists()).toBe(false)
    })

    it('annonce la fermeture quand on clique sur Fermer', async () => {
        lireModele.mockResolvedValue(DETAIL)
        const composant = await afficher()

        await composant.find('[data-test="fermer"]').trigger('click')

        expect(composant.emitted('ferme')).toHaveLength(1)
    })
})