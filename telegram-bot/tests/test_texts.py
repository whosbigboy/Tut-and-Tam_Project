from app import texts
from app.keyboards import tour_categories_menu, tours_menu


def test_tour_card_detail_formats_relative_program_and_escapes_html():
    card = texts.tour_card_detail(
        {
            "name": "Париж & Версаль",
            "country": "Франция",
            "direction": "Франция",
            "timezone": "Europe/Paris",
            "startDate": "2026-12-16T10:00:00Z",
            "finishDate": "2026-12-22T10:00:00Z",
            "durationDays": 7,
            "price": 139000,
            "description": "Лувр <и> Версаль",
            "freeSeats": 4,
            "program": [
                {"name": "Лувр", "datetime": None, "dayOffset": 1, "localTime": "09:00", "typeLabel": "Экскурсия"},
            ],
        }
    )
    assert "Длительность: 7 дн." in card
    assert "Europe/Paris" in card
    assert "День 2 · 09:00" in card
    assert "Париж &amp; Версаль" in card
    assert "Лувр &lt;и&gt; Версаль" in card
    assert texts.is_foreign({"country": "Франция"}) is True
    assert texts.is_foreign({"country": "Россия"}) is False


def test_tour_category_keyboard_has_russia_and_abroad():
    labels = [button.text for row in tour_categories_menu().inline_keyboard for button in row]
    assert "🇷🇺 Россия" in labels
    assert "🌍 Зарубежье" in labels
    menu = tours_menu([{"id": "t1", "name": "Байкал"}], "ru")
    callbacks = [button.callback_data for row in menu.inline_keyboard for button in row]
    assert "tour:t1" in callbacks
    assert "tours" in callbacks


def test_group_card_lists_members_and_escapes_html():
    card = texts.group_card(
        {
            "groupName": "Кедр & Co",
            "tourName": "Алтай",
            "participants": 2,
            "members": [{"fio": "<Мария>"}, {"fio": "Алексей"}],
        }
    )
    assert "Кедр &amp; Co" in card
    assert "&lt;Мария&gt;" in card
    assert "Участников: 2" in card


def test_tour_details_use_status_emoji():
    card = texts.tour_card_details(
        {
            "tourName": "Алтай",
            "description": "Горы",
            "progressPercent": 50,
            "nextEvent": {"eventName": "Треккинг", "eventDate": "2026-05-01T09:00:00Z"},
            "events": [
                {"eventName": "Завтрак", "eventDate": "2026-05-01T08:00:00Z", "statusLabel": "В плане",
                 "colorStatus": "green"},
                {"eventName": "Треккинг", "eventDate": "2026-05-01T09:00:00Z", "statusLabel": "Пройдено",
                 "colorStatus": "blue"},
            ],
        }
    )
    assert "🟢 Завтрак" in card
    assert "🔵 Треккинг" in card
    assert "Прогресс: 50%" in card


def test_price_formatting():
    assert "78 000 ₽" in texts.money(78000)
    assert texts.money(None) == "цена по запросу"


def test_registration_success_escapes_and_shows_password_once():
    text = texts.registration_success("user+tag@example.com", "P&ss<word>1234")
    assert "user+tag@example.com" in text
    assert "P&amp;ss&lt;word&gt;1234" in text
    assert "смените после входа" in text


def test_guide_contact_includes_phone_and_link():
    text = texts.guide_contact({"guideFio": "Игорь", "guidePhone": "900", "guideSocialId": "42"})
    assert "Игорь" in text
    assert "900" in text
    assert "tg://user?id=42" in text
