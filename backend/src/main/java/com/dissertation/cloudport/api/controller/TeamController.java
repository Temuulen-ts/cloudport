package com.dissertation.cloudport.api.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import com.dissertation.cloudport.Service.TeamService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;



@RestController
@RequestMapping("/api/teams")
public class TeamController {
    private final TeamService teamService;

    public TeamController(TeamService teamService) {
        this.teamService = teamService;
    }

    @GetMapping("/get")
    @ResponseBody
    public List<Map<String, Object>> getUserTeams(@AuthenticationPrincipal String email) {
        List<Map<String, Object>> teams = teamService.getUserTeams(email);
        return teams;
    }

    @PostMapping("/{teamId}/leave")
    public ResponseEntity<?> leaveTeam(
            @PathVariable String teamId,
            @AuthenticationPrincipal String email) {

        try {
            teamService.leaveTeam(email, teamId);
            return ResponseEntity.ok().body(Map.of("message", "Successfully left the team"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/create")
    public ResponseEntity<?> createTeam(
            @AuthenticationPrincipal String email,
            @RequestBody Map<String, String> req) {

        try {
            teamService.createTeam(email, req.get("name"));
            return ResponseEntity.ok().body(Map.of("message", "Successfully created the team"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{teamId}/addMember")
    public ResponseEntity<?> addMemberToTeam(@RequestBody Map<String, String> body, @PathVariable String teamId) {
        int isSuccess = teamService.addMemberToTeam(teamId, body.get("email"));

        if (isSuccess != 200) {
            return ResponseEntity.badRequest().body(Map.of("error", "Internal Error"));

        }
        return ResponseEntity.ok().body(Map.of("message", "Successfully created the team"));

    }

    @GetMapping("/{teamId}/members")
    public List<String> getMembers(@PathVariable String teamId) {
        return teamService.getMembers(teamId);
    }

    @GetMapping("/teamFiles")
    public List<Map<String,Object>> getTeamFiles(@AuthenticationPrincipal String email) {
        return teamService.getFiles(email);
    }
    
    
}
