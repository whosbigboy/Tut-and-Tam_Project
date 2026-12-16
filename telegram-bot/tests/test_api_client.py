import asyncio
import json

import httpx
import pytest

from app.api_client import BackendClient, BackendError


def run(coro):
    return asyncio.run(coro)


def make_client(handler):
    return BackendClient("http://backend:8080", transport=httpx.MockTransport(handler))


def test_contract_check_success():
    def handler(request: httpx.Request) -> httpx.Response:
        assert request.url.path == "/api/auth/tourist/contract-check"
        body = json.loads(request.content)
        assert body["contractNumber"] == "CN-2026-001"
        assert "tgId" not in body
        return httpx.Response(200, json={"found": True, "members": [{"touristId": "t1", "fio": "Мария"}]})

    client = make_client(handler)
    result = run(client.contract_check("CN-2026-001"))
    assert result["found"] is True
    assert result["members"][0]["fio"] == "Мария"
    run(client.close())


def test_login_and_link_telegram_use_token():
    seen = {}

    def handler(request: httpx.Request) -> httpx.Response:
        if request.url.path.endswith("/login"):
            return httpx.Response(200, json={
                "authenticated": True, "userId": "u1", "fio": "Мария", "role": "TOURIST", "token": "jwt-token",
            })
        seen["auth"] = request.headers.get("Authorization")
        assert request.url.path == "/api/tourists/me/telegram"
        assert json.loads(request.content)["tgId"] == 777
        return httpx.Response(204)

    client = make_client(handler)
    login = run(client.tourist_login("CN-2026-001", "t1"))
    assert login["token"] == "jwt-token"
    run(client.link_telegram(login["token"], 777))
    assert seen["auth"] == "Bearer jwt-token"
    run(client.close())


def test_telegram_start_links_username_and_returns_pending():
    def handler(request: httpx.Request) -> httpx.Response:
        assert request.url.path == "/api/auth/tourist/telegram/start"
        assert json.loads(request.content) == {"tgId": 42, "username": "ivan_petrov"}
        return httpx.Response(200, json={"linked": True, "touristId": "t1", "pending": [
            {"id": "n1", "text": "Номер договора: TT-2026-ABC234"}
        ]})

    client = make_client(handler)
    result = run(client.telegram_start(42, "ivan_petrov"))
    assert result["linked"] is True
    assert result["pending"][0]["id"] == "n1"
    run(client.close())


def test_contract_check_sends_tg_id_for_rate_limit():
    def handler(request: httpx.Request) -> httpx.Response:
        assert json.loads(request.content)["tgId"] == 99
        return httpx.Response(200, json={"found": False, "members": []})

    client = make_client(handler)
    result = run(client.contract_check("tt2026abc234", 99))
    assert result["found"] is False
    run(client.close())


def test_contract_check_passes_telegram_username_for_auto_binding():
    def handler(request: httpx.Request) -> httpx.Response:
        body = json.loads(request.content)
        assert body == {"contractNumber": "TT-2026-ABC234", "tgId": 99, "username": "ivan_petrov"}
        return httpx.Response(200, json={"found": True, "members": [], "matchedTouristId": "t1", "matchedFio": "Иван"})

    client = make_client(handler)
    result = run(client.contract_check("TT-2026-ABC234", 99, "ivan_petrov"))
    assert result["matchedTouristId"] == "t1"
    run(client.close())


def test_backend_error_message_is_surfaced():
    def handler(request: httpx.Request) -> httpx.Response:
        return httpx.Response(400, json={"message": "Оценка должна быть от 1 до 5"})

    client = make_client(handler)
    with pytest.raises(BackendError) as error:
        run(client.send_feedback("token", "tour-1", 9, "плохо"))
    assert "Оценка должна быть от 1 до 5" in error.value.message
    assert error.value.status == 400
    run(client.close())


def test_register_manager_posts_public_payload():
    def handler(request: httpx.Request) -> httpx.Response:
        assert request.url.path == "/api/managers/register"
        body = json.loads(request.content)
        assert body == {"fio": "Павел Смирнов", "email": "pavel@example.com"}
        return httpx.Response(201, json={
            "success": True, "message": "Менеджер зарегистрирован", "password": "StrongPass1234!",
        })

    client = make_client(handler)
    result = run(client.register_manager("Павел Смирнов", "pavel@example.com"))
    assert result["success"] is True
    assert result["password"] == "StrongPass1234!"
    run(client.close())


def test_network_error_is_wrapped():
    def handler(request: httpx.Request) -> httpx.Response:
        raise httpx.ConnectError("no route", request=request)

    client = make_client(handler)
    with pytest.raises(BackendError) as error:
        run(client.public_tours())
    assert "недоступен" in error.value.message
    run(client.close())


def test_group_and_tour_shapes():
    def handler(request: httpx.Request) -> httpx.Response:
        if request.url.path.endswith("/group"):
            return httpx.Response(200, json={"groupId": "g1", "groupName": "Кедр", "participants": 2, "members": []})
        return httpx.Response(200, json={
            "tourId": "t1", "tourName": "Алтай", "events": [], "progressPercent": 0, "nextEvent": None,
        })

    client = make_client(handler)
    group = run(client.my_group("token"))
    tour = run(client.my_tour("token"))
    assert group["groupName"] == "Кедр"
    assert tour["tourName"] == "Алтай"
    run(client.close())
