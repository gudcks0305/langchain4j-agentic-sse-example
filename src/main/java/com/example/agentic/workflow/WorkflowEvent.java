package com.example.agentic.workflow;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class WorkflowEvent {
    private String type; // thinking, plan, tool_req, tool_res, error, finish
    private String content;
}
