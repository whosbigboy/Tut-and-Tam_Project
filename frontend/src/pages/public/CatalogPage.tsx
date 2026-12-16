import { useMemo, useState } from "react";
import { Link } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { api } from "../../api/client";
import { formatMoney } from "../../lib/format";
import type { PublicTour } from "../../types";

export function CatalogPage() {
  const [q, setQ] = useState("");
  const [direction, setDirection] = useState("");
  const [maxPrice, setMaxPrice] = useState("");
  const query = useQuery({ queryKey: ["public-tours"], queryFn: api.catalogTours });

  const tours = query.data ?? [];
  const directions = useMemo(
    () => Array.from(new Set(tours.map((tour) => tour.direction).filter((value): value is string => Boolean(value)))),
    [tours],
  );
  const filtered = useMemo(() => {
    const text = q.trim().toLowerCase();
    const price = Number(maxPrice) || null;
    return tours.filter((tour) => {
      if (text && !`${tour.name} ${tour.direction ?? ""} ${tour.description ?? ""}`.toLowerCase().includes(text)) {
        return false;
      }
      if (direction && tour.direction !== direction) return false;
      if (price && (tour.price ?? 0) > price) return false;
      return true;
    });
  }, [tours, q, direction, maxPrice]);

  return (
    <div className="public-page">
      <section className="catalog-hero">
        <p className="public-kicker">Путешествия по России и за рубеж</p>
        <h1>Найдите свою экспедицию</h1>
        <p className="catalog-hero__lead">
          Горы, озёра, зарубежные города и северные шхеры. Выберите тур как шаблон, затем — готовую группу
          или свои даты с гидом. Остальное подскажет Telegram-бот.
        </p>
      </section>

      <section className="catalog-filters" aria-label="Фильтры туров">
        <label className="pub-field">
          <span>Поиск</span>
          <input
            className="pub-input"
            value={q}
            maxLength={100}
            onChange={(event) => setQ(event.target.value)}
          />
        </label>
        <label className="pub-field">
          <span>Направление</span>
          <select className="pub-input" value={direction} onChange={(event) => setDirection(event.target.value)}>
            <option value="">Любое</option>
            {directions.map((item) => (
              <option key={item} value={item}>
                {item}
              </option>
            ))}
          </select>
        </label>
        <label className="pub-field">
          <span>Цена до, ₽</span>
          <input
            className="pub-input"
            inputMode="numeric"
            value={maxPrice}
            onChange={(event) => setMaxPrice(event.target.value.replace(/\D+/g, ""))}
          />
        </label>
      </section>

      {query.isLoading && (
        <div className="public-state" role="status">
          Загружаем туры…
        </div>
      )}
      {query.error && (
        <div className="public-state public-state--error">
          <p>Не удалось загрузить каталог: {(query.error as Error).message}</p>
          <button className="btn btn--primary" onClick={() => query.refetch()}>
            Повторить
          </button>
        </div>
      )}
      {!query.isLoading && !query.error && filtered.length === 0 && (
        <div className="public-state">
          <p>По выбранным фильтрам туров нет.</p>
          <button
            className="btn btn--subtle"
            onClick={() => {
              setQ("");
              setDirection("");
              setMaxPrice("");
            }}
          >
            Сбросить фильтры
          </button>
        </div>
      )}

      <div className="tour-grid">
        {filtered.map((tour) => (
          <TourCard key={tour.id} tour={tour} />
        ))}
      </div>
    </div>
  );
}

function TourCard({ tour }: { tour: PublicTour }) {
  return (
    <article className="tour-card">
      <Link className="tour-card__media" to={`/catalog/${tour.id}`} aria-label={`Открыть тур ${tour.name}`}>
        {tour.imageUrl && (
          <img
            src={tour.imageUrl}
            alt={tour.name}
            loading="lazy"
            onError={(event) => {
              event.currentTarget.style.display = "none";
            }}
          />
        )}
        <span className="tour-card__badge">{tour.durationDays} дней</span>
      </Link>
      <div className="tour-card__body">
        <p className="tour-card__direction">{tour.direction || "Россия"}</p>
        <h2>
          <Link to={`/catalog/${tour.id}`}>{tour.name}</Link>
        </h2>
        <p className="tour-card__description">{tour.description}</p>
        <p className="tour-card__dates">
          {tour.durationDays} дней · {tour.country || tour.direction || "Россия"}
        </p>
        <div className="tour-card__footer">
          <div>
            <span className="tour-card__price">{formatMoney(tour.price)}</span>
            <span className="tour-card__per"> / человек</span>
          </div>
          <Link className="btn btn--primary btn--sm" to={`/catalog/${tour.id}`}>
            Выбрать даты
          </Link>
        </div>
        <p className={`tour-card__seats ${tour.freeSeats <= 0 ? "is-empty" : ""}`}>
          {tour.freeSeats > 0 ? `Свободно мест в группах: ${tour.freeSeats}` : "Создайте свою группу"}
        </p>
      </div>
    </article>
  );
}
