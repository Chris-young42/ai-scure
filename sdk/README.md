# Aegis SDK Bundle

## Included

- `spec/sdkProtocol.md`: HTTP/WS/AegisHook protocol spec.
- `config/aegisSdk.yaml`: enterprise instance configuration template.
- `java/aegis-sdk-java`: Java SDK starter skeleton.
- `node/aegis-sdk-node`: Node.js SDK skeleton.
- `python/aegis_sdk_python`: Python SDK skeleton.

## Integration Path

1. Enterprise imports `aegisSdk.yaml`.
2. Service initializes SDK client and calls `register`.
3. SDK pulls config, opens WS channel, and starts event publishing.
4. AegisHook validates signature and acknowledges execution result.
