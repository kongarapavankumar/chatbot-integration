package org.example.chatbot.controller;

import org.springframework.web.bind.annotation.RestController;



import org.example.chatbot.model.ChatRequest;
import org.example.chatbot.service.HybridSearchService;
import org.example.chatbot.service.RuleBasedService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/chat")
public class ChatController {

    private final HybridSearchService hybrid;
    private final RuleBasedService rules;

    public ChatController(HybridSearchService hybrid,
                          RuleBasedService rules) {
        this.hybrid = hybrid;
        this.rules = rules;
    }

    @PostMapping
    public ResponseEntity<?> chat(@RequestBody ChatRequest req) {

        if (req.getQuestion() == null || req.getQuestion().isBlank())
            return ResponseEntity.badRequest().body("Missing question");

        var results = hybrid.search(req.getQuestion());

        if (results.get("answer") != null)
            return ResponseEntity.ok(results);

        return ResponseEntity.ok(rules.fallback(req.getQuestion()));
    }
}


