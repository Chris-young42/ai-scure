import crypto from "crypto";

export function signHook(secret, timestamp, nonce, body) {
  return crypto
    .createHmac("sha256", secret)
    .update(`${timestamp}${nonce}${body}`)
    .digest("hex");
}

export function verifyHook(secret, timestamp, nonce, body, signature) {
  return signHook(secret, timestamp, nonce, body) === String(signature || "").toLowerCase();
}
