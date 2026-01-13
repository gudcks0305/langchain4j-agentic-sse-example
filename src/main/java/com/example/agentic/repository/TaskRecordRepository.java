package com.example.agentic.repository;

import com.example.agentic.domain.TaskRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TaskRecordRepository extends JpaRepository<TaskRecord, Long> {
    List<TaskRecord> findBySessionId(String sessionId);
}
