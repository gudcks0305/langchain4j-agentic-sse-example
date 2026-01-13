package com.example.agentic.hitl;

import lombok.Builder;
import lombok.Getter;
import lombok.ToString;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Getter
@Builder
@ToString
public class PendingToolExecution {
    private final String id;
    private final String sessionId;
    private final String toolName;
    private final Map<String, Object> arguments;
    private final CompletableFuture<String> future;
    
    @Builder.Default
    private ApprovalStatus status = ApprovalStatus.PENDING;
    
    public void approve() {
        this.status = ApprovalStatus.APPROVED;
    }
    
    public void reject() {
        this.status = ApprovalStatus.REJECTED;
    }
}
