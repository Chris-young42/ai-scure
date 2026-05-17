package com.aegisops.sdk;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

public class AegisHookSigner {

    public String sign(String secret, String timestamp, String nonce, String body) {
        try {
            String content = timestamp + nonce + body;
            Mac hmac = Mac.getInstance("HmacSHA256");
            hmac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(hmac.doFinal(content.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("failed to sign hook payload", ex);
        }
    }

    public boolean verify(String secret, String timestamp, String nonce, String body, String signature) {
        return sign(secret, timestamp, nonce, body).equalsIgnoreCase(signature);
    }
}
