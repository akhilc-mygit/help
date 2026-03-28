package com.local.ai.help.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.ai.document.Document;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

@Service
public class RagToolService {
	
	private final VectorStore vectorStore;
	
	public RagToolService(VectorStore vectorStore) {
		this.vectorStore = vectorStore;
	}
	
	@Tool(description = "Search the knowledge base for documents relevant to a query. Returns relevant text chunks from ingested documents.")
	public String searchDocuments(String query) {
		List<Document> results = vectorStore.similaritySearch(
					SearchRequest.builder().query(query).topK(5).build()
				);
		
		if(results.isEmpty()) {
			return "No relevant documents found for: " + query;
		}
		
		return results.stream()
				.map(Document::getText)
				.collect(Collectors.joining("\n---\n"));
	}

}
