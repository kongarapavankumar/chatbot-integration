package org.example.chatbot.controller;


import org.example.chatbot.model.TrainRequest;
import org.example.chatbot.service.LuceneIndexService;
import org.example.chatbot.service.SimHashStoreService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/train")
public class TrainController {

    private final LuceneIndexService lucene;
    private final SimHashStoreService simhashStore;

    public TrainController(LuceneIndexService lucene, SimHashStoreService simhashStore) {
        this.lucene = lucene;
        this.simhashStore = simhashStore;
    }

    @PostMapping
    public ResponseEntity<?> train(@RequestBody TrainRequest req) {
        try {
            lucene.indexChunks(req.getId(), req.getTitle(), req.getContent(), simhashStore);
            return ResponseEntity.ok("Indexed successfully");
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(e.getMessage());
        }
    }
}



