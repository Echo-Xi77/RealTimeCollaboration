<script setup lang="ts">
import { computed } from 'vue'
import { useTeamStore } from '@/stores/team'
import LevelTag from '@/components/LevelTag.vue'

const props = defineProps<{ teamId: number; active: 'members' | 'projects' }>()

const teamStore = useTeamStore()
const team = computed(() => teamStore.teams.find((item) => item.id === props.teamId) ?? null)
</script>

<template>
  <header class="team-header">
    <RouterLink :to="{ name: 'teams' }" class="team-header__back rtc-label">← ALL TEAMS</RouterLink>
    <div class="team-header__title">
      <h2>{{ team?.teamName ?? `团队 ${teamId}` }}</h2>
      <LevelTag v-if="team" :level="team.level" />
      <slot name="title-extra" />
    </div>
    <nav class="team-header__tabs" aria-label="团队分区">
      <RouterLink
        :to="{ name: 'team-detail', params: { teamId } }"
        :class="{ 'is-active': active === 'members' }"
      >成员与设置</RouterLink>
      <RouterLink
        :to="{ name: 'projects', params: { teamId } }"
        :class="{ 'is-active': active === 'projects' }"
      >项目</RouterLink>
    </nav>
  </header>
</template>

<style scoped lang="scss">
.team-header {
  margin-bottom: 20px;

  &__back {
    display: inline-block;
    margin-bottom: 8px;
    color: var(--rtc-steel);
  }

  &__title {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 12px;

    h2 {
      font-size: 26px;
      word-break: break-all;
    }
  }

  &__tabs {
    margin-top: 14px;
    display: flex;
    gap: 4px;
    border-bottom: var(--rtc-border-strong);

    a {
      padding: 8px 16px;
      color: var(--rtc-ink-2);
      border: 1px solid transparent;
      border-bottom: none;
      margin-bottom: -1px;

      &:hover {
        text-decoration: none;
        background: var(--rtc-paper-2);
      }

      &.is-active {
        background: var(--rtc-card);
        border-color: var(--rtc-rule-strong);
        font-weight: 600;
        color: var(--rtc-ink);
      }
    }
  }
}
</style>
