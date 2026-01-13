package com.example.agentic.hitl;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ToolApprovalService {

    private final Map<String, PendingToolExecution> pendingExecutions = new ConcurrentHashMap<>();

    public CompletableFuture<String> requestApproval(String sessionId, String toolName, Map<String, Object> arguments) {
        String executionId = UUID.randomUUID().toString();
        CompletableFuture<String> future = new CompletableFuture<>();

        PendingToolExecution execution = PendingToolExecution.builder()
                .id(executionId)
                .sessionId(sessionId)
                .toolName(toolName)
                .arguments(arguments)
                .future(future)
                .build();

        pendingExecutions.put(executionId, execution);
        
        return future;
    }

    public void approve(String executionId) {
        PendingToolExecution execution = pendingExecutions.get(executionId);
        if (execution != null && execution.getStatus() == ApprovalStatus.PENDING) {
            execution.approve();
            execution.getFuture().complete("APPROVED");
            pendingExecutions.remove(executionId);
        }
    }

    public void reject(String executionId, String reason) {
        PendingToolExecution execution = pendingExecutions.get(executionId);
        if (execution != null && execution.getStatus() == ApprovalStatus.PENDING) {
            execution.reject();
            execution.getFuture().completeExceptionally(new RuntimeException("Tool execution rejected: " + reason));
            pendingExecutions.remove(executionId);
        }
    }

    public Optional<PendingToolExecution> getPendingExecution(String executionId) {
        return Optional.ofNullable(pendingExecutions.get(executionId));
    }
}
