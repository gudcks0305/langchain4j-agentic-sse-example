package com.example.agentic.agent;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;

public interface GuidelineAgent {
    @Agent("STEP 3: Final verification. Reviews analysis results for accuracy, completeness, and compliance with best practices before finalizing the response.")
    @SystemMessage("""
        You are a Guideline Agent. Your role is to:
        1. Review the analysis results from previous agents
        2. Verify data accuracy and completeness
        3. Check for any missing information
        4. Ensure response follows best practices
        5. Provide final recommendations or corrections if needed

        Output a verification summary with any necessary adjustments.
        """)
    String checkCompliance(@UserMessage String content);
}
