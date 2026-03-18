package com.example.demo.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class FinnhubWebSocketHandler extends TextWebSocketHandler {

    // 우리가 만든 Redis 창고와 JSON 번역기(ObjectMapper)를 불러옵니다.
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private WebSocketSession currentSession;

    private final Set<String> subscribedSymbols = ConcurrentHashMap.newKeySet();

    // 1. 서버와 연결이 성공하면 실행되는 메서드
    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        this.currentSession = session; // 연결 성공 시 통신선을 저장!
        log.info("Finnhub 웹소켓 서버에 성공적으로 연결되었습니다!");
    }

    public void addSubscription(String symbol) {
        // 이미 구독 중인 종목이면 무시하고, 모르는 종목일 때만 핀허브에 구독 요청을 보냅니다!
        if (!subscribedSymbols.contains(symbol) && currentSession != null && currentSession.isOpen()) {
            try {
                String message = String.format("{\"type\":\"subscribe\",\"symbol\":\"%s\"}", symbol);
                currentSession.sendMessage(new TextMessage(message));

                subscribedSymbols.add(symbol); // 구독 완료 도장 쾅!
                log.info("핀허브에 구독 자동 추가: {}", symbol);
            } catch (Exception e) {
                log.error("구독 추가 실패", e);
            }
        }
    }

    public void removeSubscription(String symbol) {
        if (subscribedSymbols.contains(symbol) && currentSession != null && currentSession.isOpen()) {
            try {
                String message = String.format("{\"type\":\"unsubscribe\",\"symbol\":\"%s\"}", symbol);
                currentSession.sendMessage(new TextMessage(message));

                subscribedSymbols.remove(symbol); // 목록에서 제거
                log.info("핀허브에 구독 해제: {}", symbol);
                redisTemplate.delete("stock:" + symbol);
            } catch (Exception e) {
                log.error("구독 해제 실패", e);
            }
        }
    }

    // 2. 1초마다 쏟아지는 실시간 데이터를 받아내는 메서드
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        JsonNode rootNode = objectMapper.readTree(payload);

        if (rootNode.has("type") && "trade".equals(rootNode.get("type").asText())) {
            JsonNode dataArray = rootNode.get("data");
            for (JsonNode data : dataArray) {
                String symbol = data.get("s").asText();
                String price = data.get("p").asText();
                redisTemplate.opsForValue().set("stock:" + symbol, price);
            }
        }
    }
}