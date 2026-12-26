"""
Public, unauthenticated endpoints consumed by the player-website
(Next.js). These expose read-only server status, leaderboard data and the
store catalog, plus a mocked purchase endpoint, without requiring a panel
login — players browsing the website are not panel users.
"""
from fastapi import APIRouter, Depends, HTTPException
from sqlalchemy import desc
from sqlalchemy.orm import Session

from app.core.database import get_db
from app.models.order import Order
from app.models.player import Player
from app.models.server import Server
from app.models.store_item import StoreItem
from app.schemas.store import LeaderboardEntry, OrderCreate, OrderOut, StoreItemOut
from app.services.docker_manager import docker_manager
from app.services.rcon_client import RconClient, RconError, parse_online_list

router = APIRouter(prefix="/api/public", tags=["public"])


@router.get("/servers/{server_id}/status")
def server_status(server_id: int, db: Session = Depends(get_db)):
    server = db.query(Server).filter(Server.id == server_id).first()
    if not server:
        raise HTTPException(status_code=404, detail="Server not found")

    docker_status = docker_manager.get_status(server.docker_container_id) if server.docker_container_id else "stopped"
    online = docker_status == "running"

    player_count = 0
    players: list[str] = []
    if online:
        try:
            with RconClient("localhost", server.rcon_port, server.rcon_password) as rcon:
                response = rcon.command("papi-online")
            parsed = parse_online_list(response)
            if parsed:
                player_count = parsed["count"]
                players = parsed["players"]
        except RconError:
            pass  # server may still be booting up; report online but unknown player count

    return {
        "id": server.id,
        "name": server.name,
        "subdomain": server.subdomain,
        "ip": f"play.{server.subdomain}.example.com",
        "port": server.port,
        "mc_version": server.mc_version,
        "online": online,
        "player_count": player_count,
        "players": players,
    }


@router.get("/servers/{server_id}/leaderboard/playtime", response_model=list[LeaderboardEntry])
def leaderboard_playtime(server_id: int, limit: int = 10, db: Session = Depends(get_db)):
    rows = (
        db.query(Player)
        .filter(Player.server_id == server_id)
        .order_by(desc(Player.playtime_minutes))
        .limit(limit)
        .all()
    )
    return [LeaderboardEntry(username=p.username, value=p.playtime_minutes) for p in rows]


@router.get("/servers/{server_id}/leaderboard/balance", response_model=list[LeaderboardEntry])
def leaderboard_balance(server_id: int, limit: int = 10, db: Session = Depends(get_db)):
    rows = (
        db.query(Player)
        .filter(Player.server_id == server_id)
        .order_by(desc(Player.balance))
        .limit(limit)
        .all()
    )
    return [LeaderboardEntry(username=p.username, value=p.balance) for p in rows]


@router.get("/servers/{server_id}/store", response_model=list[StoreItemOut])
def store_items(server_id: int, db: Session = Depends(get_db)):
    return db.query(StoreItem).filter(StoreItem.server_id == server_id).all()


@router.post("/servers/{server_id}/store/checkout", response_model=OrderOut)
def checkout(server_id: int, payload: OrderCreate, db: Session = Depends(get_db)):
    """
    Mocked checkout flow: no real payment provider is integrated. The order
    is created and immediately marked "fulfilled", and — if the server is
    online — the item's command_on_purchase is executed via RCON with
    `{player}` substituted for the buyer's username. This is enough to
    demonstrate the end-to-end flow (store -> order -> in-game delivery)
    without wiring up a real payment gateway (see roadmap.md risk notes on
    iyzico/Shopier integration).
    """
    item = db.query(StoreItem).filter(StoreItem.id == payload.item_id, StoreItem.server_id == server_id).first()
    if not item:
        raise HTTPException(status_code=404, detail="Store item not found")

    player = db.query(Player).filter(Player.server_id == server_id, Player.uuid == payload.player_uuid).first()
    if not player:
        player = Player(
            server_id=server_id,
            uuid=payload.player_uuid,
            username=payload.player_username,
            balance=0,
            playtime_minutes=0,
        )
        db.add(player)
        db.commit()
        db.refresh(player)

    order = Order(
        server_id=server_id,
        player_id=player.id,
        item_id=item.id,
        status="pending",
        payment_provider="mock",
    )
    db.add(order)
    db.commit()
    db.refresh(order)

    server = db.query(Server).filter(Server.id == server_id).first()
    delivered = False
    if server and server.docker_container_id and docker_manager.get_status(server.docker_container_id) == "running":
        try:
            command = item.command_on_purchase.replace("{player}", player.username)
            with RconClient("localhost", server.rcon_port, server.rcon_password) as rcon:
                rcon.command(command)
            delivered = True
        except RconError:
            delivered = False

    order.status = "fulfilled" if delivered else "paid"
    db.commit()
    db.refresh(order)
    return order
