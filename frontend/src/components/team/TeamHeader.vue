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
    <RouterLink :to="{ name: 'teams' }" class="team-header__back">← 所有团队</RouterLink>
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
    margin-bottom: 10px;
    color: var(--rtc-steel);
    font-size: 13px;
  }

  &__title {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 12px;

    h2 {
      font-size: 30px;
      letter-spacing: -0.01em;
      word-break: break-all;
    }
  }

  // 分区标签：当前项用藏青下划线标出，不用方框
  &__tabs {
    margin-top: 16px;
    display: flex;
    gap: 24px;
    border-bottom: var(--rtc-border);

    a {
      padding: 8px 2px 10px;
      margin-bottom: -1px;
      color: var(--rtc-steel);
      font-weight: 700;
      border-bottom: 3px solid transparent;

      &:hover {
        text-decoration: none;
        color: var(--rtc-ink);
      }

      &.is-active {
        color: var(--rtc-ink);
        border-bottom-color: var(--rtc-primary);
      }
    }
  }
}
</style>
