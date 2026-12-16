import { Link, NavLink, Outlet } from "react-router-dom";

export const BOT_URL =
  (import.meta.env.VITE_BOT_URL as string | undefined)?.trim() || "https://t.me/TutAndTamBot";

export function PublicLayout() {
  return (
    <div className="public-shell">
      <header className="public-header">
        <Link className="public-brand" to="/catalog" aria-label="Тут-И-Там — каталог туров">
          <svg viewBox="0 0 64 64" width="44" height="44" aria-hidden="true">
            <rect width="64" height="64" rx="14" fill="#123e33" />
            <path d="M10 44 L26 20 L36 34 L43 25 L54 44 Z" fill="#e9d8b6" />
            <circle cx="45" cy="18" r="5" fill="#e2703a" />
          </svg>
          <span>
            <strong>Тут-И-Там</strong>
            <small>туроператор</small>
          </span>
        </Link>
        <nav className="public-nav" aria-label="Публичная навигация">
          <NavLink to="/catalog" className={({ isActive }) => (isActive ? "is-active" : "")}>
            Туры
          </NavLink>
          <a href={BOT_URL} target="_blank" rel="noreferrer">
            Telegram-бот
          </a>
          <Link className="public-nav__manager" to="/login">
            Кабинет менеджера
          </Link>
        </nav>
      </header>
      <main className="public-main">
        <Outlet />
      </main>
      <footer className="public-footer">
        <span>© 2026 «Тут-И-Там»</span>
        <span>Заявки на туры и поддержка — в Telegram-боте</span>
      </footer>
    </div>
  );
}
