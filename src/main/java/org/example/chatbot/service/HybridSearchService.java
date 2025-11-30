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

    private final double bm25Weight = 0.6;
    private final double simWeight = 0.4;

    public HybridSearchService(LuceneIndexService lucene,
                               SimHashStoreService simhashStore) {
        this.lucene = lucene;
        this.simhashStore = simhashStore;
    }

    public Map<String, Object> search(String query) {
        List<Map<String, Object>> results = new ArrayList<>();

        try (DirectoryReader reader = DirectoryReader.open(lucene.getDirectory())) {

            IndexSearcher searcher = new IndexSearcher(reader);
            Analyzer analyzer = lucene.getAnalyzer();

            QueryParser parser = new QueryParser("content", analyzer);
            Query luceneQuery = parser.parse(QueryParser.escape(query));

            TopDocs topDocs = searcher.search(luceneQuery, 20);

            long queryHash = SimHashUtil.computeSimHash64(query);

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
                entry.put("bm25", bm25);   // stored as Float
                entry.put("sim", sim);     // stored as Double
                entry.put("hybrid", hybrid); // stored as Double
                results.add(entry);
            }

            // Decide scoring strategy based on query type
            boolean definitionQuery = query.toLowerCase().startsWith("what is")
                    || query.toLowerCase().startsWith("who is")
                    || query.toLowerCase().startsWith("define");

            if (definitionQuery) {
                // Sort by BM25 score for definition questions
                results.sort((a, b) ->
                        Double.compare(((Number) b.get("bm25")).doubleValue(),
                                ((Number) a.get("bm25")).doubleValue()));
            } else {
                // Sort by hybrid score otherwise
                results.sort((a, b) ->
                        Double.compare(((Number) b.get("hybrid")).doubleValue(),
                                ((Number) a.get("hybrid")).doubleValue()));
            }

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

            Map<String, Object> out = new HashMap<>();
            out.put("answer", answer);
            out.put("results", uniqueResults);
            return out;

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private double norm(double bm25) {
        return bm25 / (10 + bm25);
    }
}
