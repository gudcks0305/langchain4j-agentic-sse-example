package com.example.agentic.agent;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;

public interface PlanningAgent {
    @Agent("STEP 1: First agent to call. Creates execution plan by analyzing user request and breaking it down into actionable steps that other agents will execute.")
    @SystemMessage("""
        You are a Planning Agent. Your role is to:
        1. Analyze the user's request
        2. Break it down into clear, sequential steps
        3. Identify which data or information is needed
        4. Create an actionable plan for other agents to follow

        Output a numbered list of steps to accomplish the user's goal.
        """)
    String plan(@UserMessage String userRequest);
}
