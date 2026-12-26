"""
Docker SDK wrapper for provisioning per-server Minecraft containers.

Each server runs as its own container based on the `itzg/minecraft-server`
image (https://github.com/itzg/docker-minecraft-server), which accepts a
rich set of environment variables to configure the Paper server, RAM limits,
RCON, EULA acceptance, etc. We mount a dedicated host directory per server
so world data / plugins survive container recreation and are reachable by
the file manager API.
"""
from __future__ import annotations

import os
import secrets

import docker
from docker.errors import NotFound

from app.core.config import settings

CONTAINER_LABEL = "mcplatform.managed"


class DockerManager:
    def __init__(self) -> None:
        self.client = docker.DockerClient(base_url=settings.docker_host)

    # -- provisioning -----------------------------------------------------
    def server_data_dir(self, server_id: int) -> str:
        path = os.path.join(settings.servers_data_dir, str(server_id))
        os.makedirs(path, exist_ok=True)
        # The core plugin jar is expected to be placed here by an operator /
        # CI step before first start: data/servers/<id>/plugins/MCPlatformCore.jar
        os.makedirs(os.path.join(path, "plugins"), exist_ok=True)
        return path

    def generate_rcon_password(self) -> str:
        return secrets.token_urlsafe(16)

    def create_container(
        self,
        server_id: int,
        name: str,
        mc_version: str,
        ram_mb: int,
        port: int,
        rcon_port: int,
        rcon_password: str,
    ):
        data_dir = self.server_data_dir(server_id)
        container_name = f"mc-platform-server-{server_id}"

        environment = {
            "EULA": "TRUE",
            "TYPE": "PAPER",
            "VERSION": mc_version,
            "MEMORY": f"{ram_mb}M",
            "ENABLE_RCON": "true",
            "RCON_PORT": str(rcon_port),
            "RCON_PASSWORD": rcon_password,
            "SERVER_NAME": name,
            "ONLINE_MODE": "TRUE",
        }

        container = self.client.containers.create(
            image=settings.minecraft_docker_image,
            name=container_name,
            detach=True,
            environment=environment,
            ports={
                "25565/tcp": port,
                f"{rcon_port}/tcp": rcon_port,
            },
            volumes={os.path.abspath(data_dir): {"bind": "/data", "mode": "rw"}},
            mem_limit=f"{ram_mb}m",
            labels={CONTAINER_LABEL: "true", "mcplatform.server_id": str(server_id)},
            restart_policy={"Name": "unless-stopped"},
        )
        return container

    def start_container(self, container_id: str) -> None:
        container = self.client.containers.get(container_id)
        container.start()

    def stop_container(self, container_id: str) -> None:
        container = self.client.containers.get(container_id)
        container.stop(timeout=30)

    def remove_container(self, container_id: str, force: bool = True) -> None:
        try:
            container = self.client.containers.get(container_id)
            container.remove(force=force)
        except NotFound:
            pass

    def get_status(self, container_id: str) -> str:
        try:
            container = self.client.containers.get(container_id)
            container.reload()
            docker_status = container.status  # created|running|exited|paused|restarting
            return {"running": "running", "exited": "stopped", "created": "creating"}.get(
                docker_status, docker_status
            )
        except NotFound:
            return "stopped"

    def stream_logs(self, container_id: str, tail: int = 200):
        """Generator yielding decoded log lines, following the container's stdout."""
        container = self.client.containers.get(container_id)
        for chunk in container.logs(stream=True, follow=True, tail=tail):
            yield chunk.decode("utf-8", errors="replace")

    def allocate_port(self, used_ports: set[int]) -> int:
        for port in range(settings.mc_port_range_start, settings.mc_port_range_end + 1):
            if port not in used_ports:
                return port
        raise RuntimeError("No free port available in the configured MC port range")


docker_manager = DockerManager()
