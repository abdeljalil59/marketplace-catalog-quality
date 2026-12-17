import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import FormulaireModele from './FormulaireModele.vue'
import { soumettreModele, ErreurCatalogue } from '../api/catalogApi.js'

vi.mock('../api/catalogApi.js', async (importOriginal) => ({
    ...(await importOriginal()),
    soumettreModele: vi.fn()
}))

async function remplirEtEnvoyer(wrapper) {
    await wrapper.find('[data-test="nom"]').setValue('Visseuse HD')
    await wrapper.find('[data-test="categorie"]').setValue('outillage')
    await wrapper.find('[data-test="vendeur"]').setValue('vendeur-1')
    await wrapper.find('[data-test="attribut-cle-0"]').setValue('marque')
    await wrapper.find('[data-test="attribut-valeur-0"]').setValue('Bosch')
    await wrapper.find('[data-test="axes"]').setValue('couleur, taille')
    await wrapper.find('form').trigger('submit')
    await flushPromises()
}

describe('FormulaireModele', () => {
    beforeEach(() => {
        soumettreModele.mockReset()
    })

    it('envoie le produit saisi au catalogue', async () => {
        soumettreModele.mockResolvedValue({ id: 'abc-123' })
        const wrapper = mount(FormulaireModele)

        await remplirEtEnvoyer(wrapper)

        expect(soumettreModele).toHaveBeenCalledWith({
            nom: 'Visseuse HD',
            categorie: 'outillage',
            vendeur: 'vendeur-1',
            attributs: { marque: 'Bosch' },
            axes: ['couleur', 'taille']
        })
    })

    it('affiche l\'identifiant du produit créé', async () => {
        soumettreModele.mockResolvedValue({ id: 'abc-123' })
        const wrapper = mount(FormulaireModele)

        await remplirEtEnvoyer(wrapper)

        expect(wrapper.find('[data-test="succes"]').text()).toContain('abc-123')
        expect(wrapper.find('[data-test="erreur"]').exists()).toBe(false)
    })

    it('signale le produit créé et ses axes au reste de l\'écran', async () => {
        soumettreModele.mockResolvedValue({ id: 'abc-123' })
        const wrapper = mount(FormulaireModele)

        await remplirEtEnvoyer(wrapper)

        expect(wrapper.emitted('cree')).toEqual([[{ id: 'abc-123', axes: ['couleur', 'taille'] }]])
    })

    it('ignore les lignes d\'attribut vides et les axes vides', async () => {
        soumettreModele.mockResolvedValue({ id: 'abc-123' })
        const wrapper = mount(FormulaireModele)
        await wrapper.find('[data-test="nom"]').setValue('Visseuse HD')
        await wrapper.find('[data-test="axes"]').setValue(' , ')

        await wrapper.find('form').trigger('submit')
        await flushPromises()

        const envoye = soumettreModele.mock.calls[0][0]
        expect(envoye.attributs).toEqual({})
        expect(envoye.axes).toEqual([])
    })

    it('ajoute une ligne d\'attribut quand on clique sur le bouton', async () => {
        const wrapper = mount(FormulaireModele)

        expect(wrapper.find('[data-test="attribut-cle-1"]').exists()).toBe(false)
        await wrapper.find('[data-test="ajouter-attribut"]').trigger('click')

        expect(wrapper.find('[data-test="attribut-cle-1"]').exists()).toBe(true)
    })

    it('affiche le refus du catalogue', async () => {
        soumettreModele.mockRejectedValue(new ErreurCatalogue(400, { message: 'nom obligatoire' }))
        const wrapper = mount(FormulaireModele)

        await remplirEtEnvoyer(wrapper)

        const message = wrapper.find('[data-test="erreur"]').text()
        expect(message).toContain('HTTP 400')
        expect(message).toContain('nom obligatoire')
        expect(wrapper.find('[data-test="succes"]').exists()).toBe(false)
    })

    it('affiche un message quand le catalogue est injoignable', async () => {
        soumettreModele.mockRejectedValue(new TypeError('Failed to fetch'))
        const wrapper = mount(FormulaireModele)

        await remplirEtEnvoyer(wrapper)

        expect(wrapper.find('[data-test="erreur"]').text()).toContain('injoignable')
    })

    it('désactive le bouton pendant l\'envoi', async () => {
        let terminer
        soumettreModele.mockReturnValue(new Promise((resolve) => { terminer = resolve }))
        const wrapper = mount(FormulaireModele)

        await wrapper.find('form').trigger('submit')

        expect(wrapper.find('[data-test="envoyer"]').attributes('disabled')).toBeDefined()
        terminer({ id: 'abc-123' })
        await flushPromises()
        expect(wrapper.find('[data-test="envoyer"]').attributes('disabled')).toBeUndefined()
    })
})