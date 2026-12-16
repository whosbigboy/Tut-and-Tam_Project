"""Хендлеры бота: авторизация, меню туриста и гида, поддержка, отзывы, рассылка."""
from __future__ import annotations

import logging
import re

from aiogram import F, Router
from aiogram.filters import Command, CommandStart
from aiogram.fsm.context import FSMContext
from aiogram.fsm.state import State, StatesGroup
from aiogram.types import CallbackQuery, Message

from . import texts
from .api_client import BackendClient, BackendError
from .keyboards import (
    back_to_menu,
    guide_menu,
    role_menu,
    start_menu,
    tour_categories_menu,
    tour_detail_menu,
    tourist_menu,
    tours_menu,
)
from .session import Session, SessionStore

log = logging.getLogger(__name__)
router = Router()


class Auth(StatesGroup):
    contract = State()
    guide_email = State()
    guide_password = State()


class Support(StatesGroup):
    message = State()


class Feedback(StatesGroup):
    rating = State()
    text = State()


class Broadcast(StatesGroup):
    message = State()


class Registration(StatesGroup):
    fio = State()
    email = State()


EMAIL_RE = re.compile(r"^[^@\s]+@[^@\s]+\.[^@\s]{2,}$")


def menu_for(role: str):
    return guide_menu() if role == "GUIDE" else tourist_menu()


# ---------------- старт ----------------

@router.message(CommandStart())
async def start(message: Message, state: FSMContext, sessions: SessionStore, client: BackendClient) -> None:
    await state.clear()
    session = sessions.get(message.chat.id)
    username = message.from_user.username if message.from_user else None

    # Первый контакт: сообщаем серверу chat id и username. Сервер сопоставит username
    # с покупателем и вернёт ожидающие уведомления (номер договора).
    pending: list[dict] = []
    try:
        linked = await client.telegram_start(message.chat.id, username)
        pending = list(linked.get("pending") or [])
    except BackendError as error:
        log.warning("Не удалось выполнить telegram start: %s", error.message)

    sent_ids: list[str] = []
    for item in pending:
        notification_id = str(item.get("id") or "")
        text = str(item.get("text") or "")
        if not text:
            continue
        await message.answer(text)
        if notification_id:
            sent_ids.append(notification_id)
    if sent_ids:
        try:
            await client.telegram_delivered(message.chat.id, sent_ids)
        except BackendError as error:
            log.warning("Не удалось отметить уведомления доставленными: %s", error.message)

    text = texts.welcome(message.from_user.full_name if message.from_user else "")
    if session:
        text += f"\n\nВы вошли как <b>{session.fio}</b>."
        await message.answer(text, reply_markup=menu_for(session.role))
    else:
        if not username:
            text += (
                "\n\nВ Telegram у вас не задан username. Укажите его в настройках Telegram "
                "(Настройки → Username) и отправьте /start снова — бот пришлёт номер договора. "
                "Также можно войти по номеру договора."
            )
        await message.answer(text, reply_markup=start_menu())


@router.message(Command("help"))
async def help_command(message: Message) -> None:
    await message.answer(
        "Доступные команды:\n"
        "/start — главное меню\n"
        "/logout — выйти из аккаунта\n\n"
        "Если тур уже начался, откройте «Мой тур» — там программа и статусы мероприятий."
    )


async def _revoke_and_clear(chat_id: int, sessions: SessionStore, client: BackendClient) -> None:
    """Перед очисткой локальной сессии отзывает JWT на сервере."""
    session = sessions.get(chat_id)
    if session and session.token:
        try:
            await client.logout(session.token)
        except BackendError:
            log.warning("Не удалось отозвать токен при выходе из сессии")
    sessions.clear(chat_id)


@router.message(Command("logout"))
async def logout_command(message: Message, sessions: SessionStore, client: BackendClient,
                         state: FSMContext) -> None:
    await _revoke_and_clear(message.chat.id, sessions, client)
    await state.clear()
    await message.answer("Вы вышли из аккаунта.", reply_markup=start_menu())


@router.callback_query(F.data == "start")
async def back_to_start(callback: CallbackQuery, state: FSMContext, sessions: SessionStore) -> None:
    await callback.answer()
    await state.clear()
    session = sessions.get(callback.message.chat.id)
    if session and callback.message:
        await callback.message.edit_text(
            texts.welcome(session.fio) + f"\n\nВы вошли как <b>{session.fio}</b>.",
            reply_markup=menu_for(session.role),
        )
    elif callback.message:
        await callback.message.edit_text(texts.welcome(), reply_markup=start_menu())


# ---------------- регистрация менеджера ----------------

@router.callback_query(F.data == "register")
async def register_start(callback: CallbackQuery, state: FSMContext) -> None:
    await callback.answer()
    await state.clear()
    await state.set_state(Registration.fio)
    await callback.message.edit_text(
        "Регистрация менеджера.\n\nВведите ФИО (до 100 символов).",
        reply_markup=back_to_menu(),
    )


@router.message(Registration.fio)
async def register_fio(message: Message, state: FSMContext) -> None:
    fio = (message.text or "").strip()
    if not fio or len(fio) > 100:
        await message.answer("ФИО не должно быть пустым и длиннее 100 символов. Введите ещё раз.")
        return
    await state.update_data(fio=fio)
    await state.set_state(Registration.email)
    await message.answer("Введите email для входа в веб-кабинет.")


@router.message(Registration.email)
async def register_email(message: Message, state: FSMContext, client: BackendClient) -> None:
    email = (message.text or "").strip().lower()
    if len(email) > 100 or not EMAIL_RE.match(email):
        await message.answer("Похоже, это не почта. Пришлите адрес вида name@example.ru.")
        return
    data = await state.get_data()
    fio = str(data.get("fio") or "").strip()
    if not fio:
        await state.set_state(Registration.fio)
        await message.answer("Введите ФИО (до 100 символов).")
        return
    try:
        result = await client.register_manager(fio, email)
    except BackendError as error:
        await message.answer(error.message)
        return
    password = result.get("password") if isinstance(result, dict) else None
    if not result.get("success") or not password:
        await message.answer("Не удалось завершить регистрацию. Попробуйте позже.")
        return
    await state.clear()
    # Пароль отправляется один раз и не сохраняется ботом.
    await message.answer(texts.registration_success(email, str(password)), reply_markup=start_menu())


# ---------------- туры без авторизации ----------------

async def _show_tours_text(callback: CallbackQuery, text: str, markup) -> None:
    """Показать текстовое меню: у фото-сообщения edit_text невозможен, его заменяем новым."""
    message = callback.message
    if getattr(message, "photo", None):
        try:
            await message.delete()
        except Exception:  # noqa: BLE001
            pass
        await message.answer(text, reply_markup=markup)
        return
    try:
        await message.edit_text(text, reply_markup=markup)
    except Exception:  # noqa: BLE001 — например, сообщение уже нельзя редактировать
        await message.answer(text, reply_markup=markup)


@router.callback_query(F.data == "tours")
async def public_tours(callback: CallbackQuery, client: BackendClient) -> None:
    await callback.answer()
    try:
        tours = await client.public_tours()
    except BackendError as error:
        await callback.message.answer(f"Не удалось получить туры: {error.message}")
        return
    if not tours:
        await callback.message.answer("Сейчас нет активных туров. Загляните позже.")
        return
    await _show_tours_text(callback, "Выберите направление:", tour_categories_menu())


@router.callback_query(F.data.startswith("tours:"))
async def public_tours_category(callback: CallbackQuery, client: BackendClient) -> None:
    await callback.answer()
    category = callback.data.split(":", 1)[1] if callback.data else "ru"
    try:
        tours = await client.public_tours()
    except BackendError as error:
        await callback.message.answer(f"Не удалось получить туры: {error.message}")
        return
    if category == "abroad":
        filtered = [tour for tour in tours if texts.is_foreign(tour)]
        title = "Туры за рубежом"
    else:
        category = "ru"
        filtered = [tour for tour in tours if not texts.is_foreign(tour)]
        title = "Туры по России"
    if not filtered:
        await _show_tours_text(
            callback,
            f"{title}: пока нет доступных туров.",
            tour_categories_menu(),
        )
        return
    await _show_tours_text(callback, f"{title} — выберите тур:", tours_menu(filtered, category))


@router.callback_query(F.data.startswith("tour:"))
async def public_tour_detail(callback: CallbackQuery, client: BackendClient) -> None:
    await callback.answer()
    tour_id = callback.data.split(":", 1)[1] if callback.data else ""
    try:
        tours = await client.public_tours()
    except BackendError as error:
        await callback.message.answer(f"Не удалось получить тур: {error.message}")
        return
    tour = next((item for item in tours if str(item.get("id")) == tour_id), None)
    if tour is None:
        await callback.message.answer(
            "Тур не найден или больше недоступен.",
            reply_markup=tour_categories_menu(),
        )
        return
    category = "abroad" if texts.is_foreign(tour) else "ru"
    caption = texts.tour_card_detail(tour)
    keyboard = tour_detail_menu(category)
    image = tour.get("imageUrl")
    if image:
        try:
            await callback.message.answer_photo(
                photo=str(image),
                caption=caption,
                reply_markup=keyboard,
            )
            return
        except Exception as error:  # noqa: BLE001 — если Telegram не смог скачать фото, шлём текст
            log.warning("Не удалось отправить фото тура: %s", type(error).__name__)
    await callback.message.answer(caption, reply_markup=keyboard, disable_web_page_preview=False)


# ---------------- авторизация ----------------

@router.callback_query(F.data == "auth")
async def auth(callback: CallbackQuery, state: FSMContext) -> None:
    await callback.answer()
    await state.clear()
    await callback.message.edit_text("Кто вы в поездке?", reply_markup=role_menu())


@router.callback_query(F.data == "auth:tourist")
async def auth_tourist(callback: CallbackQuery, state: FSMContext) -> None:
    await callback.answer()
    await state.set_state(Auth.contract)
    await state.update_data(contract=None)
    await callback.message.edit_text(
        "Пришлите номер договора, например <code>TT-2026-ABC234</code>."
    )


@router.callback_query(F.data == "auth:guide")
async def auth_guide(callback: CallbackQuery, state: FSMContext) -> None:
    await callback.answer()
    await state.set_state(Auth.guide_email)
    await callback.message.edit_text("Пришлите вашу рабочую почту.")


@router.message(Auth.contract)
async def contract_number(
    message: Message, state: FSMContext, client: BackendClient, sessions: SessionStore
) -> None:
    contract = (message.text or "").strip()
    if len(contract) < 3:
        await message.answer("Номер договора слишком короткий. Попробуйте ещё раз.")
        return
    user = message.from_user
    tg_id = user.id if user else None
    username = user.username if user else None
    if not username:
        await message.answer(
            "В Telegram у вас не задан username. Укажите его в настройках Telegram "
            "(Настройки → Username) и пришлите номер договора снова — бот привяжет вас автоматически."
        )
        return
    try:
        result = await client.contract_check(contract, tg_id, username)
    except BackendError as error:
        await message.answer(f"Ошибка проверки договора: {error.message}")
        return
    if not result.get("found") or not result.get("members"):
        await message.answer(
            "Такого договора не нашлось. Проверьте номер и пришлите снова "
            "(например, TT-2026-ABC234).",
        )
        return
    tourist_id = result.get("matchedTouristId")
    if not tourist_id:
        await message.answer(
            f"В договоре не найден турист с Telegram username @{username}. "
            "Проверьте, что username в заявке совпадает с вашим текущим username в Telegram, "
            "и пришлите номер договора снова."
        )
        return
    try:
        result_login = await client.tourist_login(contract, str(tourist_id))
    except BackendError as error:
        await message.answer(f"Не удалось войти: {error.message}")
        return
    if not result_login.get("authenticated") or not result_login.get("token"):
        await message.answer("Не удалось войти по этому договору.")
        return

    session = Session(
        result_login["token"],
        result_login.get("role", "TOURIST"),
        result_login.get("userId", ""),
        result_login.get("fio", ""),
    )
    sessions.set(message.chat.id, session)
    await state.clear()
    try:
        await client.link_telegram(session.token, message.chat.id)
    except BackendError as error:
        log.warning("Не удалось привязать chat id: %s", error.message)

    await message.answer(
        f"Готово! Вы вошли как <b>{session.fio}</b>. Вот что можно сделать:",
        reply_markup=tourist_menu(),
    )


@router.message(Auth.guide_email)
async def guide_email(message: Message, state: FSMContext) -> None:
    email = (message.text or "").strip()
    if "@" not in email:
        await message.answer("Похоже, это не почта. Пришлите адрес вида name@example.ru.")
        return
    await state.update_data(email=email)
    await state.set_state(Auth.guide_password)
    await message.answer("Теперь пришлите пароль. Сообщение с паролем лучше удалить после входа.")


@router.message(Auth.guide_password)
async def guide_password(message: Message, state: FSMContext, client: BackendClient, sessions: SessionStore) -> None:
    data = await state.get_data()
    email = data.get("email", "")
    password = (message.text or "").strip()
    if not password:
        await message.answer("Пароль пустой. Пришлите пароль ещё раз.")
        return
    try:
        result = await client.guide_login(email, password)
    except BackendError as error:
        await message.answer(f"Не удалось войти: {error.message}")
        return
    if not result.get("authenticated") or not result.get("token"):
        await message.answer("Такого гида нет или пароль неверный. Попробуйте снова: /start → Авторизация.")
        await state.clear()
        return

    session = Session(result["token"], "GUIDE", result.get("userId", ""), result.get("fio", ""))
    sessions.set(message.chat.id, session)
    await state.clear()
    try:
        await message.delete()
    except Exception:  # noqa: BLE001 — удаление не критично
        pass
    try:
        await client.link_social_guide(session.token, message.chat.id)
    except BackendError as error:
        log.warning("Не удалось привязать chat id гида: %s", error.message)

    await message.answer(
        f"Здравствуйте, <b>{session.fio}</b>! Вы вошли как гид.",
        reply_markup=guide_menu(),
    )


# ---------------- меню ----------------

@router.callback_query(F.data == "menu")
async def menu(callback: CallbackQuery, sessions: SessionStore) -> None:
    await callback.answer()
    session = sessions.get(callback.message.chat.id)
    if not session:
        await callback.message.edit_text(texts.welcome(), reply_markup=start_menu())
        return
    await callback.message.edit_text(
        f"<b>{session.fio}</b>\nВыберите раздел:",
        reply_markup=menu_for(session.role),
    )


@router.callback_query(F.data == "m:logout")
async def logout(callback: CallbackQuery, sessions: SessionStore, client: BackendClient,
                 state: FSMContext) -> None:
    await callback.answer()
    await _revoke_and_clear(callback.message.chat.id, sessions, client)
    await state.clear()
    await callback.message.edit_text("Вы вышли из аккаунта.\n\n" + texts.welcome(), reply_markup=start_menu())


@router.callback_query(F.data == "m:group")
async def my_group(callback: CallbackQuery, sessions: SessionStore, client: BackendClient) -> None:
    await callback.answer()
    session = sessions.get(callback.message.chat.id)
    if not session:
        await callback.message.answer("Сначала войдите: /start → Авторизация.")
        return
    try:
        group = await client.guide_group(session.token) if session.role == "GUIDE" else await client.my_group(session.token)
    except BackendError as error:
        await callback.message.answer(f"Не удалось загрузить группу: {error.message}", reply_markup=back_to_menu())
        return
    await callback.message.answer(texts.group_card(group), reply_markup=back_to_menu())


@router.callback_query(F.data == "m:tour")
async def my_tour(callback: CallbackQuery, sessions: SessionStore, client: BackendClient) -> None:
    await callback.answer()
    session = sessions.get(callback.message.chat.id)
    if not session:
        await callback.message.answer("Сначала войдите: /start → Авторизация.")
        return
    try:
        tour = await client.guide_tour(session.token) if session.role == "GUIDE" else await client.my_tour(session.token)
    except BackendError as error:
        await callback.message.answer(f"Не удалось загрузить тур: {error.message}", reply_markup=back_to_menu())
        return
    await callback.message.answer(texts.tour_card_details(tour), reply_markup=back_to_menu())


@router.callback_query(F.data == "m:guide")
async def guide_contact(callback: CallbackQuery, sessions: SessionStore, client: BackendClient) -> None:
    await callback.answer()
    session = sessions.get(callback.message.chat.id)
    if not session:
        await callback.message.answer("Сначала войдите: /start → Авторизация.")
        return
    try:
        contact = await client.guide_contact(session.token)
    except BackendError as error:
        await callback.message.answer(f"Гид недоступен: {error.message}", reply_markup=back_to_menu())
        return
    await callback.message.answer(texts.guide_contact(contact), reply_markup=back_to_menu())


@router.callback_query(F.data == "m:support")
async def support_start(callback: CallbackQuery, state: FSMContext, sessions: SessionStore) -> None:
    await callback.answer()
    if not sessions.get(callback.message.chat.id):
        await callback.message.answer("Сначала войдите: /start → Авторизация.")
        return
    await state.set_state(Support.message)
    await callback.message.answer(
        "Опишите проблему одним сообщением — передадим менеджеру поддержки."
    )


@router.message(Support.message)
async def support_message(message: Message, state: FSMContext, client: BackendClient, sessions: SessionStore) -> None:
    session = sessions.get(message.chat.id)
    if not session:
        await state.clear()
        await message.answer("Сессия истекла, войдите заново: /start → Авторизация.")
        return
    text = (message.text or "").strip()
    if len(text) < 3:
        await message.answer("Слишком коротко. Опишите проблему подробнее.")
        return
    try:
        await client.send_support(session.token, text)
    except BackendError as error:
        await message.answer(f"Не удалось отправить: {error.message}", reply_markup=back_to_menu())
        return
    await state.clear()
    await message.answer(
        "Передал ваше обращение менеджеру — он свяжется с вами. Спасибо!",
        reply_markup=menu_for(session.role),
    )


@router.callback_query(F.data == "m:feedback")
async def feedback_start(callback: CallbackQuery, state: FSMContext, sessions: SessionStore, client: BackendClient) -> None:
    await callback.answer()
    session = sessions.get(callback.message.chat.id)
    if not session:
        await callback.message.answer("Сначала войдите: /start → Авторизация.")
        return
    try:
        tour = await client.my_tour(session.token)
    except BackendError as error:
        await callback.message.answer(f"Не удалось загрузить тур: {error.message}", reply_markup=back_to_menu())
        return
    await state.update_data(tour_id=tour.get("tourId"), tour_name=tour.get("tourName"))
    await state.set_state(Feedback.rating)
    await callback.message.answer(
        f"Оцените тур «{tour.get('tourName')}» от 1 до 5.\n"
        "Отзыв можно оставить только после завершения поездки."
    )


@router.message(Feedback.rating)
async def feedback_rating(message: Message, state: FSMContext) -> None:
    raw = (message.text or "").strip()
    if not raw.isdigit() or not 1 <= int(raw) <= 5:
        await message.answer("Оценка должна быть числом от 1 до 5. Напишите, например, 4.")
        return
    await state.update_data(rating=int(raw))
    await state.set_state(Feedback.text)
    await message.answer("Спасибо! Теперь напишите пару слов о поездке.")


@router.message(Feedback.text)
async def feedback_text(message: Message, state: FSMContext, client: BackendClient, sessions: SessionStore) -> None:
    session = sessions.get(message.chat.id)
    data = await state.get_data()
    text = (message.text or "").strip()
    if not session:
        await state.clear()
        await message.answer("Сессия истекла, войдите заново: /start → Авторизация.")
        return
    if len(text) < 2:
        await message.answer("Напишите хотя бы несколько слов.")
        return
    try:
        await client.send_feedback(session.token, str(data.get("tour_id")), int(data.get("rating", 5)), text[:255])
    except BackendError as error:
        await message.answer(f"Не удалось сохранить отзыв: {error.message}", reply_markup=back_to_menu())
        await state.clear()
        return
    await state.clear()
    await message.answer("Отзыв сохранён, спасибо! Он поможет нам сделать туры лучше.", reply_markup=menu_for(session.role))


@router.callback_query(F.data == "m:broadcast")
async def broadcast_start(callback: CallbackQuery, state: FSMContext, sessions: SessionStore) -> None:
    await callback.answer()
    session = sessions.get(callback.message.chat.id)
    if not session or session.role != "GUIDE":
        await callback.message.answer("Рассылка доступна только гиду.")
        return
    await state.set_state(Broadcast.message)
    await callback.message.answer("Напишите сообщение для всей группы — отправлю после вашего подтверждения.")


@router.message(Broadcast.message)
async def broadcast_message(message: Message, state: FSMContext, client: BackendClient, sessions: SessionStore) -> None:
    session = sessions.get(message.chat.id)
    if not session:
        await state.clear()
        await message.answer("Сессия истекла, войдите заново: /start → Авторизация.")
        return
    text = (message.text or "").strip()
    if len(text) < 2:
        await message.answer("Сообщение пустое. Напишите текст рассылки.")
        return
    try:
        result = await client.broadcast(session.token, text)
    except BackendError as error:
        await message.answer(f"Рассылка не отправлена: {error.message}", reply_markup=back_to_menu())
        await state.clear()
        return
    await state.clear()
    await message.answer(
        f"Отправлено {result.get('recipients', 0)} участникам группы.",
        reply_markup=guide_menu(),
    )


@router.message()
async def fallback(message: Message, sessions: SessionStore) -> None:
    session = sessions.get(message.chat.id)
    if session:
        await message.answer("Не понял. Воспользуйтесь меню ниже.", reply_markup=menu_for(session.role))
    else:
        await message.answer("Не понял. Начните с /start.", reply_markup=start_menu())
