<script setup>
import { reactive, ref } from 'vue'
import { ajouterVariant, ErreurCatalogue } from '../api/catalogApi.js'

const props = defineProps({
  modeleId: { type: String, required: true },
  axes: { type: Array, required: true }
})

function valeursVides() {
  return Object.fromEntries(props.axes.map((axe) => [axe, '']))
}

const valeurs = reactive(valeursVides())
const nombreAjoutes = ref(0)
const erreur = ref(null)
const envoiEnCours = ref(false)

function messageDeRefus(e) {
  const detail = e.corps && e.corps.message ? ` : ${e.corps.message}` : ''
  return `Le catalogue a refusé le variant (HTTP ${e.statut})${detail}`
}

async function soumettre() {
  erreur.value = null
  const saisies = Object.fromEntries(
      props.axes.map((axe) => [axe, valeurs[axe].trim()])
  )
  if (Object.values(saisies).some((valeur) => valeur === '')) {
    erreur.value = 'Renseigne une valeur pour chaque axe.'
    return
  }
  envoiEnCours.value = true
  try {
    await ajouterVariant(props.modeleId, saisies)
    nombreAjoutes.value += 1
    Object.assign(valeurs, valeursVides())
  } catch (e) {
    erreur.value = e instanceof ErreurCatalogue
        ? messageDeRefus(e)
        : 'Le catalogue est injoignable, réessaie plus tard.'
  } finally {
    envoiEnCours.value = false
  }
}
</script>

<template>
  <section>
    <h2>Ajouter un variant</h2>

    <p v-if="axes.length === 0" data-test="sans-axe">
      Ce produit n'a aucun axe de variation : il n'y a pas de variant à ajouter.
    </p>

    <form v-else @submit.prevent="soumettre">
      <p>Pour chaque axe, indique la valeur de ce variant (ex. couleur = rouge).</p>
      <label v-for="axe in axes" :key="axe">
        {{ axe }}
        <input :data-test="`axe-${axe}`" v-model="valeurs[axe]" />
      </label>

      <button type="submit" data-test="envoyer-variant" :disabled="envoiEnCours">Ajouter le variant</button>

      <p v-if="nombreAjoutes > 0" data-test="succes-variant">
        Variant ajouté ({{ nombreAjoutes }} au total pour ce produit).
      </p>
      <p v-if="erreur" data-test="erreur-variant">{{ erreur }}</p>
    </form>
  </section>
</template>