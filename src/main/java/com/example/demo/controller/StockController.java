package com.example.demo.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import com.example.demo.websocket.FinnhubWebSocketHandler;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stocks")
@RequiredArgsConstructor
// 프론트엔드(5173 포트)에서 백엔드(8080 포트)로 데이터를 요청할 수 있도록 CORS 통신을 허용해 줍니다.
@CrossOrigin(origins = "http://localhost:5173")
public class StockController {

    private final StringRedisTemplate redisTemplate;
    private final FinnhubWebSocketHandler webSocketHandler;

    @GetMapping("/prices")
    public Map<String, String> getRealTimePrices(@RequestParam List<String> symbols) {
        Map<String, String> stockPrices = new HashMap<>();

        for (String symbol : symbols) {
            // Redis 창고에서 주식 가격 꺼내오기
            webSocketHandler.addSubscription(symbol);
            String price = redisTemplate.opsForValue().get("stock:" + symbol);

            // 만약 서버가 켜진 직후라 아직 거래가 발생하지 않아 데이터가 없다면 "로딩중" 반환
            stockPrices.put(symbol, price != null ? price : "로딩중...");
        }

        return stockPrices;
    }

    // 종목 추가 API
    @PostMapping("/subscribe/{symbol}")
    public void subscribeStock(@PathVariable String symbol) {
        webSocketHandler.addSubscription(symbol);
    }

    // 종목 삭제 API
    @DeleteMapping("/subscribe/{symbol}")
    public void unsubscribeStock(@PathVariable String symbol) {
        webSocketHandler.removeSubscription(symbol);
    }
}