import { useMemo, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { api } from "../../api/client";
import { formatDate, formatDateTimeWithMsk, formatMoney, plural } from "../../lib/format";

function tomorrowInput(): string {
  const date = new Date();
  date.setDate(date.getDate() + 1);
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`;
}

export function PublicTourPage() {
  const { id = "" } = useParams();
  const navigate = useNavigate();
  const query = useQuery({ queryKey: ["public-tour", id], queryFn: () => api.catalogTour(id) });
  const groupsQuery = useQuery({
    queryKey: ["public-tour-groups", id],
    queryFn: () => api.catalogGroups(id),
    enabled: Boolean(id),
  });
  const tour = query.data;
  const [startDate, setStartDate] = useState("");
  const [guideId, setGuideId] = useState("");
  const guidesQuery = useQuery({
    queryKey: ["public-tour-guides", id, startDate],
    queryFn: () => api.catalogGuides(id, startDate),
    enabled: Boolean(id) && Boolean(startDate),
  });

  const minDate = useMemo(tomorrowInput, []);
  const dateValid = /^\d{4}-\d{2}-\d{2}$/.test(startDate);
  const groups = groupsQuery.data ?? [];
  const guides = guidesQuery.data ?? [];

  if (query.isLoading) {
    return <div className="public-state">Загружаем тур…</div>;
  }
  if (query.error || !tour) {
    return (
      <div className="public-state public-state--error">
        <p>{(query.error as Error | null)?.message ?? "Тур не найден"}</p>
        <Link className="btn btn--primary" to="/catalog">
          Вернуться в каталог
        </Link>
      </div>
    );
  }

  const goCustom = () => {
    if (!dateValid) return;
    const params = new URLSearchParams({ startDate });
    if (guideId) params.set("guideId", guideId);
    navigate(`/booking/${tour.id}?${params.toString()}`);
  };

  return (
    <div className="public-page tour-detail">
      <nav className="public-breadcrumbs" aria-label="Хлебные крошки">
        <Link to="/catalog">Туры</Link>
        <span>/</span>
        <span>{tour.name}</span>
      </nav>

      <div className="tour-detail__hero">
        <div className="tour-detail__media">
          {tour.imageUrl && (
            <img
              src={tour.imageUrl}
              alt={tour.name}
              onError={(event) => {
                event.currentTarget.style.display = "none";
              }}
            />
          )}
        </div>
        <div className="tour-detail__summary">
          <p className="public-kicker">{tour.country || tour.direction || "Россия"}</p>
          <h1>{tour.name}</h1>
          <p className="tour-detail__lead">{tour.description}</p>
          <dl className="tour-facts">
            <div>
              <dt>Длительность</dt>
              <dd>
                {tour.durationDays} {plural(tour.durationDays, "день", "дня", "дней")}
              </dd>
            </div>
            <div>
              <dt>Цена за человека</dt>
              <dd>{formatMoney(tour.price)}</dd>
            </div>
            <div>
              <dt>Часовой пояс тура</dt>
              <dd>{tour.timezone || "—"}</dd>
            </div>
            <div>
              <dt>Ближайшие группы</dt>
              <dd>{groups.length > 0 ? `${groups.length} со свободными местами` : "Пока нет — создайте свои даты"}</dd>
            </div>
          </dl>
        </div>
      </div>

      <section className="public-panel" style={{ marginTop: 24 }}>
        <h2>Ближайшие группы</h2>
        <p className="public-muted">
          Выберите готовую группу или создайте свою на удобные даты. В группе от 2 до 10 человек.
        </p>
        {groupsQuery.isLoading ? (
          <p className="public-muted">Загружаем группы…</p>
        ) : groups.length === 0 ? (
          <p className="public-muted">Пока нет открытых групп с местами — выберите свои даты ниже.</p>
        ) : (
          <div className="tour-groups">
            {groups.map((group) => (
              <article className="tour-group-card" key={group.id}>
                <div>
                  <h3>{group.name}</h3>
                  <p className="public-muted">
                    {formatDateTimeWithMsk(group.startDate, tour.timezone)}
                    {" — "}
                    {formatDateTimeWithMsk(group.finishDate, tour.timezone)}
                  </p>
                  <p className="public-muted">
                    Гид: {group.guideName || "будет назначен после оплаты"} · Свободно мест: {group.freeSeats} из {group.capacity}
                  </p>
                </div>
                <Link className="btn btn--primary btn--md" to={`/booking/${tour.id}?groupId=${group.id}`}>
                  Выбрать группу
                </Link>
              </article>
            ))}
          </div>
        )}
      </section>

      <section className="public-panel" style={{ marginTop: 24 }}>
        <h2>Свои даты</h2>
        <p className="public-muted">
          Выберите дату старта — дата окончания рассчитается автоматически по длительности тура.
          Гида можно выбрать или доверить подбор свободному гиду. Гид закрепляется после оплаты.
        </p>
        <div className="custom-dates-form">
          <label className="pub-field">
            <span>Дата старта (время тура, {tour.timezone || "Europe/Samara"})</span>
            <input
              className="pub-input"
              type="date"
              min={minDate}
              value={startDate}
              onChange={(event) => {
                setStartDate(event.target.value);
                setGuideId("");
              }}
            />
          </label>
          <label className="pub-field">
            <span>Гид</span>
            <select
              className="pub-input"
              value={guideId}
              onChange={(event) => setGuideId(event.target.value)}
              disabled={!startDate}
            >
              <option value="">Любой свободный гид</option>
              {guides.map((guide) => (
                <option key={guide.id} value={guide.id} disabled={guide.busy}>
                  {guide.fio}{guide.busy ? " — занят" : ""}
                </option>
              ))}
            </select>
            {guidesQuery.isLoading && <small className="pub-hint">Проверяем занятость гидов…</small>}
          </label>
          <button className="btn btn--primary btn--md" type="button" onClick={goCustom} disabled={!dateValid}>
            Перейти к заявке
          </button>
          {startDate && !dateValid && (
            <small className="pub-hint" role="alert">Дата должна быть в формате ГГГГ-ММ-ДД</small>
          )}
        </div>
        <p className="public-muted" style={{ marginTop: 12 }}>
          Если вы едете один, можно создать группу для одного. За 3 дня до старта, если в группе не станет
          минимум 2 человека, группа отменяется — мы предупредим в Telegram и на email. Максимум в группе — 10 человек.
        </p>
      </section>

      <div className="tour-detail__grid" style={{ marginTop: 24 }}>
        <section className="public-panel">
          <h2>Программа тура</h2>
          <p className="public-muted">
            Время указано в часовом поясе тура ({tour.timezone || "Europe/Samara"}). Программа одинаковая для всех групп;
            менеджер может уточнить расписание конкретной группы.
          </p>
          {tour.program.length === 0 ? (
            <p className="public-muted">Программа уточняется.</p>
          ) : (
            <ol className="program-list">
              {tour.program.map((item, index) => (
                <li key={`${item.name}-${index}`}>
                  <span className="program-list__index">{String(index + 1).padStart(2, "0")}</span>
                  <div>
                    <p className="program-list__name">{item.name}</p>
                    <p className="public-muted">
                      {item.dayOffset !== null && item.dayOffset !== undefined
                        ? `День ${item.dayOffset + 1}${item.localTime ? ` · ${item.localTime}` : ""}`
                        : formatDate(item.datetime, tour.timezone)}
                      {" · "}{item.typeLabel}
                      {item.duration ? ` · ${item.duration} мин` : ""}
                    </p>
                  </div>
                </li>
              ))}
            </ol>
          )}
        </section>

        <section className="public-panel">
          <h2>Что включено</h2>
          <ul className="included-list">
            {tour.included.map((item) => (
              <li key={item}>{item}</li>
            ))}
          </ul>
          <p className="public-muted">
            Точную программу и условия уточняйте у менеджера в Telegram — бот подскажет, как связаться.
          </p>
        </section>
      </div>
    </div>
  );
}
