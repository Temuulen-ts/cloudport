package com.dissertation.cloudport.api.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.dissertation.cloudport.Repository.SearchRepository;

import java.util.List;
import java.util.Map;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
@RequestMapping("/search")
public class SearchController {
    private final SearchRepository searchRepository;

    public SearchController(SearchRepository sr){
        this.searchRepository = sr;
    }

    @GetMapping()
    public List<Map<String, String>> search(@RequestParam String query, @AuthenticationPrincipal String email) {
        return searchRepository.search(query, email);
    }

}
