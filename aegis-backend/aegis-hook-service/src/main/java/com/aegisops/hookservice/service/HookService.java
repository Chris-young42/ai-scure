package com.aegisops.hookservice.service;

import com.aegisops.hookservice.model.HookDeliveryResult;
import com.aegisops.hookservice.model.HookDispatchRequest;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class HookService {

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Map<String, HookDispatchRequest> deadLetterStore = new ConcurrentHashMap<>();

    public HookDeliveryResult dispatch(HookDispatchRequest request) throws JsonProcessingException {
        int[] backoffMs = new int[] {1000, 2000, 4000, 8000, 16000};
        int attempts = 0;
        for (int delay : backoffMs) {
            attempts++;
            if (sendOnce(request)) {
                return new HookDeliveryResult(request.hookEventId(), true, attempts, "delivered");
            }
            try {
                Thread.sleep(delay);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        deadLetterStore.put(request.hookEventId(), request);
        return new HookDeliveryResult(request.hookEventId(), false, attempts, "deadLetter");
    }

    public int deadLetterCount() {
        return deadLetterStore.size();
    }

    private boolean sendOnce(HookDispatchRequest request) throws JsonProcessingException {
        String body = objectMapper.writeValueAsString(Map.of(
            "hookEventId", request.hookEventId(),
            "hookType", request.hookType(),
            "tenantId", request.tenantId(),
            "projectId", request.projectId(),
            "traceId", request.traceId(),
            "payload", request.payload() == null ? Map.of() : request.payload()
        ));

        String timestamp = Instant.now().toString();
        String nonce = request.hookEventId();
        String signature = sign(request.secret(), timestamp, nonce, body);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.add("xAegisTenant", request.tenantId());
        headers.add("xAegisTimestamp", timestamp);
        headers.add("xAegisNonce", nonce);
        headers.add("xAegisSignature", signature);

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(request.targetUrl(), new HttpEntity<>(body, headers), String.class);
            return response.getStatusCode().is2xxSuccessful();
        } catch (Exception ex) {
            return false;
        }
    }

    private String sign(String secret, String timestamp, String nonce, String body) {
        try {
            String content = timestamp + nonce + body;
            Mac hmac = Mac.getInstance("HmacSHA256");
            hmac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(hmac.doFinal(content.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("failed to sign", ex);
        }
    }
}