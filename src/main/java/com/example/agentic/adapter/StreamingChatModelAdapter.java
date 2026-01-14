package com.example.agentic.adapter;

import com.example.agentic.dto.StreamEvent;
import com.example.agentic.dto.StreamEvent.AgentType;
import com.example.agentic.dto.StreamEvent.EventType;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * StreamingChatModel을 ChatModel 인터페이스로 감싸는 어댑터.
 * 각 에이전트별로 고정된 AgentType을 가지며, 실제 토큰 스트리밍을 지원합니다.
 */
@Slf4j
public class StreamingChatModelAdapter implements ChatModel {

    private final StreamingChatModel delegate;
    private final Consumer<StreamEvent> eventConsumer;
    private final AgentType agentType;

    public StreamingChatModelAdapter(StreamingChatModel delegate, Consumer<StreamEvent> eventConsumer, AgentType agentType) {
        this.delegate = delegate;
        this.eventConsumer = eventConsumer;
        this.agentType = agentType;
    }

    @Override
    public ChatResponse chat(ChatRequest request) {
        // Agent 시작 이벤트 발송
        sendEvent(StreamEvent.builder()
                .eventType(EventType.AGENT_START)
                .agentType(agentType)
                .content(agentType.getDisplayName() + " 처리 시작")
                .build());

        StringBuilder fullResponse = new StringBuilder();
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<ChatResponse> responseRef = new AtomicReference<>();

        delegate.chat(request, new StreamingChatResponseHandler() {
            @Override
            public void onPartialResponse(String partialResponse) {
                fullResponse.append(partialResponse);
                sendEvent(StreamEvent.builder()
                        .eventType(EventType.AGENT_TOKEN)
                        .agentType(agentType)
                        .content(partialResponse)
                        .build());
            }

            @Override
            public void onCompleteResponse(ChatResponse response) {
                responseRef.set(response);
                sendEvent(StreamEvent.builder()
                        .eventType(EventType.AGENT_COMPLETE)
                        .agentType(agentType)
                        .content("완료")
                        .build());
                latch.countDown();
            }

            @Override
            public void onError(Throwable error) {
                log.error("Streaming error for agent {}", agentType, error);
                sendEvent(StreamEvent.builder()
                        .eventType(EventType.ERROR)
                        .agentType(agentType)
                        .content(error.getMessage())
                        .build());
                latch.countDown();
            }
        });

        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        ChatResponse response = responseRef.get();
        if (response != null) {
            return response;
        }

        return ChatResponse.builder()
                .aiMessage(AiMessage.from(fullResponse.toString()))
                .build();
    }

    @Override
    public ChatResponse chat(List<ChatMessage> messages) {
        return chat(ChatRequest.builder().messages(messages).build());
    }

    private void sendEvent(StreamEvent event) {
        try {
            eventConsumer.accept(event);
        } catch (Exception e) {
            log.warn("Failed to send event: {}", e.getMessage());
        }
    }
}
