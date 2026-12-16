"""Тексты сообщений бота. Вынесены отдельно, чтобы их можно было тестировать."""
from __future__ import annotations

import html
from datetime import datetime
from typing import Any
from zoneinfo import ZoneInfo, ZoneInfoNotFoundError

COLOR_EMOJI = {"green": "🟢", "blue": "🔵", "red": "🔴", "gray": "⚪"}


def money(value: Any) -> str:
    if value in (None, ""):
        return "цена по запросу"
    try:
        return f"{int(float(value)):,}".replace(",", " ") + " ₽"
    except (TypeError, ValueError):
        return str(value)


def welcome(name: str = "") -> str:
    hello = f"Здравствуйте, {html.escape(name)}!" if name else "Здравствуйте!"
    return (
        f"<b>{hello}</b>\n"
        "Это бот туроператора «Тут-И-Там».\n\n"
        "Здесь можно посмотреть свою группу и программу тура, написать гиду или менеджеру, "
        "оставить отзыв после поездки."
    )


def tour_timezone(tour: dict[str, Any]) -> ZoneInfo:
    value = str(tour.get("timezone") or "Europe/Samara").strip()
    try:
        return ZoneInfo(value)
    except (ZoneInfoNotFoundError, ValueError):
        return ZoneInfo("Europe/Samara")


def is_foreign(tour: dict[str, Any]) -> bool:
    country = str(tour.get("country") or "").strip().lower()
    if not country:
        return False
    return "россия" not in country and country not in {"russia", "rf"}


def _parse_dt(value: Any) -> datetime | None:
    if not value:
        return None
    try:
        return datetime.fromisoformat(str(value).replace("Z", "+00:00"))
    except ValueError:
        return None


def format_tour_date(value: Any, zone: ZoneInfo) -> str:
    parsed = _parse_dt(value)
    return parsed.astimezone(zone).strftime("%d.%m.%Y") if parsed else "—"


def format_tour_datetime(value: Any, zone: ZoneInfo) -> str:
    parsed = _parse_dt(value)
    return parsed.astimezone(zone).strftime("%d.%m.%Y %H:%M") if parsed else "—"


def tour_card(tour: dict[str, Any], index: int) -> str:
    return (
        f"<b>{index}. {html.escape(str(tour.get('name', 'Тур')))}</b>\n"
        f"Направление: {html.escape(str(tour.get('direction') or 'уточняется'))}\n"
        f"Стоимость: {money(tour.get('price'))}\n"
        f"{html.escape(str(tour.get('description') or ''))}"
    )


def tour_card_detail(tour: dict[str, Any]) -> str:
    """Подробная карточка тура для фото-сообщения (caption ≤ 1024 символов)."""
    zone = tour_timezone(tour)
    country = str(tour.get("country") or "Россия")
    direction = str(tour.get("direction") or "")
    duration = tour.get("durationDays")
    if duration:
        dates = f"Длительность: {duration} дн."
    else:
        dates = (
            f"{format_tour_date(tour.get('startDate'), zone)} — "
            f"{format_tour_date(tour.get('finishDate'), zone)}"
        )
    lines = [
        f"<b>{html.escape(str(tour.get('name') or 'Тур'))}</b>",
        f"🌍 {html.escape(country)}"
        + (f" · {html.escape(direction)}" if direction else ""),
        f"📅 {dates}",
        f"🕒 Время тура: {html.escape(str(tour.get('timezone') or 'Europe/Samara'))}",
        f"💳 {money(tour.get('price'))} за человека",
    ]
    description = str(tour.get("description") or "").strip()
    if description:
        lines.extend(["", html.escape(description)])
    program = tour.get("program") or []
    if program:
        lines.append("\n<b>Программа:</b>")
        for item in program[:5]:
            if item.get("dayOffset") is not None and item.get("localTime"):
                when = f"День {int(item.get('dayOffset')) + 1} · {item.get('localTime')}"
            else:
                when = format_tour_datetime(item.get("datetime"), zone)
            lines.append(
                f"• {html.escape(when)} — {html.escape(str(item.get('name') or 'Мероприятие'))}"
            )
    if tour.get("freeSeats") is not None:
        lines.append(f"\nСвободно мест в ближайших группах: {tour.get('freeSeats')}")
    lines.append("Даты и гида выберите на сайте или у менеджера.")
    text = "\n".join(lines)
    return text[:1024]


def group_card(group: dict[str, Any]) -> str:
    members = group.get("members") or []
    lines = [
        f"<b>Группа «{html.escape(str(group.get('groupName')))}»</b>",
        f"Тур: {html.escape(str(group.get('tourName') or 'не назначен'))}",
        f"Участников: {group.get('participants', len(members))}",
        "",
    ]
    for member in members:
        lines.append(f"• {html.escape(str(member.get('fio')))}")
    return "\n".join(lines)


def tour_card_details(tour: dict[str, Any]) -> str:
    lines = [
        f"<b>{html.escape(str(tour.get('tourName')))}</b>",
        html.escape(str(tour.get("description") or "")),
        "",
        f"Прогресс: {tour.get('progressPercent', 0)}%",
    ]
    next_event = tour.get("nextEvent")
    if next_event:
        lines.append(
            f"Следующее: {html.escape(str(next_event.get('eventName')))} "
            f"({str(next_event.get('eventDate', ''))[:16].replace('T', ' ')})"
        )
    lines.append("")
    for event in tour.get("events") or []:
        emoji = COLOR_EMOJI.get(str(event.get("colorStatus")), "⚪")
        when = str(event.get("eventDate") or "")[:16].replace("T", " ")
        lines.append(f"{emoji} {html.escape(str(event.get('eventName')))} — {when} · {event.get('statusLabel')}")
    return "\n".join(lines)


def registration_success(email: str, password: str) -> str:
    return (
        "<b>Регистрация завершена</b>\n\n"
        f"Логин: <code>{html.escape(email)}</code>\n"
        f"Пароль: <code>{html.escape(password)}</code>\n\n"
        "Пароль показан один раз — сохраните его и смените после входа в веб-кабинет."
    )


def guide_contact(contact: dict[str, Any]) -> str:
    phone = contact.get("guidePhone") or "телефон не указан"
    telegram = contact.get("guideSocialId")
    lines = [
        f"<b>Ваш гид: {html.escape(str(contact.get('guideFio')))}</b>",
        f"Телефон: {html.escape(str(phone))}",
    ]
    if telegram:
        lines.append(f'Telegram: <a href="tg://user?id={html.escape(str(telegram))}">написать</a>')
    return "\n".join(lines)
