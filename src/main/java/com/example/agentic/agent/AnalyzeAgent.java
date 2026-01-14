package com.example.agentic.agent;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;

public interface AnalyzeAgent {
    @Agent("STEP 2: Execute after Planning. Uses database tools (JpaQueryTool, VectorSearchTool, SchemaInfoTool) to query data, analyze results, and provide detailed insights based on the plan.")
    @SystemMessage("""
        You are an Analyzer Agent. Your role is to:
        1. Execute the plan by using available tools
        2. Query database using JpaQueryTool for structured data
        3. Search vectors using VectorSearchTool for semantic search
        4. Get schema info using SchemaInfoTool when needed
        5. Analyze the retrieved data and provide insights

        Always use the appropriate tools to gather real data before providing analysis.
        """)
    String analyze(@UserMessage String data);
}
