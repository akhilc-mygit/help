package com.local.ai.help.controller;

import java.io.IOException;
import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.InputStreamResource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class RagController {

	private final VectorStore vectorStore;
	private final ChatClient chatClient;

	public RagController(VectorStore vectorStore, ChatClient.Builder chatClientBuilder) {
		this.vectorStore = vectorStore;

		// The QuestionAnswerAdvisor handles the RAG logic:
		// 1. Intercepts the user query.
		// 2. Searches pgvector for relevant documents.
		// 3. Augments the prompt with the found context.
		this.chatClient = chatClientBuilder.defaultAdvisors(QuestionAnswerAdvisor.builder(vectorStore).build())// .searchRequest(SearchRequest.builder().similarityThreshold(0.75d).topK(3).build())
				.build();
	}

	/**
	 * curl command to call the endpoint. 
	 * Go to the folder where the file is present and run the following command 
	 * curl -X POST \ 
	 * -F "file=@your_document.pdf" \
	 * http://localhost:8080/ingest
	 * 
	 */
	@PostMapping("/ingest")
	public String ingestDocument(@RequestParam("file") MultipartFile file) throws IOException {
		TikaDocumentReader reader = new TikaDocumentReader(new InputStreamResource(file.getInputStream()));
		List<Document> chunks = new TokenTextSplitter().split(reader.read());
		vectorStore.add(chunks);
		return "File " + file.getOriginalFilename() + " ingested into pgvector.";
	}

	// CHAT API: Ask questions based on the ingested PDF
	@GetMapping("/chat")
	public String chat(@RequestParam String message) {
		return this.chatClient.prompt().user(message).call().content();
	}

}
