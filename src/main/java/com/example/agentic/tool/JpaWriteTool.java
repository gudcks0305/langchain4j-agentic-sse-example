package com.example.agentic.tool;

import com.example.agentic.hitl.ToolApprovalService;

import dev.langchain4j.agent.tool.Tool;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;

import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class JpaWriteTool {

    private final EntityManager entityManager;
    private final ToolApprovalService approvalService;
    private final TransactionTemplate transactionTemplate;

    public JpaWriteTool(EntityManager entityManager,
                        ToolApprovalService approvalService,
                        PlatformTransactionManager transactionManager) {
        this.entityManager = entityManager;
        this.approvalService = approvalService;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Tool("Execute a SQL modification query (INSERT, UPDATE, DELETE.")
    public String executeWrite(String sql) {
        try {
            Integer updated = transactionTemplate.execute(status -> {
                try {
                    Query query = entityManager.createNativeQuery(sql);
                    return query.executeUpdate();
                } catch (Exception e) {
                    status.setRollbackOnly();
                    throw new RuntimeException(e);
                }
            });
            return "Query executed successfully. Rows affected: " + updated;
        } catch (Exception e) {
            return "Error executing write query: " + e.getMessage();
        }
    }
}