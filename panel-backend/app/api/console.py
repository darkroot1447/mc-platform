"""
Live console WebSocket endpoint and RCON command relay.

GET  /api/servers/{id}/console/ws   -> WebSocket, streams `docker logs -f`
POST /api/servers/{id}/console/command -> sends one command over RCON and
    returns the plugin's response text (see core-plugin/README.md for the
    exact output format of the papi-* bridge commands).
"""
import asyncio

from fastapi import APIRouter, Depends, HTTPException, WebSocket, WebSocketDisconnect
from sqlalchemy.orm import Session

from app.core.database import get_db
from app.core.deps import get_current_user
from app.models.server import Server
from app.models.server_log import ServerLog
from app.models.user import User
from app.schemas.server import ServerCommand
from app.services.docker_manager import docker_manager
from app.services.rcon_client import RconClient, RconError

router = APIRouter(prefix="/api/servers", tags=["console"])


@router.websocket("/{server_id}/console/ws")
async def console_ws(websocket: WebSocket, server_id: int, db: Session = Depends(get_db)):
    await websocket.accept()
    server = db.query(Server).filter(Server.id == server_id).first()
    if not server or not server.docker_container_id:
        await websocket.send_text("ERROR: server not found or never started")
        await websocket.close()
        return

    loop = asyncio.get_event_loop()
    queue: asyncio.Queue[str] = asyncio.Queue()

    def pump_logs():
        try:
            for line in docker_manager.stream_logs(server.docker_container_id):
                asyncio.run_coroutine_threadsafe(queue.put(line), loop)
        except Exception as exc:  # container stopped, stream ended, etc.
            asyncio.run_coroutine_threadsafe(queue.put(f"[console closed: {exc}]"), loop)

    log_task = loop.run_in_executor(None, pump_logs)

    try:
        while True:
            line = await queue.get()
            await websocket.send_text(line)
    except WebSocketDisconnect:
        pass
    finally:
        log_task.cancel()


@router.post("/{server_id}/console/command")
def send_command(
    server_id: int,
    payload: ServerCommand,
    db: Session = Depends(get_db),
    user: User = Depends(get_current_user),
):
    server = db.query(Server).filter(Server.id == server_id, Server.owner_id == user.id).first()
    if not server:
        raise HTTPException(status_code=404, detail="Server not found")

    try:
        with RconClient("localhost", server.rcon_port, server.rcon_password) as rcon:
            response = rcon.command(payload.command)
    except RconError as exc:
        raise HTTPException(status_code=502, detail=f"RCON error: {exc}") from exc

    db.add(ServerLog(server_id=server.id, log_type="command", content=f"> {payload.command}\n{response}"))
    db.commit()
    return {"command": payload.command, "response": response}
