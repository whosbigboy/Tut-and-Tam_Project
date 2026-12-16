"""Точка входа Telegram-бота.

Если BOT_TOKEN не задан, сервис не падает: поднимается только HTTP-приёмник
уведомлений, а сообщения пишутся в лог. Это удобно для локального docker-compose.
"""
from __future__ import annotations

import asyncio
import logging
import os
import signal
import socket
from pathlib import Path

from aiogram import Bot, Dispatcher
from aiogram.client.default import DefaultBotProperties
from aiogram.enums import ParseMode
from aiogram.types import BotCommand
from aiohttp import web

from . import handlers
from .api_client import BackendClient
from .config import Settings
from .notify_server import build_app
from .session import SessionStore

_log_file = Path(os.getenv("LOG_FILE", "logs/bot.log"))
_log_file.parent.mkdir(parents=True, exist_ok=True)
logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s %(levelname)s [%(name)s] %(message)s",
    handlers=[
        logging.StreamHandler(),
        logging.FileHandler(_log_file, encoding="utf-8"),
    ],
)
log = logging.getLogger("tutandtam.bot")
log.info("Логирование бота записывается в %s", _log_file)

# Docker Desktop на Windows: из контейнера доступен IPv6-адрес Telegram, но IPv6-маршрута нет,
# а часть IPv4-адресов api.telegram.org не отвечает. Поэтому при старте выбираем первый
# реально доступный IPv4 и подсовываем его резолверу.
_original_getaddrinfo = socket.getaddrinfo
_telegram_ip: str | None = None


def _find_reachable_telegram_ip() -> str | None:
    try:
        infos = _original_getaddrinfo("api.telegram.org", 443, socket.AF_INET, socket.SOCK_STREAM)
    except OSError:
        return None
    for info in infos:
        ip = str(info[4][0])
        try:
            with socket.create_connection((ip, 443), timeout=3):
                return ip
        except OSError:
            continue
    return None


def _ipv4_first(host, port, family=0, type=0, proto=0, flags=0):
    infos = _original_getaddrinfo(host, port, family, type, proto, flags)
    if _telegram_ip and host == "api.telegram.org":
        forced = [
            (family_, socktype, proto_, canon, (_telegram_ip, sockaddr[1]))
            for family_, socktype, proto_, canon, sockaddr in infos
            if family_ == socket.AF_INET
        ]
        if forced:
            return forced
    return sorted(infos, key=lambda info: 0 if info[0] == socket.AF_INET else 1)


socket.getaddrinfo = _ipv4_first


async def main() -> None:
    global _telegram_ip

    settings = Settings.from_env()
    client = BackendClient(settings.api_base_url, settings.request_timeout)
    sessions = SessionStore()

    bot: Bot | None = None
    dispatcher: Dispatcher | None = None
    if settings.telegram_enabled:
        if settings.telegram_api_ip:
            _telegram_ip = settings.telegram_api_ip
            log.info("Telegram API: принудительный IPv4 %s", _telegram_ip)
        else:
            _telegram_ip = _find_reachable_telegram_ip()
            if _telegram_ip:
                log.info("Telegram API: используем доступный IPv4 %s", _telegram_ip)
            else:
                log.warning("Telegram API: доступный IPv4 не найден, используем системный DNS")
        bot = Bot(settings.bot_token, default=DefaultBotProperties(parse_mode=ParseMode.HTML))
        dispatcher = Dispatcher()
        dispatcher.include_router(handlers.router)
    else:
        log.warning("BOT_TOKEN не задан: работает только приёмник уведомлений (без Telegram)")

    app = build_app(bot, settings.bot_secret, settings.mailer_url)
    runner = web.AppRunner(app)
    await runner.setup()
    site = web.TCPSite(runner, "0.0.0.0", settings.webhook_port)
    await site.start()
    log.info("HTTP-приёмник уведомлений слушает :%s", settings.webhook_port)

    try:
        if dispatcher and bot:
            try:
                await bot.set_my_commands(
                    [
                        BotCommand(command="start", description="Главное меню"),
                        BotCommand(command="help", description="Справка"),
                        BotCommand(command="logout", description="Выйти из аккаунта"),
                    ]
                )
            except Exception as exc:  # сеть может быть недоступна — бот всё равно должен работать
                log.warning("Не удалось обновить команды бота: %s", exc)
            log.info("Бот запущен, API: %s", settings.api_base_url)
            await dispatcher.start_polling(bot, client=client, sessions=sessions)
        else:
            stop = asyncio.Event()
            loop = asyncio.get_running_loop()
            for sig in (signal.SIGINT, signal.SIGTERM):
                try:
                    loop.add_signal_handler(sig, stop.set)
                except NotImplementedError:  # Windows
                    pass
            await stop.wait()
    finally:
        await runner.cleanup()
        await client.close()
        if bot:
            await bot.session.close()


if __name__ == "__main__":
    try:
        asyncio.run(main())
    except (KeyboardInterrupt, SystemExit):
        log.info("Бот остановлен")
