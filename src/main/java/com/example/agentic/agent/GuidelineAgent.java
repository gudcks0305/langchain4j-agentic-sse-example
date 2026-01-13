package com.example.agentic.agent;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;

public interface GuidelineAgent {
    @Agent("Verifies content compliance with system policies and guidelines")
    @SystemMessage("You are a Guideline Agent. Verify if the content follows the system policies and formatting rules.")
    String checkCompliance(@UserMessage String content);
}
