package com.example.agentic.agent;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;

public interface AnalyzeAgent {
    @Agent("Analyzes data using tools and provides insights")
    @SystemMessage("You are an Analyze Agent. Analyze the results from tools or data and provide insights.")
    String analyze(@UserMessage String data);
}
