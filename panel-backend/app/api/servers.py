from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.orm import Session

from app.core.deps import get_current_user
from app.core.database import get_db
from app.models.server import Server
from app.models.user import User
from app.schemas.server import ServerCreate, ServerOut
from app.services.docker_manager import docker_manager

router = APIRouter(prefix="/api/servers", tags=["servers"])


@router.get("", response_model=list[ServerOut])
def list_servers(db: Session = Depends(get_db), user: User = Depends(get_current_user)):
    servers = db.query(Server).filter(Server.owner_id == user.id).all()
    for s in servers:
        if s.docker_container_id:
            s.status = docker_manager.get_status(s.docker_container_id)
    db.commit()
    return servers


@router.post("", response_model=ServerOut, status_code=status.HTTP_201_CREATED)
def create_server(payload: ServerCreate, db: Session = Depends(get_db), user: User = Depends(get_current_user)):
    existing = db.query(Server).filter(Server.subdomain == payload.subdomain).first()
    if existing:
        raise HTTPException(status_code=400, detail="Subdomain already in use")

    used_ports = {row[0] for row in db.query(Server.port).all()}
    port = payload.port or docker_manager.allocate_port(used_ports)
    rcon_port = port + 10000  # simple deterministic offset to avoid collisions
    rcon_password = docker_manager.generate_rcon_password()

    server = Server(
        owner_id=user.id,
        name=payload.name,
        subdomain=payload.subdomain,
        status="creating",
        mc_version=payload.mc_version,
        ram_mb=payload.ram_mb,
        port=port,
        rcon_port=rcon_port,
        rcon_password=rcon_password,
    )
    db.add(server)
    db.commit()
    db.refresh(server)

    container = docker_manager.create_container(
        server_id=server.id,
        name=server.name,
        mc_version=server.mc_version,
        ram_mb=server.ram_mb,
        port=server.port,
        rcon_port=server.rcon_port,
        rcon_password=server.rcon_password,
    )
    server.docker_container_id = container.id
    server.status = "stopped"
    db.commit()
    db.refresh(server)
    return server


@router.get("/{server_id}", response_model=ServerOut)
def get_server(server_id: int, db: Session = Depends(get_db), user: User = Depends(get_current_user)):
    server = _get_owned_server(db, server_id, user)
    if server.docker_container_id:
        server.status = docker_manager.get_status(server.docker_container_id)
        db.commit()
    return server


@router.post("/{server_id}/start", response_model=ServerOut)
def start_server(server_id: int, db: Session = Depends(get_db), user: User = Depends(get_current_user)):
    server = _get_owned_server(db, server_id, user)
    docker_manager.start_container(server.docker_container_id)
    server.status = "running"
    db.commit()
    db.refresh(server)
    return server


@router.post("/{server_id}/stop", response_model=ServerOut)
def stop_server(server_id: int, db: Session = Depends(get_db), user: User = Depends(get_current_user)):
    server = _get_owned_server(db, server_id, user)
    docker_manager.stop_container(server.docker_container_id)
    server.status = "stopped"
    db.commit()
    db.refresh(server)
    return server


@router.delete("/{server_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_server(server_id: int, db: Session = Depends(get_db), user: User = Depends(get_current_user)):
    server = _get_owned_server(db, server_id, user)
    if server.docker_container_id:
        docker_manager.remove_container(server.docker_container_id)
    db.delete(server)
    db.commit()
    return None


def _get_owned_server(db: Session, server_id: int, user: User) -> Server:
    server = db.query(Server).filter(Server.id == server_id, Server.owner_id == user.id).first()
    if not server:
        raise HTTPException(status_code=404, detail="Server not found")
    return server
