"""Клавиатуры бота."""
from __future__ import annotations

from aiogram.types import InlineKeyboardButton, InlineKeyboardMarkup
from aiogram.utils.keyboard import InlineKeyboardBuilder


def start_menu() -> InlineKeyboardMarkup:
    builder = InlineKeyboardBuilder()
    builder.button(text="🔑 Авторизация", callback_data="auth")
    builder.button(text="🗺 Посмотреть туры", callback_data="tours")
    builder.button(text="🧑‍💼 Хочу стать менеджером", callback_data="register")
    builder.adjust(1)
    return builder.as_markup()


def role_menu() -> InlineKeyboardMarkup:
    builder = InlineKeyboardBuilder()
    builder.button(text="Я турист", callback_data="auth:tourist")
    builder.button(text="Я гид", callback_data="auth:guide")
    builder.button(text="← Назад", callback_data="start")
    builder.adjust(1)
    return builder.as_markup()


def tourist_menu() -> InlineKeyboardMarkup:
    builder = InlineKeyboardBuilder()
    builder.button(text="👥 Моя группа", callback_data="m:group")
    builder.button(text="🧭 Мой тур", callback_data="m:tour")
    builder.button(text="📞 Связь с гидом", callback_data="m:guide")
    builder.button(text="🆘 Связь с менеджером", callback_data="m:support")
    builder.button(text="⭐ Обратная связь", callback_data="m:feedback")
    builder.button(text="🚪 Выйти", callback_data="m:logout")
    builder.adjust(2, 2, 1, 1)
    return builder.as_markup()


def guide_menu() -> InlineKeyboardMarkup:
    builder = InlineKeyboardBuilder()
    builder.button(text="👥 Моя группа", callback_data="m:group")
    builder.button(text="🧭 Мой тур", callback_data="m:tour")
    builder.button(text="📣 Массовая рассылка", callback_data="m:broadcast")
    builder.button(text="🚪 Выйти", callback_data="m:logout")
    builder.adjust(2, 1, 1)
    return builder.as_markup()


def back_to_menu() -> InlineKeyboardMarkup:
    return InlineKeyboardMarkup(inline_keyboard=[[InlineKeyboardButton(text="← В меню", callback_data="menu")]])


def tour_categories_menu() -> InlineKeyboardMarkup:
    builder = InlineKeyboardBuilder()
    builder.button(text="🇷🇺 Россия", callback_data="tours:ru")
    builder.button(text="🌍 Зарубежье", callback_data="tours:abroad")
    builder.button(text="← Назад", callback_data="start")
    builder.adjust(1)
    return builder.as_markup()


def tours_menu(tours: list[dict], category: str) -> InlineKeyboardMarkup:
    builder = InlineKeyboardBuilder()
    for tour in tours:
        title = str(tour.get("name") or "Тур").strip()
        if len(title) > 48:
            title = title[:47] + "…"
        builder.button(text=title, callback_data=f"tour:{tour.get('id')}")
    builder.button(text="← К направлениям", callback_data="tours")
    builder.adjust(1)
    return builder.as_markup()


def tour_detail_menu(category: str) -> InlineKeyboardMarkup:
    builder = InlineKeyboardBuilder()
    builder.button(text="← К списку туров", callback_data=f"tours:{category}")
    builder.button(text="← К направлениям", callback_data="tours")
    builder.adjust(1)
    return builder.as_markup()
