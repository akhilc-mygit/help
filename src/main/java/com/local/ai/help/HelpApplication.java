package com.local.ai.help;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

//Reason for excluding PgVectorStoreAutoConfiguration.class 
//By including the spring-ai-pgvector-store-spring-boot-starter dependency, Spring AI assumes it should handle the bean creation for us.
//Since we are using a non-standard setup (using halfvec for > 2000 dimensions), your manual @Bean is essential,
//but it "collides" with the one Spring tried to make automatically.

@SpringBootApplication(exclude = {
	    org.springframework.ai.vectorstore.pgvector.autoconfigure.PgVectorStoreAutoConfiguration.class 
	})
@ComponentScan(basePackages = "com.local.ai")
public class HelpApplication {

	public static void main(String[] args) {
		SpringApplication.run(HelpApplication.class, args);
	}

}
