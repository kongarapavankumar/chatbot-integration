package org.example.chatbot.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;   // ✅ use jakarta instead of javax

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class SimHashStoreService {

    private final ObjectMapper mapper = new ObjectMapper();
    private final Map<String, Long> store = new ConcurrentHashMap<>();

    private final Path filePath = Path.of("data/simhashes.json");

    @PostConstruct
    public void init() {
        try {
            if (!Files.exists(filePath.getParent())) {
                Files.createDirectories(filePath.getParent());
            }

            File file = filePath.toFile();
            if (file.exists()) {
                Map<String, Long> loaded =
                        mapper.readValue(file, new TypeReference<>() {});
                store.putAll(loaded);
            } else {
                mapper.writeValue(file, store);
            }
        } catch (Exception e) {
            throw new RuntimeException("SimHash store init error", e);
        }
    }

    public void put(String id, long simhash) {
        store.put(id, simhash);
        persist();
    }

    public Long get(String id) {
        return store.get(id);
    }

    private void persist() {
        try {
            mapper.writeValue(filePath.toFile(), store);
        } catch (Exception e) {
            throw new RuntimeException("SimHash persist error", e);
        }
    }
}
