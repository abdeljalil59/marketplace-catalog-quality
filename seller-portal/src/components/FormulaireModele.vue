<script setup>
import { ref } from 'vue'
import { soumettreModele, ErreurCatalogue } from '../api/catalogApi.js'

const emit = defineEmits(['cree'])

const nom = ref('')
const categorie = ref('')
const vendeur = ref('')
const axesTexte = ref('')
const attributs = ref([{ cle: '', valeur: '' }])

const idCree = ref(null)
const erreur = ref(null)
const envoiEnCours = ref(false)

function ajouterLigne() {
  attributs.value.push({ cle: '', valeur: '' })
}

function construireModele() {
  const attributsSaisis = {}
  for (const ligne of attributs.value) {
    const cle = ligne.cle.trim()
    if (cle !== '') {
      attributsSaisis[cle] = ligne.valeur.trim()
    }
  }
  const axes = axesTexte.value
      .split(',')
      .map((axe) => axe.trim())
      .filter((axe) => axe !== '')
  return {
    nom: nom.value.trim(),
    categorie: categorie.value.trim(),
    vendeur: vendeur.value.trim(),
    attributs: attributsSaisis,
    axes
  }
}

function messageDeRefus(e) {
  const detail = e.corps && e.corps.message ? ` : ${e.corps.message}` : ''
  return `Le catalogue a refusé le produit (HTTP ${e.statut})${detail}`
}

async function soumettre() {
  idCree.value = null
  erreur.value = null
  envoiEnCours.value = true
  try {
    const modele = construireModele()
    const resultat = await soumettreModele(modele)
    idCree.value = resultat.id
    emit('cree', { id: resultat.id, axes: modele.axes })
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
  <form @submit.prevent="soumettre">
    <h2>Créer un produit</h2>

    <label>Nom <input data-test="nom" v-model="nom" /></label>
    <label>Catégorie <input data-test="categorie" v-model="categorie" /></label>
    <label>Vendeur <input data-test="vendeur" v-model="vendeur" /></label>

    <fieldset>
      <legend>Fiche technique (identique pour toutes les versions)</legend>
      <p>Une caractéristique par ligne : son nom à gauche, sa valeur à droite.</p>
      <div v-for="(ligne, index) in attributs" :key="index">
        <input :data-test="`attribut-cle-${index}`" v-model="ligne.cle" placeholder="nom (ex. marque)" />
        <input :data-test="`attribut-valeur-${index}`" v-model="ligne.valeur" placeholder="valeur (ex. Bosch)" />
      </div>
      <button type="button" data-test="ajouter-attribut" @click="ajouterLigne">Ajouter une caractéristique</button>
    </fieldset>

    <label>
      Axes de variation (ce qui change d'une version à l'autre)
      <input data-test="axes" v-model="axesTexte" placeholder="couleur, taille" />
    </label>

    <button type="submit" data-test="envoyer" :disabled="envoiEnCours">Créer le produit</button>

    <p v-if="idCree" data-test="succes">Produit créé (identifiant : {{ idCree }})</p>
    <p v-if="erreur" data-test="erreur">{{ erreur }}</p>
  </form>
</template>