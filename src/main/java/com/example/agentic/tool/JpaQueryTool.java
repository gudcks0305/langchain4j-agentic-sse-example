package com.example.agentic.tool;

import dev.langchain4j.agent.tool.Tool;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class JpaQueryTool {

    private final EntityManager entityManager;

    public JpaQueryTool(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Tool("Execute a read-only SQL query to retrieve data from the database")
    public String executeQuery(String sql) {
        try {
            Query query = entityManager.createNativeQuery(sql);
            List<?> resultList = query.getResultList();
            
            if (resultList.isEmpty()) {
                return "No results found.";
            }

            return resultList.stream()
                    .map(Object::toString)
                    .collect(Collectors.joining("\n"));
        } catch (Exception e) {
            return "Error executing query: " + e.getMessage();
        }
    }
}
