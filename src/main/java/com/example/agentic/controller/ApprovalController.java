package com.example.agentic.controller;

import com.example.agentic.hitl.PendingToolExecution;
import com.example.agentic.hitl.ToolApprovalService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/approval")
@RequiredArgsConstructor
public class ApprovalController {

    private final ToolApprovalService approvalService;

    @GetMapping("/pending/{sessionId}")
    public ResponseEntity<Map<String, PendingToolExecution>> getPendingExecutions(@PathVariable String sessionId) {
        return ResponseEntity.ok(Map.of()); 
    }

    @PostMapping("/{executionId}/approve")
    public ResponseEntity<Void> approve(@PathVariable String executionId) {
        approvalService.approve(executionId);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{executionId}/reject")
    public ResponseEntity<Void> reject(@PathVariable String executionId, @RequestBody Map<String, String> body) {
        String reason = body.getOrDefault("reason", "Rejected by user");
        approvalService.reject(executionId, reason);
        return ResponseEntity.ok().build();
    }
}
