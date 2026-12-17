<script setup>
import { onMounted, ref } from 'vue'
import { lireModele } from '../api/catalogApi.js'

const props = defineProps({
  modeleId: { type: String, required: true }
})
const emit = defineEmits(['ferme'])

const modele = ref(null)
const enChargement = ref(true)
const introuvable = ref(false)
const enErreur = ref(false)

async function charger() {
  enChargement.value = true
  introuvable.value = false
  enErreur.value = false
  try {
    modele.value = await lireModele(props.modeleId)
  } catch (erreur) {
    modele.value = null
    if (erreur.statut === 404) {
      introuvable.value = true
    } else {
      enErreur.value = true
    }
  } finally {
    enChargement.value = false
  }
}

onMounted(charger)
</script>

<template>
  <section>
    <button type="button" data-test="fermer" @click="emit('ferme')">Fermer</button>

    <p v-if="enChargement" data-test="chargement">Chargement…</p>
    <p v-else-if="introuvable" data-test="introuvable">Ce produit n'existe pas (ou plus).</p>
    <p v-else-if="enErreur" data-test="erreur">
      Le détail du produit est indisponible pour le moment.
    </p>
    <template v-else>
      <h2 data-test="titre">{{ modele.nom }}</h2>
      <p data-test="categorie">Catégorie : {{ modele.categorie }}</p>
      <p data-test="vendeur">Vendeur : {{ modele.vendeur }}</p>

      <h3>Fiche technique</h3>
      <table>
        <tbody>
        <tr
            v-for="(valeur, nom) in modele.attributs"
            :key="nom"
            data-test="ligne-attribut"
        >
          <td>{{ nom }}</td>
          <td>{{ valeur }}</td>
        </tr>
        </tbody>
      </table>

      <h3>Variants</h3>
      <p v-if="modele.variants.length === 0" data-test="aucun-variant">
        Aucun variant pour l'instant.
      </p>
      <table v-else>
        <thead>
        <tr>
          <th v-for="axe in modele.axes" :key="axe" data-test="entete-axe">{{ axe }}</th>
        </tr>
        </thead>
        <tbody>
        <tr v-for="(variant, index) in modele.variants" :key="index" data-test="ligne-variant">
          <td v-for="axe in modele.axes" :key="axe">{{ variant[axe] }}</td>
        </tr>
        </tbody>
      </table>
    </template>
  </section>
</template>