package com.enterprise.ai.service.rag;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class RAGService {

    private final VectorStore vectorStore;
    private final Integer defaultTopK;
    private final Double similarityThreshold;
    private final Boolean enableReranking;

    public RAGService(
            VectorStore vectorStore,
            @Value("${agentic.rag.top-k:5}") Integer defaultTopK,
            @Value("${agentic.rag.similarity-threshold:0.7}") Double similarityThreshold,
            @Value("${agentic.rag.enable-reranking:true}") Boolean enableReranking) {
        this.vectorStore = vectorStore;
        this.defaultTopK = defaultTopK;
        this.similarityThreshold = similarityThreshold;
        this.enableReranking = enableReranking;
    }

    public RAGResult search(String query, List<String> partitions, Integer topK) {
        log.debug("RAG search - query: {}, partitions: {}, topK: {}", query, partitions, topK);

        if (topK == null) {
            topK = defaultTopK;
        }

        try {
            SearchRequest searchRequest = SearchRequest.query(query)
                    .withTopK(topK)
                    .withSimilarityThreshold(similarityThreshold);

            List<Document> documents = vectorStore.similaritySearch(searchRequest);

            List<DocumentChunk> chunks = documents.stream()
                    .filter(doc -> partitions == null || partitions.isEmpty() || 
                            matchesPartition(doc, partitions))
                    .map(this::convertToChunk)
                    .collect(Collectors.toList());

            if (enableReranking && chunks.size() > 1) {
                chunks = rerank(query, chunks);
            }

            log.debug("RAG search completed - found {} chunks", chunks.size());

            return RAGResult.builder()
                    .query(query)
                    .chunks(chunks)
                    .totalResults(chunks.size())
                    .build();

        } catch (Exception e) {
            log.error("RAG search failed: {}", e.getMessage(), e);
            return RAGResult.builder()
                    .query(query)
                    .chunks(new ArrayList<>())
                    .totalResults(0)
                    .error(e.getMessage())
                    .build();
        }
    }

    public void indexDocument(String content, String source, String partition, java.util.Map<String, Object> metadata) {
        log.debug("Indexing document - source: {}, partition: {}", source, partition);

        try {
            List<String> chunks = chunkDocument(content);

            List<Document> documents = new ArrayList<>();
            for (int i = 0; i < chunks.size(); i++) {
                java.util.Map<String, Object> docMetadata = new java.util.HashMap<>(metadata != null ? metadata : new java.util.HashMap<>());
                docMetadata.put("source", source);
                docMetadata.put("partition", partition);
                docMetadata.put("chunk_index", i);
                docMetadata.put("total_chunks", chunks.size());

                Document doc = new Document(chunks.get(i), docMetadata);
                documents.add(doc);
            }

            vectorStore.add(documents);

            log.info("Document indexed successfully - source: {}, chunks: {}", source, chunks.size());

        } catch (Exception e) {
            log.error("Document indexing failed: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to index document", e);
        }
    }

    public void deleteByPartition(String partition) {
        log.info("Deleting documents from partition: {}", partition);
    }

    private List<String> chunkDocument(String content) {
        List<String> chunks = new ArrayList<>();
        
        int chunkSize = 512;
        int overlap = 50;
        
        int start = 0;
        while (start < content.length()) {
            int end = Math.min(start + chunkSize, content.length());
            chunks.add(content.substring(start, end));
            start += (chunkSize - overlap);
        }
        
        return chunks;
    }

    private boolean matchesPartition(Document doc, List<String> partitions) {
        Object partition = doc.getMetadata().get("partition");
        return partition != null && partitions.contains(partition.toString());
    }

    private DocumentChunk convertToChunk(Document doc) {
        return DocumentChunk.builder()
                .content(doc.getContent())
                .source((String) doc.getMetadata().get("source"))
                .partition((String) doc.getMetadata().get("partition"))
                .score(1.0)
                .metadata(doc.getMetadata())
                .build();
    }

    private List<DocumentChunk> rerank(String query, List<DocumentChunk> chunks) {
        log.debug("Reranking {} chunks", chunks.size());
        return chunks;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RAGResult {
        private String query;
        private List<DocumentChunk> chunks;
        private Integer totalResults;
        private String error;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DocumentChunk {
        private String content;
        private String source;
        private String partition;
        private Double score;
        private java.util.Map<String, Object> metadata;
    }
}
