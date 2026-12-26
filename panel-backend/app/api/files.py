from fastapi import APIRouter, Depends, HTTPException
from sqlalchemy.orm import Session

from app.core.database import get_db
from app.core.deps import get_current_user
from app.models.server import Server
from app.models.user import User
from app.schemas.file_manager import FileContentResponse, FileListResponse, FileWriteRequest
from app.services import file_manager
from app.services.file_manager import PathTraversalError

router = APIRouter(prefix="/api/servers/{server_id}/files", tags=["files"])


def _check_ownership(db: Session, server_id: int, user: User) -> Server:
    server = db.query(Server).filter(Server.id == server_id, Server.owner_id == user.id).first()
    if not server:
        raise HTTPException(status_code=404, detail="Server not found")
    return server


@router.get("", response_model=FileListResponse)
def list_files(server_id: int, path: str = "", db: Session = Depends(get_db), user: User = Depends(get_current_user)):
    _check_ownership(db, server_id, user)
    try:
        entries = file_manager.list_dir(server_id, path)
    except PathTraversalError as exc:
        raise HTTPException(status_code=400, detail=str(exc)) from exc
    except FileNotFoundError as exc:
        raise HTTPException(status_code=404, detail=str(exc)) from exc
    return FileListResponse(path=path, entries=entries)


@router.get("/content", response_model=FileContentResponse)
def read_file(server_id: int, path: str, db: Session = Depends(get_db), user: User = Depends(get_current_user)):
    _check_ownership(db, server_id, user)
    try:
        content = file_manager.read_file(server_id, path)
    except PathTraversalError as exc:
        raise HTTPException(status_code=400, detail=str(exc)) from exc
    except FileNotFoundError as exc:
        raise HTTPException(status_code=404, detail=str(exc)) from exc
    except ValueError as exc:
        raise HTTPException(status_code=413, detail=str(exc)) from exc
    return FileContentResponse(path=path, content=content)


@router.put("/content", response_model=FileContentResponse)
def write_file(server_id: int, payload: FileWriteRequest, db: Session = Depends(get_db), user: User = Depends(get_current_user)):
    _check_ownership(db, server_id, user)
    try:
        file_manager.write_file(server_id, payload.path, payload.content)
    except PathTraversalError as exc:
        raise HTTPException(status_code=400, detail=str(exc)) from exc
    return FileContentResponse(path=payload.path, content=payload.content)


@router.delete("")
def delete_file(server_id: int, path: str, db: Session = Depends(get_db), user: User = Depends(get_current_user)):
    _check_ownership(db, server_id, user)
    try:
        file_manager.delete_file(server_id, path)
    except PathTraversalError as exc:
        raise HTTPException(status_code=400, detail=str(exc)) from exc
    except FileNotFoundError as exc:
        raise HTTPException(status_code=404, detail=str(exc)) from exc
    return {"deleted": path}
