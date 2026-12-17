import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import App from './App.vue'
import FormulaireModele from './components/FormulaireModele.vue'
import FormulaireVariant from './components/FormulaireVariant.vue'

describe('App', () => {
    it('affiche le titre du portail vendeur', () => {
        const wrapper = mount(App)
        expect(wrapper.find('h1').text()).toBe('Portail vendeur')
    })

    it('affiche le formulaire de création de produit', () => {
        const wrapper = mount(App)
        expect(wrapper.findComponent(FormulaireModele).exists()).toBe(true)
    })

    it('n\'affiche pas le formulaire de variant tant qu\'aucun produit n\'est créé', () => {
        const wrapper = mount(App)
        expect(wrapper.findComponent(FormulaireVariant).exists()).toBe(false)
    })

    it('affiche le formulaire de variant une fois le produit créé', async () => {
        const wrapper = mount(App)

        wrapper.findComponent(FormulaireModele).vm.$emit('cree', { id: 'abc-123', axes: ['couleur'] })
        await wrapper.vm.$nextTick()

        const variant = wrapper.findComponent(FormulaireVariant)
        expect(variant.exists()).toBe(true)
        expect(variant.props()).toEqual({ modeleId: 'abc-123', axes: ['couleur'] })
    })
})