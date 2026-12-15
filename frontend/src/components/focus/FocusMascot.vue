<script setup lang="ts">
import character from '@/assets/focus-character.jpg'
</script>

<template>
  <img class="mascot" :src="character" alt="" width="1256" height="1255" decoding="async" />
</template>

<style scoped>
.mascot {
  display: block;
  inline-size: 1em;
  block-size: 1em;
  object-fit: contain;
  border-radius: 0.11em;
}
</style>
