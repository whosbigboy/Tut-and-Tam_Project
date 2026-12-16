from app import handlers, texts
from app.keyboards import start_menu
import asyncio


def test_start_menu_contains_manager_registration_button():
    keyboard = start_menu()
    labels = [button.text for row in keyboard.inline_keyboard for button in row]
    assert "🔑 Авторизация" in labels
    assert "🗺 Посмотреть туры" in labels
    assert "🧑‍💼 Хочу стать менеджером" in labels


def test_registration_email_regex():
    assert handlers.EMAIL_RE.match("manager@example.com")
    assert handlers.EMAIL_RE.match("a.b+tag@sub.example.ru")
    assert not handlers.EMAIL_RE.match("manager@example")
    assert not handlers.EMAIL_RE.match("manager example.com")
    assert not handlers.EMAIL_RE.match("manager@example .com")


class _Message:
    def __init__(self):
        self.edits = []
        self.answers = []
        self.photos = []

    async def edit_text(self, text, **kwargs):
        self.edits.append((text, kwargs))

    async def answer(self, text, **kwargs):
        self.answers.append((text, kwargs))

    async def answer_photo(self, **kwargs):
        self.photos.append(kwargs)


class _Callback:
    def __init__(self, data):
        self.data = data
        self.message = _Message()

    async def answer(self):
        return None


class _Client:
    def __init__(self, tours):
        self._tours = tours

    async def public_tours(self):
        return self._tours


TOURS = [
    {
        "id": "ru-1", "name": "Байкал", "country": "Россия", "direction": "Байкал",
        "timezone": "Asia/Irkutsk", "startDate": "2026-12-16T10:00:00Z",
        "finishDate": "2026-12-21T10:00:00Z", "price": 69000, "description": "Лёд",
        "imageUrl": "https://example.com/baikal.jpg", "program": [],
    },
    {
        "id": "fr-1", "name": "Париж", "country": "Франция", "direction": "Франция",
        "timezone": "Europe/Paris", "startDate": "2026-12-16T10:00:00Z",
        "finishDate": "2026-12-22T10:00:00Z", "price": 139000, "description": "Лувр",
        "imageUrl": "https://example.com/paris.jpg", "program": [],
    },
]


def _buttons(markup):
    return [button.text for row in markup.inline_keyboard for button in row]


def test_tours_flow_categories_then_names_then_photo():
    async def run():
        callback = _Callback("tours")
        client = _Client(TOURS)
        await handlers.public_tours(callback, client)
        assert "Выберите направление" in callback.message.edits[0][0]
        assert "🇷🇺 Россия" in _buttons(callback.message.edits[0][1]["reply_markup"])

        abroad = _Callback("tours:abroad")
        await handlers.public_tours_category(abroad, client)
        markup = abroad.message.edits[0][1]["reply_markup"]
        names = _buttons(markup)
        assert "Париж" in names and "Байкал" not in names
        assert [b.callback_data for row in markup.inline_keyboard for b in row if b.text == "Париж"] == ["tour:fr-1"]

        detail = _Callback("tour:fr-1")
        await handlers.public_tour_detail(detail, client)
        assert len(detail.message.photos) == 1
        assert detail.message.photos[0]["photo"] == "https://example.com/paris.jpg"
        assert "Париж" in detail.message.photos[0]["caption"]
        assert "Europe/Paris" in detail.message.photos[0]["caption"]
        assert texts.is_foreign(TOURS[1])

    asyncio.run(run())


def test_back_from_photo_card_replaces_photo_with_tour_list():
    class PhotoMessage(_Message):
        photo = ("photo",)

        def __init__(self):
            super().__init__()
            self.deleted = False

        async def delete(self):
            self.deleted = True

    async def run():
        callback = _Callback("tours:ru")
        callback.message = PhotoMessage()
        await handlers.public_tours_category(callback, _Client(TOURS))  # type: ignore[arg-type]
        assert callback.message.deleted is True
        assert callback.message.edits == []
        assert len(callback.message.answers) == 1
        assert "Байкал" in _buttons(callback.message.answers[0][1]["reply_markup"])

    asyncio.run(run())


def test_tour_detail_falls_back_to_text_when_photo_fails():
    class BrokenMessage(_Message):
        async def answer_photo(self, **kwargs):
            raise RuntimeError("telegram cannot fetch photo")

    async def run():
        callback = _Callback("tour:ru-1")
        callback.message = BrokenMessage()
        await handlers.public_tour_detail(callback, _Client(TOURS))
        assert len(callback.message.answers) == 1
        assert "Байкал" in callback.message.answers[0][0]

    asyncio.run(run())


class _User:
    def __init__(self, uid, username):
        self.id = uid
        self.username = username


class _TextMessage:
    def __init__(self, text, user):
        self.text = text
        self.from_user = user
        self.chat = type("Chat", (), {"id": 777})()
        self.answers = []

    async def answer(self, text, **kwargs):
        self.answers.append((text, kwargs))


class _State:
    def __init__(self):
        self.cleared = False

    async def clear(self):
        self.cleared = True


class _AuthClient:
    def __init__(self, check, login):
        self.check = check
        self.login = login
        self.calls = []

    async def contract_check(self, contract, tg_id=None, username=None):
        self.calls.append(("check", contract, tg_id, username))
        return self.check

    async def tourist_login(self, contract, tourist_id):
        self.calls.append(("login", contract, tourist_id))
        return self.login

    async def link_telegram(self, token, chat_id):
        self.calls.append(("link", token, chat_id))


def test_contract_number_logs_in_matched_tourist_without_name_choice():
    from app.session import SessionStore

    message = _TextMessage("TT-2026-ABC234", _User(42, "ivan_petrov"))
    state, sessions = _State(), SessionStore()
    client = _AuthClient(
        check={"found": True, "members": [{"touristId": "t1", "fio": "Иванов Иван"}],
               "matchedTouristId": "t1", "matchedFio": "Иванов Иван"},
        login={"authenticated": True, "token": "jwt", "role": "TOURIST", "userId": "t1", "fio": "Иванов Иван"},
    )
    asyncio.run(handlers.contract_number(message, state, client, sessions))

    assert client.calls == [
        ("check", "TT-2026-ABC234", 42, "ivan_petrov"),
        ("login", "TT-2026-ABC234", "t1"),
        ("link", "jwt", 777),
    ]
    assert state.cleared is True
    assert sessions.get(777).fio == "Иванов Иван"
    assert "Вы вошли как" in message.answers[0][0]
    assert "Выберите" not in message.answers[0][0]


def test_contract_number_explains_when_username_not_in_contract():
    from app.session import SessionStore

    message = _TextMessage("TT-2026-ABC234", _User(42, "other_user"))
    state, sessions = _State(), SessionStore()
    client = _AuthClient(
        check={"found": True, "members": [{"touristId": "t1", "fio": "Иванов Иван"}],
               "matchedTouristId": None, "matchedFio": None},
        login={},
    )
    asyncio.run(handlers.contract_number(message, state, client, sessions))
    assert client.calls == [("check", "TT-2026-ABC234", 42, "other_user")]
    assert "не найден турист" in message.answers[0][0]
    assert sessions.get(777) is None


def test_contract_number_requires_telegram_username():
    from app.session import SessionStore

    message = _TextMessage("TT-2026-ABC234", _User(42, None))
    state, sessions = _State(), SessionStore()
    client = _AuthClient(check={}, login={})
    asyncio.run(handlers.contract_number(message, state, client, sessions))
    assert client.calls == []
    assert "не задан username" in message.answers[0][0]
