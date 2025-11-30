package org.example.chatbot.service;

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.*;
import org.apache.lucene.index.*;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.springframework.stereotype.Service;

@Service
public class LuceneIndexService {

    private final Analyzer analyzer = new StandardAnalyzer();
    private final ByteBuffersDirectory directory = new ByteBuffersDirectory();

    public Analyzer getAnalyzer() {
        return analyzer;
    }

    public ByteBuffersDirectory getDirectory() {
        return directory;
    }

    public void indexChunks(String docId, String title, String content,
                            SimHashStoreService simhashStore) throws Exception {

        IndexWriterConfig config = new IndexWriterConfig(analyzer);
        try (IndexWriter writer = new IndexWriter(directory, config)) {

            // Split content into sentence-like chunks
            String[] chunks = content.split("(?<=[.!?])\\s+");

            int index = 0;
            for (String chunk : chunks) {
                if (chunk.isBlank()) continue;

                String chunkId = docId + "#chunk" + index++;

                Document doc = new Document();
                doc.add(new StringField("id", chunkId, Field.Store.YES));
                doc.add(new TextField("title", title, Field.Store.YES));
                doc.add(new TextField("content", chunk, Field.Store.YES));
                doc.add(new StoredField("snippet", chunk));

                writer.addDocument(doc);

                long simhash = SimHashUtil.computeSimHash64(chunk);
                simhashStore.put(chunkId, simhash);
            }
            writer.commit();
        }
    }
}
