<script setup>
import { ref } from 'vue'
import FormulaireModele from './components/FormulaireModele.vue'
import FormulaireVariant from './components/FormulaireVariant.vue'
import ListeModeles from './components/ListeModeles.vue'
import DetailModele from './components/DetailModele.vue'
import StatistiquesCatalogue from './components/StatistiquesCatalogue.vue'

const modeleCree = ref(null)
const modeleSelectionne = ref(null)
const versionListe = ref(0)

function surCreation(modele) {
  modeleCree.value = modele
  versionListe.value++
}
</script>

<template>
  <main>
    <h1>Portail vendeur</h1>
    <FormulaireModele @cree="surCreation" />
    <FormulaireVariant
        v-if="modeleCree"
        :key="modeleCree.id"
        :modele-id="modeleCree.id"
        :axes="modeleCree.axes"
    />
    <ListeModeles :key="versionListe" @selection="modeleSelectionne = $event" />
    <DetailModele
        v-if="modeleSelectionne"
        :key="modeleSelectionne"
        :modele-id="modeleSelectionne"
        @ferme="modeleSelectionne = null"
    />
    <StatistiquesCatalogue />
  </main>
</template>