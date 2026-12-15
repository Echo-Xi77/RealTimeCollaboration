import { http } from '@/utils/http'
import type {
  JoinTeamRequest,
  MemberLevelRequest,
  TeamCreateRequest,
  TeamMemberVO,
  TeamSummaryVO,
  TeamTransferRequest,
  TeamUpdateRequest,
  TeamVO,
} from '@/types'

export const teamApi = {
  create: (body: TeamCreateRequest) => http.post<TeamVO>('/teams', body),
  my: () => http.get<TeamSummaryVO[]>('/teams/my'),
  update: (id: number, body: TeamUpdateRequest) => http.put<TeamVO>(`/teams/${id}`, body),
  regenerateInviteCode: (id: number) => http.post<TeamVO>(`/teams/${id}/invite-code/regenerate`),
  join: (body: JoinTeamRequest) => http.post<TeamVO>('/teams/join', body),
  members: (id: number) => http.get<TeamMemberVO[]>(`/teams/${id}/members`),
  removeMember: (id: number, userId: number) => http.delete<null>(`/teams/${id}/members/${userId}`),
  updateMemberLevel: (id: number, userId: number, body: MemberLevelRequest) =>
    http.put<null>(`/teams/${id}/members/${userId}/level`, body),
  transfer: (id: number, body: TeamTransferRequest) => http.put<null>(`/teams/${id}/transfer`, body),
}
