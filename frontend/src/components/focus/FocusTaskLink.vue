<script setup lang="ts">
import { useFocusStore } from '@/stores/focus'
import { useTeamStore } from '@/stores/team'

const props = defineProps<{ taskId: number; title: string; teamId: number }>()
const focus = useFocusStore()
const teams = useTeamStore()

function selectTask(): void {
  if (!focus.active) {
    focus.chooseTask({ id: props.taskId, title: props.title, teamId: props.teamId })
    teams.setCurrent(props.teamId)
  }
}
</script>

<template>
  <RouterLink :to="{ name: 'focus-world' }" class="focus-task-link" @click="selectTask">
    {{ focus.active?.taskId === taskId ? '查看专注' : '专注' }}
  </RouterLink>
</template>

<style scoped>
.focus-task-link {
  display: inline-block;
  margin-inline-start: 8px;
  font-weight: 600;
}
</style>
