package com.example.agentic.service;

import com.example.agentic.adapter.StreamingChatModelAdapter;
import com.example.agentic.agent.AnalyzeAgent;
import com.example.agentic.agent.GuidelineAgent;
import com.example.agentic.agent.PlanningAgent;
import com.example.agentic.dto.StreamEvent;
import com.example.agentic.dto.StreamEvent.AgentType;
import com.example.agentic.dto.StreamEvent.EventType;
import com.example.agentic.tool.JpaQueryTool;
import com.example.agentic.tool.JpaWriteTool;
import com.example.agentic.tool.SchemaInfoTool;
import com.example.agentic.tool.VectorSearchTool;

import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.supervisor.SupervisorAgent;
import dev.langchain4j.agentic.supervisor.SupervisorResponseStrategy;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.StreamingChatModel;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * 채팅 처리를 담당하는 서비스 레이어.
 * Supervisor 패턴을 사용한 멀티 에이전트 오케스트레이션을 수행합니다.
 */
@Slf4j
@Service
public class ChatService {

    private final StreamingChatModel streamingChatModel;
    private final JpaQueryTool jpaQueryTool;
    private final JpaWriteTool jpaWriteTool;
    private final VectorSearchTool vectorSearchTool;
    private final SchemaInfoTool schemaInfoTool;

    // 세션별 ChatMemory 저장소
    private final Map<String, ChatMemory> chatMemoryStore = new ConcurrentHashMap<>();
    private static final int MAX_MESSAGES = 20;

    public ChatService(StreamingChatModel streamingChatModel,
                       JpaQueryTool jpaQueryTool,
                       JpaWriteTool jpaWriteTool,
                       VectorSearchTool vectorSearchTool,
                       SchemaInfoTool schemaInfoTool) {
        this.streamingChatModel = streamingChatModel;
        this.jpaQueryTool = jpaQueryTool;
        this.jpaWriteTool = jpaWriteTool;
        this.vectorSearchTool = vectorSearchTool;
        this.schemaInfoTool = schemaInfoTool;
    }

    private ChatMemory getOrCreateMemory(String sessionId) {
        return chatMemoryStore.computeIfAbsent(sessionId,
            id -> MessageWindowChatMemory.withMaxMessages(MAX_MESSAGES));
    }

    public void clearMemory(String sessionId) {
        chatMemoryStore.remove(sessionId);
    }

    /**
     * 사용자 메시지를 처리하고 에이전트 응답을 스트리밍합니다.
     *
     * @param message       사용자 입력 메시지
     * @param eventConsumer 스트리밍 이벤트 수신 Consumer
     * @return 최종 처리 결과
     */
    public String processChat(String message, Consumer<StreamEvent> eventConsumer) {
        sendWorkflowInfo(eventConsumer, "워크플로우 시작: Supervisor 패턴 오케스트레이션");

        // 각 에이전트별로 고정된 AgentType을 가진 adapter 생성
        StreamingChatModelAdapter plannerAdapter = createAdapter(eventConsumer, AgentType.PLANNER);
        StreamingChatModelAdapter analyzerAdapter = createAdapter(eventConsumer, AgentType.ANALYZER);
        StreamingChatModelAdapter guidelineAdapter = createAdapter(eventConsumer, AgentType.GUIDELINE);
        StreamingChatModelAdapter supervisorAdapter = createAdapter(eventConsumer, AgentType.SUPERVISOR);

        // Planning Agent 생성
        PlanningAgent planner = AgenticServices.agentBuilder(PlanningAgent.class)
            .chatModel(plannerAdapter)
            .tools(jpaQueryTool, jpaWriteTool, vectorSearchTool, schemaInfoTool)
            .chatMemory(MessageWindowChatMemory.withMaxMessages(10))
            .build();

        // Analyze Agent 생성 - 모든 데이터 관련 tool 연결
        AnalyzeAgent analyzer = AgenticServices.agentBuilder(AnalyzeAgent.class)
            .chatModel(analyzerAdapter)
            .tools(jpaQueryTool, jpaWriteTool, vectorSearchTool, schemaInfoTool)
            .chatMemory(MessageWindowChatMemory.withMaxMessages(10))
            .build();

        // Guideline Agent 생성
        GuidelineAgent verifier = AgenticServices.agentBuilder(GuidelineAgent.class)
            .chatModel(guidelineAdapter)
            .tools(jpaQueryTool, jpaWriteTool, vectorSearchTool, schemaInfoTool)
            .build();

        // Supervisor Agent 빌드 - SUMMARY 전략으로 최종 결과 생성
        // supervisorContext로 워크플로우 순서 명시
        String supervisorContext = """
            You are the Supervisor orchestrating a multi-agent workflow.

            WORKFLOW RULES (MUST FOLLOW IN ORDER):
            1. ALWAYS start with PlanningAgent to create an execution plan
            2. THEN call AnalyzeAgent to execute the plan using database tools
            3. FINALLY call GuidelineAgent to verify and validate the results

            You MUST call ALL three agents in sequence for every user request.
            Do not skip any agent. Each agent has a specific role in the pipeline.
            """;

        SupervisorAgent supervisor = AgenticServices.supervisorBuilder()
            .chatModel(supervisorAdapter)
            .subAgents(planner, analyzer, verifier)
            .supervisorContext(supervisorContext)
            .responseStrategy(SupervisorResponseStrategy.SCORED)
            .build();

        sendWorkflowInfo(eventConsumer, "에이전트 구성 완료, 처리 시작...");

        String result = supervisor.invoke(message);

        eventConsumer.accept(StreamEvent.builder()
            .eventType(EventType.FINAL_RESULT)
            .content(result)
            .build());

        return result;
    }

    private StreamingChatModelAdapter createAdapter(Consumer<StreamEvent> eventConsumer, AgentType agentType) {
        return new StreamingChatModelAdapter(streamingChatModel, eventConsumer, agentType);
    }

    /**
     * 단순화된 채팅 처리 - Analyzer 에이전트만 사용.
     * Supervisor 없이 직접 분석을 수행합니다.
     *
     * @param sessionId     세션 ID (대화 컨텍스트 유지용)
     * @param message       사용자 입력 메시지
     * @param eventConsumer 스트리밍 이벤트 수신 Consumer
     * @return 분석 결과
     */
    public String processChatSimple(String sessionId, String message, Consumer<StreamEvent> eventConsumer) {
        sendWorkflowInfo(eventConsumer, "단순 분석 모드: Analyzer 에이전트 직접 실행");

        StreamingChatModelAdapter analyzerAdapter = createAdapter(eventConsumer, AgentType.ANALYZER);
        ChatMemory chatMemory = getOrCreateMemory(sessionId);

        AnalyzeAgent analyzer = AgenticServices.agentBuilder(AnalyzeAgent.class)
            .chatModel(analyzerAdapter)
            .tools(jpaQueryTool, jpaWriteTool, vectorSearchTool, schemaInfoTool)
            .chatMemory(chatMemory)
            .build();

        sendWorkflowInfo(eventConsumer, "Analyzer 에이전트 실행 중...");

        String result = analyzer.analyze(message);

        eventConsumer.accept(StreamEvent.builder()
            .eventType(EventType.FINAL_RESULT)
            .content(result)
            .build());

        return result;
    }

    private void sendWorkflowInfo(Consumer<StreamEvent> eventConsumer, String message) {
        eventConsumer.accept(StreamEvent.builder()
            .eventType(EventType.WORKFLOW_INFO)
            .content(message)
            .build());
    }
}
