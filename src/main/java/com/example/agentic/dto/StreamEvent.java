package com.example.agentic.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class StreamEvent {
    private EventType eventType;
    private AgentType agentType;
    private String content;
    private String thinking;

    public enum EventType {
        AGENT_START,      // Agent 시작
        AGENT_THINKING,   // Agent 생각 중
        AGENT_TOKEN,      // 토큰 스트리밍
        AGENT_COMPLETE,   // Agent 완료
        WORKFLOW_INFO,    // 워크플로우 정보
        FINAL_RESULT,     // 최종 결과
        ERROR             // 에러
    }

    public enum AgentType {
        SUPERVISOR("Supervisor", "오케스트레이션 담당"),
        PLANNER("Planner", "계획 수립 담당"),
        ANALYZER("Analyzer", "데이터 분석 담당"),
        GUIDELINE("Guideline", "가이드라인 검증 담당");

        private final String displayName;
        private final String description;

        AgentType(String displayName, String description) {
            this.displayName = displayName;
            this.description = description;
        }

        public String getDisplayName() {
            return displayName;
        }

        public String getDescription() {
            return description;
        }
    }

    public String toJson() {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"eventType\":\"").append(eventType.name()).append("\"");
        if (agentType != null) {
            sb.append(",\"agentType\":\"").append(agentType.name()).append("\"");
            sb.append(",\"agentName\":\"").append(agentType.getDisplayName()).append("\"");
        }
        if (content != null) {
            sb.append(",\"content\":\"").append(escapeJson(content)).append("\"");
        }
        if (thinking != null) {
            sb.append(",\"thinking\":\"").append(escapeJson(thinking)).append("\"");
        }
        sb.append("}");
        return sb.toString();
    }

    private String escapeJson(String input) {
        if (input == null) return "";
        return input.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
