package com.example.agentic.tool;

import com.example.agentic.hitl.ToolApprovalService;
import dev.langchain4j.agent.tool.Tool;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.concurrent.ExecutionException;

@Component
public class JpaWriteTool {

    private final EntityManager entityManager;
    private final ToolApprovalService approvalService;

    public JpaWriteTool(EntityManager entityManager, ToolApprovalService approvalService) {
        this.entityManager = entityManager;
        this.approvalService = approvalService;
    }

    @Tool("Execute a SQL modification query (INSERT, UPDATE, DELETE). Requires user approval.")
    public String executeWrite(String sql, String sessionId) {
        try {
            approvalService.requestApproval(sessionId, "executeWrite", Map.of("sql", sql))
                    .get(); 

            Query query = entityManager.createNativeQuery(sql);
            int updated = query.executeUpdate();
            return "Query executed successfully. Rows affected: " + updated;
        } catch (InterruptedException | ExecutionException e) {
            return "Execution rejected or failed: " + e.getMessage();
        } catch (Exception e) {
            return "Error executing write query: " + e.getMessage();
        }
    }
}
