import httpx
import websockets


class AegisSdkClient:
    def __init__(self, config: dict):
        self.config = config
        self.http_base = config["gateway"]["httpBaseUrl"]
        self.ws_url = config["gateway"]["wsUrl"]
        self.instance_key = config["auth"]["instanceKey"]

    async def register(self, payload: dict) -> dict:
        async with httpx.AsyncClient(base_url=self.http_base, timeout=3.0) as client:
            response = await client.post("/sdk/v1/register", json=payload, headers=self._auth_header())
            response.raise_for_status()
            return response.json()

    async def fetch_config(self) -> dict:
        tenant_id = self.config["tenantId"]
        project_id = self.config["projectId"]
        instance_id = self.config["instanceId"]
        path = f"/sdk/v1/config?tenantId={tenant_id}&projectId={project_id}&instanceId={instance_id}"
        async with httpx.AsyncClient(base_url=self.http_base, timeout=3.0) as client:
            response = await client.get(path, headers=self._auth_header())
            response.raise_for_status()
            return response.json()

    async def publish_event(self, envelope: dict) -> dict:
        async with httpx.AsyncClient(base_url=self.http_base, timeout=3.0) as client:
            response = await client.post("/sdk/v1/events", json=envelope, headers=self._auth_header())
            response.raise_for_status()
            return response.json()

    async def connect_ws(self):
        instance_key = f"{self.config['tenantId']}:{self.config['projectId']}:{self.config['instanceId']}"
        ws_url = f"{self.ws_url}?instanceKey={instance_key}"
        return await websockets.connect(
            ws_url,
            additional_headers={"Authorization": f"Bearer {self.instance_key}"},
            ping_interval=30,
            ping_timeout=10,
        )

    def _auth_header(self) -> dict:
        return {"Authorization": f"Bearer {self.instance_key}"}
