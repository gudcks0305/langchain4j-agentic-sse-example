package com.example.agentic.controller;

import com.example.agentic.dto.StreamEvent;
import com.example.agentic.service.ChatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 채팅 API 컨트롤러.
 * SSE(Server-Sent Events)를 통해 실시간 스트리밍 응답을 제공합니다.
 */
@Slf4j
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;
    private final ExecutorService executor = Executors.newCachedThreadPool();

    /**
     * 스트리밍 채팅 엔드포인트.
     * SSE를 통해 에이전트별 응답을 실시간으로 전송합니다.
     *
     * @param sessionId 세션 ID (대화 컨텍스트 유지용)
     * @param message   사용자 입력 메시지
     * @return SseEmitter 스트리밍 응답
     */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamChat(
            @RequestParam(defaultValue = "default") String sessionId,
            @RequestParam String message) {
        SseEmitter emitter = new SseEmitter(300000L); // 5분 타임아웃

        executor.submit(() -> {
            try {
                chatService.processChatSimple(sessionId, message, event -> sendEvent(emitter, event));
                emitter.complete();
            } catch (Exception e) {
                log.error("Chat processing error", e);
                sendErrorEvent(emitter, e.getMessage());
                emitter.completeWithError(e);
            }
        });

        emitter.onCompletion(() -> log.debug("SSE connection completed"));
        emitter.onTimeout(() -> log.warn("SSE connection timed out"));
        emitter.onError(e -> log.error("SSE connection error", e));

        return emitter;
    }

    private void sendEvent(SseEmitter emitter, StreamEvent event) {
        try {
            emitter.send(event.toJson());
        } catch (Exception e) {
            log.warn("Failed to send SSE event: {}", e.getMessage());
        }
    }

    private void sendErrorEvent(SseEmitter emitter, String errorMessage) {
        try {
            StreamEvent errorEvent = StreamEvent.builder()
                    .eventType(StreamEvent.EventType.ERROR)
                    .content(errorMessage)
                    .build();
            emitter.send(errorEvent.toJson());
        } catch (Exception e) {
            log.warn("Failed to send error event: {}", e.getMessage());
        }
    }
}
