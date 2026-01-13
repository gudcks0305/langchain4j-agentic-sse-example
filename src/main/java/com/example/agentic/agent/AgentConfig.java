package com.example.agentic.agent;

import com.example.agentic.tool.JpaQueryTool;
import com.example.agentic.tool.JpaWriteTool;
import com.example.agentic.tool.SchemaInfoTool;
import com.example.agentic.tool.VectorSearchTool;
import dev.langchain4j.model.chat.ChatModel;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AgentConfig {
    // Only tools and model are beans. Agents are built per-request in Controller.
}
