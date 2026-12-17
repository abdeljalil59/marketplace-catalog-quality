<script setup>
import { computed, onMounted, ref } from 'vue'
import { lireStatistiques } from '../api/reportingApi.js'

const statistiques = ref(null)
const enChargement = ref(true)
const enErreur = ref(false)

const vide = computed(() =>
    statistiques.value !== null
    && Object.keys(statistiques.value.modelesParCategorie).length === 0
    && Object.keys(statistiques.value.modelesParVendeur).length === 0
    && statistiques.value.variants === 0
)

async function charger() {
  enChargement.value = true
  enErreur.value = false
  try {
    statistiques.value = await lireStatistiques()
  } catch {
    statistiques.value = null
    enErreur.value = true
  } finally {
    enChargement.value = false
  }
}

onMounted(charger)
</script>

<template>
  <section>
    <h2>Statistiques du catalogue</h2>
    <button type="button" data-test="actualiser" @click="charger">Actualiser</button>

    <p v-if="enChargement" data-test="chargement">Chargement…</p>
    <p v-else-if="enErreur" data-test="erreur">
      Les statistiques sont indisponibles pour le moment.
    </p>
    <p v-else-if="vide" data-test="aucune-donnee">Aucune donnée pour l'instant.</p>
    <template v-else>
      <h3>Modèles par catégorie</h3>
      <table>
        <tbody>
        <tr
            v-for="(nombre, categorie) in statistiques.modelesParCategorie"
            :key="categorie"
            data-test="ligne-categorie"
        >
          <td>{{ categorie }}</td>
          <td>{{ nombre }}</td>
        </tr>
        </tbody>
      </table>

      <h3>Modèles par vendeur</h3>
      <table>
        <tbody>
        <tr
            v-for="(nombre, vendeur) in statistiques.modelesParVendeur"
            :key="vendeur"
            data-test="ligne-vendeur"
        >
          <td>{{ vendeur }}</td>
          <td>{{ nombre }}</td>
        </tr>
        </tbody>
      </table>

      <p data-test="variants">Variants : {{ statistiques.variants }}</p>
    </template>
  </section>
</template>