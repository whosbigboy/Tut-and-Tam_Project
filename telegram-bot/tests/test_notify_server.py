import pytest
from aiohttp.test_utils import TestClient, TestServer

from app.notify_server import build_app


class FakeBot:
    def __init__(self, fail: bool = False):
        self.fail = fail
        self.sent = []

    async def send_message(self, chat_id, text):
        if self.fail:
            raise RuntimeError("chat not found")
        self.sent.append((chat_id, text))


@pytest.mark.asyncio
async def test_contract_notification_is_sent_to_customer_chat():
    bot = FakeBot()
    async with TestClient(TestServer(build_app(bot, "secret", "http://mailer:8025"))) as client:
        response = await client.post(
            "/api/notify",
            headers={"X-Bot-Secret": "secret"},
            json={
                "kind": "CONTRACT_PAID",
                "text": "Договор TT-2026-ABC234 оплачен",
                "chatIds": ["123456789"],
                "emails": [],
                "subject": "Договор",
            },
        )
        assert response.status == 200
        payload = await response.json()
        assert payload["telegram"] == 1
        assert bot.sent[0][0] == "123456789"
        assert "TT-2026-ABC234" in bot.sent[0][1]


@pytest.mark.asyncio
async def test_failed_telegram_delivery_does_not_break_notification_endpoint():
    bot = FakeBot(fail=True)
    async with TestClient(TestServer(build_app(bot, "secret", "http://mailer:8025"))) as client:
        response = await client.post(
            "/api/notify",
            headers={"X-Bot-Secret": "secret"},
            json={"kind": "CONTRACT_PAID", "text": "text", "chatIds": ["42"], "emails": []},
        )
        assert response.status == 200
        payload = await response.json()
        assert payload["telegram"] == 0


@pytest.mark.asyncio
async def test_notification_rejects_wrong_secret():
    bot = FakeBot()
    async with TestClient(TestServer(build_app(bot, "secret", "http://mailer:8025"))) as client:
        response = await client.post(
            "/api/notify",
            headers={"X-Bot-Secret": "wrong"},
            json={"kind": "CONTRACT_PAID", "text": "text", "chatIds": ["42"]},
        )
        assert response.status == 403
