import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import FormulaireVariant from './FormulaireVariant.vue'
import { ajouterVariant, ErreurCatalogue } from '../api/catalogApi.js'

vi.mock('../api/catalogApi.js', async (importOriginal) => ({
    ...(await importOriginal()),
    ajouterVariant: vi.fn()
}))

function monter(axes = ['couleur', 'taille']) {
    return mount(FormulaireVariant, { props: { modeleId: 'abc-123', axes } })
}

async function remplirEtEnvoyer(wrapper) {
    await wrapper.find('[data-test="axe-couleur"]').setValue('rouge')
    await wrapper.find('[data-test="axe-taille"]').setValue('M')
    await wrapper.find('form').trigger('submit')
    await flushPromises()
}

describe('FormulaireVariant', () => {
    beforeEach(() => {
        ajouterVariant.mockReset()
    })

    it('affiche un champ par axe de variation', () => {
        const wrapper = monter()

        expect(wrapper.find('[data-test="axe-couleur"]').exists()).toBe(true)
        expect(wrapper.find('[data-test="axe-taille"]').exists()).toBe(true)
    })

    it('envoie les valeurs saisies pour le produit', async () => {
        ajouterVariant.mockResolvedValue({})
        const wrapper = monter()

        await remplirEtEnvoyer(wrapper)

        expect(ajouterVariant).toHaveBeenCalledWith('abc-123', { couleur: 'rouge', taille: 'M' })
    })

    it('confirme l\'ajout et vide les champs pour le variant suivant', async () => {
        ajouterVariant.mockResolvedValue({})
        const wrapper = monter()

        await remplirEtEnvoyer(wrapper)

        expect(wrapper.find('[data-test="succes-variant"]').text()).toContain('1')
        expect(wrapper.find('[data-test="axe-couleur"]').element.value).toBe('')
        expect(wrapper.find('[data-test="axe-taille"]').element.value).toBe('')
    })

    it('refuse d\'envoyer quand une valeur manque', async () => {
        const wrapper = monter()
        await wrapper.find('[data-test="axe-couleur"]').setValue('rouge')

        await wrapper.find('form').trigger('submit')
        await flushPromises()

        expect(ajouterVariant).not.toHaveBeenCalled()
        expect(wrapper.find('[data-test="erreur-variant"]').text()).toContain('chaque axe')
    })

    it('affiche le refus du catalogue', async () => {
        ajouterVariant.mockRejectedValue(new ErreurCatalogue(409, { message: 'variant déjà existant' }))
        const wrapper = monter()

        await remplirEtEnvoyer(wrapper)

        const message = wrapper.find('[data-test="erreur-variant"]').text()
        expect(message).toContain('HTTP 409')
        expect(message).toContain('variant déjà existant')
    })

    it('affiche un message quand le catalogue est injoignable', async () => {
        ajouterVariant.mockRejectedValue(new TypeError('Failed to fetch'))
        const wrapper = monter()

        await remplirEtEnvoyer(wrapper)

        expect(wrapper.find('[data-test="erreur-variant"]').text()).toContain('injoignable')
    })

    it('explique qu\'il n\'y a rien à ajouter quand le produit n\'a pas d\'axe', () => {
        const wrapper = monter([])

        expect(wrapper.find('[data-test="sans-axe"]').exists()).toBe(true)
        expect(wrapper.find('form').exists()).toBe(false)
    })
})