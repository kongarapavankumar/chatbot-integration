package org.example.chatbot.service;

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.queryparser.classic.QueryParser;
import org.apache.lucene.search.*;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class HybridSearchService {

    private final LuceneIndexService lucene;
    private final SimHashStoreService simhashStore;

    private final double bm25Weight = 0.7; // stronger BM25 weight
    private final double simWeight = 0.3;

    // Simple dictionary for greetings/farewells
    private static final Map<String, String> cannedResponses = Map.ofEntries(
            Map.entry("hello", "Hello! How can I help you today?"),
            Map.entry("hi", "Hi there! Nice to meet you."),
            Map.entry("good morning", "Good morning! Wishing you a great day ahead."),
            Map.entry("good night", "Good night! Sleep well."),
            Map.entry("bye", "Goodbye! Have a great day."),
            Map.entry("goodbye", "Bye! See you soon.")
    );

    public HybridSearchService(LuceneIndexService lucene,
                               SimHashStoreService simhashStore) {
        this.lucene = lucene;
        this.simhashStore = simhashStore;
    }

    public Map<String, Object> search(String query) {
        String lowerQuery = query.toLowerCase().trim();

        // 1. Handle greetings/farewells directly
        for (String key : cannedResponses.keySet()) {
            if (lowerQuery.contains(key)) {
                return Map.of("answer", cannedResponses.get(key),
                        "results", List.of());
            }
        }

        // 2. Clean query (remove filler words like "tell me about")
        String cleanedQuery = lowerQuery
                .replace("tell me about", "")
                .replace("what is", "")
                .replace("define", "")
                .replace("explain me about", "")
                .trim();

        List<Map<String, Object>> results = new ArrayList<>();

        try (DirectoryReader reader = DirectoryReader.open(lucene.getDirectory())) {
            IndexSearcher searcher = new IndexSearcher(reader);
            Analyzer analyzer = lucene.getAnalyzer();

            QueryParser parser = new QueryParser("content", analyzer);
            Query luceneQuery = parser.parse(QueryParser.escape(cleanedQuery));

            TopDocs topDocs = searcher.search(luceneQuery, 20);

            long queryHash = SimHashUtil.computeSimHash64(cleanedQuery);

            for (ScoreDoc sd : topDocs.scoreDocs) {
                Document d = searcher.doc(sd.doc);

                String id = d.get("id");
                String snippet = d.get("snippet");

                float bm25 = sd.score;

                Long chunkHash = simhashStore.get(id);
                double sim = 0;
                if (chunkHash != null) {
                    int h = SimHashUtil.hammingDistance(queryHash, chunkHash);
                    sim = SimHashUtil.similarityFromHamming(h);
                }

                double hybrid = bm25Weight * norm(bm25) + simWeight * sim;

                Map<String, Object> entry = new HashMap<>();
                entry.put("id", id);
                entry.put("snippet", snippet);
                entry.put("bm25", bm25);
                entry.put("sim", sim);
                entry.put("hybrid", hybrid);
                results.add(entry);
            }

            // Sort by hybrid score
            results.sort((a, b) ->
                    Double.compare(((Number) b.get("hybrid")).doubleValue(),
                            ((Number) a.get("hybrid")).doubleValue()));

            // Deduplicate snippets
            List<Map<String, Object>> uniqueResults = new ArrayList<>();
            Set<String> seenSnippets = new HashSet<>();
            for (Map<String, Object> r : results) {
                String snippet = (String) r.get("snippet");
                if (seenSnippets.add(snippet)) {
                    uniqueResults.add(r);
                }
            }

            // Pick best snippet as answer
            String answer = uniqueResults.isEmpty()
                    ? "No answer found"
                    : (String) uniqueResults.get(0).get("snippet");

            return Map.of("answer", answer, "results", uniqueResults);

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private double norm(double bm25) {
        return bm25 / (10 + bm25);
    }
}
