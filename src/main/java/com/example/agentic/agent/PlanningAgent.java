package com.example.agentic.agent;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;

public interface PlanningAgent {
    @Agent("Plans and breaks down user requests into sequential atomic steps")
    @SystemMessage("You are a Planning Agent. Break down the user's complex request into a sequential list of atomic steps.")
    String plan(@UserMessage String userRequest);
}
