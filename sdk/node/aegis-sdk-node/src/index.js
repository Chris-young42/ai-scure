import axios from "axios";
import WebSocket from "ws";

export class AegisSdkClient {
  constructor(config) {
    this.config = config;
    this.http = axios.create({
      baseURL: config.gateway.httpBaseUrl,
      timeout: config.transport?.requestTimeoutMs || 3000,
      headers: { Authorization: `Bearer ${config.auth.instanceKey}` }
    });
    this.ws = null;
  }

  async register(payload) {
    const { data } = await this.http.post("/sdk/v1/register", payload);
    return data;
  }

  async fetchConfig() {
    const { tenantId, projectId, instanceId } = this.config;
    const { data } = await this.http.get(`/sdk/v1/config?tenantId=${tenantId}&projectId=${projectId}&instanceId=${instanceId}`);
    return data;
  }

  async publishEvent(envelope) {
    const { data } = await this.http.post("/sdk/v1/events", envelope);
    return data;
  }

  connectWs(onMessage) {
    const instanceKey = `${this.config.tenantId}:${this.config.projectId}:${this.config.instanceId}`;
    const wsUrl = `${this.config.gateway.wsUrl}?instanceKey=${encodeURIComponent(instanceKey)}`;
    this.ws = new WebSocket(wsUrl, {
      headers: { Authorization: `Bearer ${this.config.auth.instanceKey}` }
    });
    this.ws.on("message", (raw) => onMessage?.(String(raw)));
    return this.ws;
  }
}
