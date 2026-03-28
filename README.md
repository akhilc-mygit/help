# Spring AI RAG Demo with Local LLM(Embedding size > 2000)

This project shows a simple Retrieval Augmented Generation (RAG) knowledge base exposed via MCP Server using Spring AI, PGVector as the vector store running on a container, and LLM running on Podman AI Lab locally.

## Reference documents

[pgvector](https://docs.spring.io/spring-ai/reference/api/vectordbs/pgvector.html)

[RAG](https://docs.spring.io/spring-ai/reference/api/retrieval-augmented-generation.html)

[pgvector docker hub](https://hub.docker.com/layers/pgvector/pgvector/pg17-trixie/images/sha256-1830dc9a0a510211e1cfe80251f4fb9926801d9bdcb252436e47050d0253dac1)

[Model card of ibm-granite/granite-4.0-micro-GGUF](https://huggingface.co/ibm-granite/granite-4.0-micro)
Embedding size of the model is 2560

**Installation / Setup documents**

[Podman Desktop](https://podman-desktop.io/docs/installation)  [Podman](https://podman.io/docs/installation)

or [Refer this document](https://developers.redhat.com/learning/learn:openshift:install-podman-desktop-and-connect-it-your-developer-sandbox/resource/resources:install-and-initialize-podman-desktop-and-podman)


## Prerequisites
--> **Java 21** Please make sure Java 21 is installed on your system

--> **How to run local LLM model on Podman Desktop AI Lab**


	```
		(1) Launch Podman Desktop
		(2) Go to AI Lab
		(3) Choose Catalog
		(4) For demo I am choosing ibm-granite.granite-4.0-micro-GGUF model
		Click on the download icon on the right of the model in the list
		(5) Once the model is downloaded, go to Downloaded tab
		(6) there is a icon(rocket shape), click on it to create model service
		(7) Click on create service (it might run on the container port 49671)
		(8) Once the service is up, click on "open service details" button
		(9) You will be provided with the sample curl command to run and check if everything is fine with the model
		(10) There is a swagger documentation button/link near the Inference Endpoint URL to see the endpoints to play around with
		(the service typically uses an OpenAI-compatible API provided by the underlying llama.cpp or llama-cpp-python engine.
		if the Swagger documentation is inaccessible, you can interact with the standard endpoints at your local address)
		E.g., <Inference endpoint URL>/chat/completions
		For health check : <Inference endpoint URL>/health
		E.g., curl -v http://localhost:10434/health
	```

--> **If you get an error like no container is running, then stop and start podman machine**

	```
		(1) podman machine stop
		(2) podman machine start
	```

--> **Start PGVector Container**

	```
		(1) Open Terminal
		(2) Go to Project root directory where compose.yaml file is present
		(3) Run the following command
			podman compose up -d
		(4) Verify if the container is up
			podman compose ps
		(5) Inspect Logs for "Ready" Signal
			podman compose logs pgvector-db | grep "database system is ready to accept connections"
			If you see this line, the PostgreSQL engine is fully initialized.
		(6) Connect to local postgres
			podman exec -it pgvector-db psql -U myuser -d vectordb
		(7) \q to quit

 	```

--> **If you get an error like "the container name "pgvector-db" is already in use"**

	```
		(1) Open Terminal
		(2) podman restart pgvector-db
	```


 --> While the standard vector type in pgvector is limited to 2,000 dimensions for HNSW indexes due to PostgreSQL's default 8KB page size, we can handle higher-dimensional data  using several built-in alternative types and methods one such is using Half-Precision (halfvec). Switching to the halfvec data type allows us to index up to 4,000 dimensions.

--> To implement half-precision (halfvec) in a Spring Boot application for high-dimensional vectors, we must manually adjust our database schema and index, as standard PgVectorStore defaults to the standard vector type

	```
		(1) Connect to Local Postgres
			podman exec -it pgvector-db psql -U myuser -d vectordb

		(2) Run the following
			CREATE EXTENSION IF NOT EXISTS vector;
			CREATE EXTENSION IF NOT EXISTS hstore;
			CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

			CREATE TABLE IF NOT EXISTS vector_store (
			    id uuid DEFAULT uuid_generate_v4() PRIMARY KEY,
			    content text,
			    metadata jsonb,
			    embedding halfvec(2560) -- Example for high-dim local models. Default would have been "embedding vector(<dimension>)"
			);

			-- Create HNSW index using half-precision operator classes
			CREATE INDEX ON vector_store USING hnsw (embedding halfvec_cosine_ops); -- default would have been "embedding vector_cosine_ops"

			-- Following command should list hstore, plpgsql, uuid-ossp, vector
			\dx

			-- To quit the interactive prompt
			\q
			and hit enter key
	```


--> **If you see an error like Start it with --embeddings while trying to inject documents**

	```
		Error: org.springframework.ai.retry.TransientAiException: HTTP 501 - {"error":{"code":501,"message":"This server does not support embeddings. Start it with `--embeddings`","type":"not_supported_error"}}

		It implies that your model container is not started with embeddings enabled.
		Following settings should be *done every time you delete and recreate*(from Podman UI / Terminal)
		(Why not from Podman Desktop AI lab? The current Podman Desktop I am using has only option to start / stop / delete the model. I dont see any settings options where I can include)
		(1) Get the container ID of the model by running podman ps command in the terminal
		(2) Run the following command to start the container with embdeddings enabled
			podman exec <CONTAINER ID of Model> sed -i 's/eval llama-server \\/eval llama-server --embeddings \\/' /usr/bin/llama-server.sh
		(3) podman restart <CONTAINER ID of Model>
		(4) Verify
		podman exec <CONTAINER ID of Image> cat /usr/bin/llama-server.sh

		The eval line should now read:
		eval llama-server --embeddings \
			--model "${MODEL_PATH}" \
			...
	```

 --> **If you see error : Pooling type none is not OAI compatible**

	```
	Error: org.springframework.ai.retry.NonTransientAiException: HTTP 400 - {"error":{"code":400,"message":"Pooling type 'none' is not OAI compatible. Please use a different pooling type","type":"invalid_request_error"}}

	llama-server defaults to pooling type none when --embeddings is enabled, but the OpenAI-compatible API requires an explicit pooling type. Fix it by adding --pooling mean to the script:

	(1) podman exec <CONTAINER ID of Image> sed -i 's/eval llama-server --embeddings \\/eval llama-server --embeddings --pooling mean \\/' /usr/bin/llama-server.sh
	(2) Verify : podman exec <CONTAINER ID of Image> cat /usr/bin/llama-server.sh | grep "pooling"

	```

--> **Testing out application**

	```
	(1) See if the application is up and running
		curl http://localhost:8080/hi
	(2) Lets chat with the LLM
		curl http://localhost:8080/letsChat?message=what+is+the+capital+of+usa
		or
		curl http://localhost:8080/chat?message=what+is+the+capital+of+usa
	(3) How to ingest data to our pgvector DB
		I have a file HowToExecute.txt in my local and I want to store it to pgvector db. Run the following command in the terminal
		Command: curl -X POST -F "file=@HowToExecute.txt" http://localhost:8080/ingest
		Output : File HowToExecute.txt ingested into pgvector.
	(4) I added some content which has TEST_PARAM_VALTEST_PARAM_VAL and a value to it. Lets know test if we get this data.
		curl "http://localhost:8080/chat?message=what+should+be+the+value+of+TEST_PARAM_VAL"
	```

--> **Port 8080 is already in use**

	```
	If you are sure other applications are not using(or should not use) the port 8080 then kill the process and relaunch the application
	lsof -ti :8080 | xargs kill -9

	Else, use other port to launch the application. Property needs to be added in application.properties
	```

--> **Testing the MCP tool**

	```
	The MCP protocol requires a handshake first — you must send an initialize request before any other calls. The server then returns a session ID that must be included in all subsequent requests.
	Step 1: Initialize and capture the session ID
	curl -v -X POST http://localhost:8080/mcp \
	-H "Content-Type: application/json" \
	-H "Accept: application/json, text/event-stream" \
	-d '{
	  "jsonrpc": "2.0",
	  "id": 1,
	  "method": "initialize",
	  "params": {
	    "protocolVersion": "2024-11-05",
	    "capabilities": {},
	    "clientInfo": { "name": "test-client", "version": "1.0" }
	   }
	  }'

	  The -v flag shows response headers — look for Mcp-Session-Id: <some-id> in the output.

	  Step 2: List tools using the session ID
	  curl -X POST http://localhost:8080/mcp \
	    -H "Content-Type: application/json" \
	    -H "Accept: application/json, text/event-stream" \
	    -H "Mcp-Session-Id: <paste-session-id-here>" \
	    -d '{"jsonrpc":"2.0","id":2,"method":"tools/list","params":{}}'

	   The MCP server is working. The searchDocuments tool is registered and visible to clients.

	   Step 3: Now test the actual tool call with the same session ID:
	   curl -X POST http://localhost:8080/mcp -H "Content-Type: application/json" \
	     -H "Accept: application/json, text/event-stream" \
	     -H "Mcp-Session-Id: <paste-session-id-here>" \
	     -d '{
	       "jsonrpc": "2.0",
	       "id": 3,
	       "method": "tools/call",
	       "params": {
	         "name": "searchDocuments",
	         "arguments": { "query": "how to execute" }
	       }
	     }'

	This should return chunks from the HowToExecute.txt file we ingested earlier.
	```

## What's working end-to-end

	```
	- Document ingestion via /ingest
	- RAG chat via /chat
	- MCP Streamable HTTP server at /mcp exposing searchDocuments tool
	```
