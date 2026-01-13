package com.example.agentic.controller;

import com.example.agentic.agent.AnalyzeAgent;
import com.example.agentic.agent.GuidelineAgent;
import com.example.agentic.agent.PlanningAgent;
import com.example.agentic.tool.JpaQueryTool;
import com.example.agentic.tool.SchemaInfoTool;
import com.example.agentic.tool.VectorSearchTool;
import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.supervisor.SupervisorAgent;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatModel chatModel;
    private final JpaQueryTool jpaQueryTool;
    private final VectorSearchTool vectorSearchTool;
    private final SchemaInfoTool schemaInfoTool;
    
    private final ExecutorService executor = Executors.newCachedThreadPool();

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamChat(@RequestParam String message) {
        SseEmitter emitter = new SseEmitter(300000L); // 5 minutes
        
        executor.submit(() -> {
            try {
                // Adapter: Uses sync ChatModel but simulates streaming by sending tokens sequentially
                // This provides real-time feedback while maintaining compatibility
                ChatModel streamingAdapter = new StreamingChatModelAdapter(chatModel, emitter);

                PlanningAgent planner = AgenticServices.agentBuilder(PlanningAgent.class)
                        .chatModel(streamingAdapter)
                        .chatMemory(MessageWindowChatMemory.withMaxMessages(10))
                        .build();

                AnalyzeAgent analyzer = AgenticServices.agentBuilder(AnalyzeAgent.class)
                        .chatModel(streamingAdapter)
                        .tools(jpaQueryTool, vectorSearchTool, schemaInfoTool)
                        .chatMemory(MessageWindowChatMemory.withMaxMessages(10))
                        .build();

                GuidelineAgent verifier = AgenticServices.agentBuilder(GuidelineAgent.class)
                        .chatModel(streamingAdapter)
                        .build();

                // Build Supervisor with these instrumented agents
                // No .listener() needed because the ChatModel itself is instrumented!
                SupervisorAgent supervisor = AgenticServices.supervisorBuilder()
                        .chatModel(streamingAdapter)
                        .subAgents(planner, analyzer, verifier)
                        .build();

                emitter.send(formatEvent("info", "Workflow started..."));
                
                String result = supervisor.invoke(message);
                
                emitter.send(formatEvent("finish", result));
                emitter.complete();
            } catch (Exception e) {
                log.error("Error", e);
                emitter.completeWithError(e);
            }
        });

        return emitter;
    }

    @RequiredArgsConstructor
    private class StreamingChatModelAdapter implements ChatModel {
        private final ChatModel delegate;
        private final SseEmitter emitter;

        @Override
        public ChatResponse chat(ChatRequest request) {
            // Generate the response synchronously
            ChatResponse response = delegate.chat(request);

            // Simulate streaming by splitting the response text into "tokens" and sending sequentially
            String text = response.aiMessage().text();
            String[] tokens = text.split(" ");

            for (String token : tokens) {
                send("token", token + " ");
                try {
                    Thread.sleep(50); // Simulate streaming delay
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }

            return response;
        }

        @Override
        public ChatResponse chat(List<ChatMessage> messages) {
             return chat(ChatRequest.builder().messages(messages).build());
        }

        private void send(String type, String content) {
            try {
                emitter.send(formatEvent(type, content));
            } catch (Exception e) {
                // ignore
            }
        }
    }

    private String formatEvent(String type, String content) {
        return String.format("{\"type\":\"%s\",\"content\":\"%s\"}", type, escapeJson(content));
    }

    private String escapeJson(String input) {
        if (input == null) return "";
        return input.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r");
    }
}
