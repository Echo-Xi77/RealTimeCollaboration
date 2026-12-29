<script setup>
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import TaskList from '../components/TaskList.vue'
const id = ref(0)
onLoad(options => { id.value = Number(options.id) })
</script>
<template><TaskList v-if="id" :project-id="id" /></template>
