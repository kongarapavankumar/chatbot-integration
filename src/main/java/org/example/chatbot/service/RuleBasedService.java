package org.example.chatbot.service;
import org.springframework.stereotype.Service;

@Service
public class RuleBasedService {

    public String fallback(String q) {
        if (q.toLowerCase().startsWith("what is")) {
            return "I don't have information about that yet. Please upload documents.";
        }
        return "Sorry, I couldn’t find an answer. Please try adding training data.";
    }
}