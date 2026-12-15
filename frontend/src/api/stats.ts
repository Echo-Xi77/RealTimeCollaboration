import { http } from '@/utils/http'
import type { LeaderboardVO, OnlineMemberVO, TeamStatsQuery, TeamStatsVO } from '@/types'

export const statsApi = {
  team: (query: TeamStatsQuery, silent = false) => http.get<TeamStatsVO>('/stats/team', query, { silent }),
  leaderboard: (projectId: number, silent = false) =>
    http.get<LeaderboardVO[]>('/stats/leaderboard', { projectId }, { silent }),
  /** 只返回在线成员 */
  online: (teamId: number, silent = false) => http.get<OnlineMemberVO[]>('/stats/online', { teamId }, { silent }),
}
