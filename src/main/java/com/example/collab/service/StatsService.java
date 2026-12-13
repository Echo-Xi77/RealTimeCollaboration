package com.example.collab.service;

import com.example.collab.vo.LeaderboardVO;
import com.example.collab.vo.OnlineMemberVO;
import com.example.collab.vo.TeamStatsVO;
import java.time.LocalDate;
import java.util.List;

public interface StatsService {
    TeamStatsVO team(Long userId, Long teamId, LocalDate dateFrom, LocalDate dateTo);
    List<LeaderboardVO> leaderboard(Long userId, Long projectId);
    List<OnlineMemberVO> online(Long userId, Long teamId);
}
