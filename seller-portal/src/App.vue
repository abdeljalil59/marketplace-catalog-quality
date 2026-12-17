<script setup>
import { ref } from 'vue'
import FormulaireModele from './components/FormulaireModele.vue'
import FormulaireVariant from './components/FormulaireVariant.vue'

const modeleCree = ref(null)
</script>

<template>
  <main>
    <h1>Portail vendeur</h1>
    <FormulaireModele @cree="modeleCree = $event" />
    <FormulaireVariant
        v-if="modeleCree"
        :key="modeleCree.id"
        :modele-id="modeleCree.id"
        :axes="modeleCree.axes"
    />
  </main>
</template>