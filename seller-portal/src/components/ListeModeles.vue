<script setup>
import { computed, onMounted, ref } from 'vue'
import { listerModeles } from '../api/catalogApi.js'

const TAILLE = 20

const emit = defineEmits(['selection'])

const modeles = ref([])
const enChargement = ref(true)
const enErreur = ref(false)
const page = ref(0)
const categorie = ref('')
const vendeur = ref('')
const filtreApplique = ref({ categorie: '', vendeur: '' })

const pagePleine = computed(() => modeles.value.length >= TAILLE)

async function charger() {
  enChargement.value = true
  enErreur.value = false
  try {
    modeles.value = await listerModeles({
      categorie: filtreApplique.value.categorie,
      vendeur: filtreApplique.value.vendeur,
      page: page.value,
      taille: TAILLE
    })
  } catch {
    modeles.value = []
    enErreur.value = true
  } finally {
    enChargement.value = false
  }
}

function filtrer() {
  filtreApplique.value = { categorie: categorie.value, vendeur: vendeur.value }
  page.value = 0
  return charger()
}

function changerDePage(decalage) {
  page.value += decalage
  return charger()
}

onMounted(charger)
</script>

<template>
  <section>
    <h2>Produits du catalogue</h2>

    <div>
      <label>Catégorie
        <input v-model="categorie" data-test="filtre-categorie" />
      </label>
      <label>Vendeur
        <input v-model="vendeur" data-test="filtre-vendeur" />
      </label>
      <button type="button" data-test="filtrer" @click="filtrer">Filtrer</button>
      <button type="button" data-test="actualiser" @click="charger">Actualiser</button>
    </div>

    <p v-if="enChargement" data-test="chargement">Chargement…</p>
    <p v-else-if="enErreur" data-test="erreur">
      La liste des produits est indisponible pour le moment.
    </p>
    <p v-else-if="modeles.length === 0" data-test="aucun-modele">Aucun produit.</p>
    <table v-else>
      <thead>
      <tr>
        <th>Nom</th>
        <th>Catégorie</th>
        <th>Vendeur</th>
        <th>Variants</th>
        <th></th>
      </tr>
      </thead>
      <tbody>
      <tr v-for="modele in modeles" :key="modele.id" data-test="ligne-modele">
        <td>{{ modele.nom }}</td>
        <td>{{ modele.categorie }}</td>
        <td>{{ modele.vendeur }}</td>
        <td>{{ modele.nombreDeVariants }}</td>
        <td>
          <button type="button" data-test="voir-modele" @click="emit('selection', modele.id)">
            Voir
          </button>
        </td>
      </tr>
      </tbody>
    </table>

    <div>
      <button
          type="button"
          data-test="precedent"
          :disabled="enChargement || page === 0"
          @click="changerDePage(-1)"
      >Précédent</button>
      <span>Page {{ page + 1 }}</span>
      <button
          type="button"
          data-test="suivant"
          :disabled="enChargement || !pagePleine"
          @click="changerDePage(1)"
      >Suivant</button>
    </div>
  </section>
</template>