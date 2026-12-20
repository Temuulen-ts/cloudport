package com.dissertation.cloudport.Service;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.dissertation.cloudport.Repository.TeamRepository;
import com.dissertation.cloudport.Repository.UserRepository;

@Service
public class TeamService {
    private final TeamRepository teamRepository;
    private final UserRepository userRepository;

    public TeamService(TeamRepository team, UserRepository user) {
        this.teamRepository = team;
        this.userRepository = user;
    }

    public List<Map<String, Object>> getUserTeams(String email) {
        String user_id = userRepository.getUserIdByEmail(email);
        return teamRepository.getUserTeams(user_id);
    }

    public void leaveTeam(String email, String teamId) {
        String user_id = userRepository.getUserIdByEmail(email);
        teamRepository.leaveTeamAsAdmin(user_id, teamId);
        teamRepository.leaveTeamAsMember(user_id, teamId);
    }

    public void createTeam(String email, String name) {
        String user = userRepository.getUserIdByEmail(email);
        teamRepository.createTeam(name, user);
    }

    public int addMemberToTeam(String team_id, String email) {
        boolean isUserExists = userRepository.existsByEmail(email);
        if (!isUserExists)
            return 500;
        String user_id = userRepository.getUserIdByEmail(email);
        teamRepository.addTeamMember(team_id, user_id);
        return 200;
    }

    public List<String> getMembers(String team_id) {
        return teamRepository.getMembers(team_id);
    }

    public List<Map<String, Object>> getFiles(String email) {
        String id = userRepository.getUserIdByEmail(email);
        return teamRepository.getFiles(id);
    }

}
