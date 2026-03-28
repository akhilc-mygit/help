package com.local.ai.help.config;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import com.local.ai.help.service.RagToolService;

/**
 * 
 * We should use the manual bean configuration for halfvec because: 
 * Type Safety: 
 * The auto-configuration in Spring AI 1.x still defaults to the
 * standard vector type internally when mapping results. 
 * 
 * Custom Schema Logic: 
 * By setting initializeSchema(false) in a manual bean, you ensure the application
 * completely ignores the fact that your database column is a halfvec instead of
 * a vector. The JDBC driver handles the conversion, but the manual bean
 * definition is the safest way to ensure no auto-initialization logic conflicts
 * with your custom SQL setup.
 * 
 */
@Configuration
public class VectorStoreConfig {

    @Bean
    public VectorStore vectorStore(JdbcTemplate jdbcTemplate, EmbeddingModel embeddingModel) {
        return PgVectorStore.builder(jdbcTemplate, embeddingModel)
            .vectorTableName("vector_store") // Matches your manual SQL table
            .initializeSchema(false)          // Crucial: Stops Spring from using standard 'vector'
            .build();
    }
    
    @Bean
    public ToolCallbackProvider ragToolCallbackProvider(RagToolService ragToolService) {
        return MethodToolCallbackProvider.builder().toolObjects(ragToolService).build();
    }
}
