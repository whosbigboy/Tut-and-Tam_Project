"""Почтовый сервис «Тут-И-Там».

Минимальный HTTP-сервис без внешних зависимостей:
  POST /send  {"to": "...", "subject": "...", "text": "..."}
  GET  /health

Если SMTP не настроен, письмо не отправляется, а пишется в лог и в outbox-файл —
это позволяет демонстрировать интеграцию в docker-compose без реального ящика.
"""
from __future__ import annotations

import json
import logging
import os
import smtplib
import time
from email.message import EmailMessage
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s [mailer] %(message)s")
log = logging.getLogger("mailer")

SMTP_HOST = (os.getenv("MAIL_HOST") or os.getenv("SMTP_HOST") or "").strip()
SMTP_PORT = int(os.getenv("MAIL_PORT") or os.getenv("SMTP_PORT") or "587")
SMTP_USER = (os.getenv("MAIL_USERNAME") or os.getenv("SMTP_USER") or "").strip()
SMTP_PASSWORD = os.getenv("MAIL_PASSWORD") or os.getenv("SMTP_PASSWORD") or ""
SMTP_FROM = (os.getenv("MAIL_FROM") or os.getenv("SMTP_FROM") or "noreply@tutandtam.ru").strip()
SMTP_TLS = (os.getenv("MAIL_TLS") or os.getenv("SMTP_TLS") or "true").lower() != "false"
# 465 — неявный TLS (SMTP_SSL), 587 — STARTTLS. Порт 465 включает SSL автоматически.
SMTP_SSL = (os.getenv("MAIL_SSL") or os.getenv("SMTP_SSL") or "").strip().lower() in {"1", "true", "yes"} \
    or SMTP_PORT == 465
# Для демо: все письма уходят на один адрес, чтобы не спамить реальных туристов.
MAIL_TO_OVERRIDE = (os.getenv("MAIL_TO_OVERRIDE") or "").strip()
OUTBOX = Path(os.getenv("OUTBOX_PATH", "/data/outbox.log"))
PORT = int(os.getenv("MAILER_PORT", "8025"))
RETRY_ATTEMPTS = max(1, int(os.getenv("MAIL_RETRY_ATTEMPTS", "3")))
RETRY_DELAY = max(0.0, float(os.getenv("MAIL_RETRY_DELAY_SECONDS", "1")))
MODE = (os.getenv("MAIL_MODE") or "").strip().lower()
if not MODE:
    MODE = "smtp" if SMTP_HOST else "dry-run"
if MODE not in {"smtp", "dry-run", "log"}:
    log.warning("Неизвестный MAIL_MODE=%r, используется dry-run", MODE)
    MODE = "dry-run"
if MODE == "smtp" and not SMTP_HOST:
    log.warning("MAIL_MODE=smtp, но MAIL_HOST/SMTP_HOST не задан — письма не будут уходить в SMTP")
if MODE in {"dry-run", "log"} and SMTP_HOST:
    log.warning("SMTP настроен, но MAIL_MODE=%s — реальная отправка отключена", MODE)


def mask_email(value: str) -> str:
    """Маскирует адрес для логов: не пишем получателей целиком."""
    if not value or "@" not in value:
        return "***"
    local, domain = value.split("@", 1)
    return (local[:1] or "*") + "***@" + domain


def _log_configuration() -> None:
    log.info(
        "Конфигурация: mode=%s host=%s port=%s ssl=%s starttls=%s user_present=%s from=%s override_present=%s retry=%s",
        MODE, SMTP_HOST or "не задан", SMTP_PORT, SMTP_SSL, SMTP_TLS,
        bool(SMTP_USER), SMTP_FROM, bool(MAIL_TO_OVERRIDE), RETRY_ATTEMPTS,
    )


def deliver(to: str, subject: str, text: str) -> str:
    recipient = MAIL_TO_OVERRIDE or to
    if not recipient:
        raise ValueError("recipient is empty")

    if MODE == "log":
        log.info("Письмо (режим log): to=%s subject=%s bytes=%d", mask_email(recipient), subject, len(text.encode()))
        return "log"

    if MODE == "dry-run" or not SMTP_HOST:
        record = {"to": recipient, "subject": subject, "text": text, "transport": "dry-run"}
        # Полный текст хранится только в локальном outbox; в лог пишем маску адреса.
        log.info("Письмо в outbox (dry-run): to=%s subject=%s", mask_email(recipient), subject)
        try:
            OUTBOX.parent.mkdir(parents=True, exist_ok=True)
            with OUTBOX.open("a", encoding="utf-8") as handle:
                handle.write(json.dumps(record, ensure_ascii=False) + "\n")
        except OSError as error:
            log.warning("Не удалось записать outbox: %s", type(error).__name__)
        return "dry-run"

    message = EmailMessage()
    message["From"] = SMTP_FROM
    message["To"] = recipient
    message["Subject"] = subject
    message.set_content(text)

    last_error: Exception | None = None
    for attempt in range(1, RETRY_ATTEMPTS + 1):
        try:
            if SMTP_SSL:
                smtp = smtplib.SMTP_SSL(SMTP_HOST, SMTP_PORT, timeout=15)
            else:
                smtp = smtplib.SMTP(SMTP_HOST, SMTP_PORT, timeout=15)
            with smtp:
                if SMTP_TLS and not SMTP_SSL:
                    smtp.starttls()
                    log.info("SMTP: STARTTLS установлен (host=%s, port=%s)", SMTP_HOST, SMTP_PORT)
                if SMTP_USER:
                    smtp.login(SMTP_USER, SMTP_PASSWORD)
                    log.info("SMTP: аутентификация выполнена")
                accepted = smtp.send_message(message)
                log.info(
                    "SMTP: письмо принято сервером, to=%s, subject=%s, recipients=%d, attempt=%d/%d",
                    mask_email(recipient), subject, len(accepted or {}), attempt, RETRY_ATTEMPTS,
                )
            return "smtp"
        except Exception as error:  # noqa: BLE001 — логируем причину и пробуем ещё раз
            last_error = error
            log.warning(
                "SMTP: ошибка отправки, to=%s, attempt=%d/%d, error=%s: %s",
                mask_email(recipient), attempt, RETRY_ATTEMPTS, type(error).__name__, str(error)[:300],
            )
            if attempt < RETRY_ATTEMPTS:
                time.sleep(RETRY_DELAY)
    raise RuntimeError(f"SMTP delivery failed after {RETRY_ATTEMPTS} attempts: {type(last_error).__name__}")


class Handler(BaseHTTPRequestHandler):
    server_version = "TutAndTamMailer/1.0"

    def _json(self, status: int, payload: dict) -> None:
        body = json.dumps(payload, ensure_ascii=False).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self) -> None:  # noqa: N802 — API http.server
        if self.path.startswith("/health"):
            self._json(200, {
                "status": "ok",
                "mode": MODE,
                "smtp": bool(SMTP_HOST),
                "smtp_configured": bool(SMTP_HOST),
                "tls": bool(SMTP_SSL or SMTP_TLS),
                "auth": bool(SMTP_USER),
                "from": SMTP_FROM,
                "retry_attempts": RETRY_ATTEMPTS,
            })
        else:
            self._json(404, {"error": "not found"})

    def do_POST(self) -> None:  # noqa: N802 — API http.server
        if self.path.startswith("/send-bulk"):
            self._handle_bulk()
            return
        if not self.path.startswith("/send"):
            self._json(404, {"error": "not found"})
            return
        try:
            length = int(self.headers.get("Content-Length", "0"))
            payload = json.loads(self.rfile.read(length) or b"{}")
            to = str(payload.get("to") or MAIL_TO_OVERRIDE or "")
            subject = str(payload.get("subject") or "Уведомление «Тут-И-Там»")
            text = str(payload.get("text") or "")
            log.info("HTTP /send: запрос принят, to=%s, subject=%s", mask_email(MAIL_TO_OVERRIDE or to), subject)
            transport = deliver(to, subject, text)
            log.info("HTTP /send: письмо обработано, to=%s, transport=%s",
                     mask_email(MAIL_TO_OVERRIDE or to), transport)
            self._json(200, {"status": "sent", "transport": transport})
        except ValueError as error:
            self._json(400, {"error": str(error)})
        except Exception as error:  # noqa: BLE001 — сервис не должен падать из-за письма
            log.error("HTTP /send: ошибка отправки, error=%s: %s", type(error).__name__, str(error)[:300])
            self._json(502, {"error": str(error)[:300]})

    def _handle_bulk(self) -> None:
        """Рассылка одного уведомления нескольким получателям (напоминания группам)."""
        try:
            length = int(self.headers.get("Content-Length", "0"))
            payload = json.loads(self.rfile.read(length) or b"{}")
            recipients = [str(item).strip() for item in (payload.get("recipients") or []) if str(item).strip()]
            if not recipients and not MAIL_TO_OVERRIDE:
                raise ValueError("recipients is empty")
            subject = str(payload.get("subject") or "Уведомление «Тут-И-Там»")
            text = str(payload.get("text") or "")
            log.info("HTTP /send-bulk: запрос принят, получателей=%d, subject=%s", len(recipients), subject)

            sent = 0
            transports: set[str] = set()
            failed_count = 0
            for recipient in recipients:
                try:
                    transports.add(deliver(recipient, subject, text))
                    sent += 1
                except Exception as error:  # noqa: BLE001 — одно письмо не должно ронять пачку
                    failed_count += 1
                    log.warning("Не удалось отправить письмо, to=%s, error=%s: %s",
                                mask_email(recipient), type(error).__name__, str(error)[:300])
            log.info("HTTP /send-bulk: обработано %d/%d писем, transport=%s",
                     sent, len(recipients), ",".join(sorted(transports)) or "none")
            self._json(200, {
                "status": "sent",
                "count": sent,
                "failed_count": failed_count,
                "transport": sorted(transports),
            })
        except ValueError as error:
            self._json(400, {"error": str(error)})
        except Exception as error:  # noqa: BLE001
            log.exception("Ошибка пакетной отправки")
            self._json(502, {"error": str(error)})

    def log_message(self, format: str, *args) -> None:  # тише в логах
        log.debug(format, *args)


if __name__ == "__main__":
    _log_configuration()
    log.info("Почтовый сервис слушает :%s", PORT)
    ThreadingHTTPServer(("0.0.0.0", PORT), Handler).serve_forever()
