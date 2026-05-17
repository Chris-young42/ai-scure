import hmac
import hashlib


def sign_hook(secret: str, timestamp: str, nonce: str, body: str) -> str:
    content = f"{timestamp}{nonce}{body}".encode("utf-8")
    return hmac.new(secret.encode("utf-8"), content, hashlib.sha256).hexdigest()


def verify_hook(secret: str, timestamp: str, nonce: str, body: str, signature: str) -> bool:
    return sign_hook(secret, timestamp, nonce, body) == (signature or "").lower()
