package com.example.demo.config;

import com.example.demo.websocket.FinnhubWebSocketHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.client.WebSocketConnectionManager;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;

@Configuration
@RequiredArgsConstructor
public class WebSocketClientConfig {

    private final FinnhubWebSocketHandler webSocketHandler;

    // application.yml에 적어둔 API 키를 가져옵니다.
    @Value("${finnhub.api.key}")
    private String apiKey;

    @Bean
    public WebSocketConnectionManager webSocketConnectionManager() {
        // 핀허브 웹소켓 주소에 API 키를 붙여서 클라이언트를 생성합니다.
        StandardWebSocketClient client = new StandardWebSocketClient();
        String url = "wss://ws.finnhub.io?token=" + apiKey;

        WebSocketConnectionManager manager = new WebSocketConnectionManager(client, webSocketHandler, url);
        // 스프링 부트가 켜질 때 자동으로 소켓 연결을 시작하도록 설정합니다.
        manager.setAutoStartup(true);

        return manager;
    }
}