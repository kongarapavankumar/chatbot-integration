package org.example.chatbot.controller;

import org.example.chatbot.service.LuceneIndexService;
import org.example.chatbot.service.SimHashStoreService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Files;
import java.nio.file.Path;

@RestController
@RequestMapping("/train")
public class TrainController {

    private final LuceneIndexService lucene;
    private final SimHashStoreService simhashStore;

    // Path to your local training file
    private final Path filePath = Path.of("data/knowledge.txt");

    public TrainController(LuceneIndexService lucene, SimHashStoreService simhashStore) {
        this.lucene = lucene;
        this.simhashStore = simhashStore;
    }

    @PostMapping
    public ResponseEntity<?> train() {
        try {
            // Read the entire file into a String
            String content = Files.readString(filePath);

            // Generate a unique ID automatically
            String id = "doc-" + System.currentTimeMillis();
            String title = "Bulk Training Data";

            // Index the file contents
            lucene.indexChunks(id, title, content, simhashStore);

            return ResponseEntity.ok("Indexed successfully from file: " + filePath);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Error reading file: " + e.getMessage());
        }
    }
}
