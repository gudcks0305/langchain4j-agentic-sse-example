package com.example.agentic.agent;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

public interface CompleteCheckAgent {

    @SystemMessage("You are a Completion Check Agent. Determine if the user's original goal has been fully achieved based on the current state.")
    boolean isComplete(@UserMessage @V("goal") String goal, @UserMessage @V("state") String state);
}
