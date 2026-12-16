import { useMemo, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Link, useParams } from "react-router-dom";
import { api, ApiError } from "../api/client";
import { EventCardContent } from "../components/EventCardContent";
import { useToast } from "../components/Toast";
import {
  Button,
  Card,
  ConfirmDialog,
  Field,
  Modal,
  PageState,
  Select,
  StatusBadge,
  TextInput,
} from "../components/ui";
import { formatMoney, plural } from "../lib/format";
import type { TemplateProgramItem, TemplateProgramPayload } from "../types";

function parseTime(value: string): number | null {
  const match = /^(\d{1,2}):(\d{2})$/.exec(value.trim());
  if (!match) return null;
  const hours = Number(match[1]);
  const minutes = Number(match[2]);
  if (hours < 0 || hours > 23 || minutes < 0 || minutes > 59) return null;
  return hours * 60 + minutes;
}

function formatMinutes(value: number): string {
  const hours = Math.floor(value / 60);
  const minutes = value % 60;
  return `${String(hours).padStart(2, "0")}:${String(minutes).padStart(2, "0")}`;
}

function durationLabel(minutes: number): string {
  if (minutes >= 60) {
    const hours = Math.floor(minutes / 60);
    const rest = minutes % 60;
    return rest ? `${hours} ч ${rest} мин` : `${hours} ч`;
  }
  return `${minutes} мин`;
}

function payloadFor(
  eventId: string,
  dayOffset: number,
  start: string,
  finish: string,
): TemplateProgramPayload | null {
  const startMinutes = parseTime(start);
  const finishMinutes = parseTime(finish);
  if (!eventId || startMinutes === null || finishMinutes === null || finishMinutes <= startMinutes) {
    return null;
  }
  return {
    eventId,
    dayOffset,
    startTimeMinutes: startMinutes,
    finishTimeMinutes: finishMinutes,
  };
}

interface EditState {
  id: string;
  eventId: string;
  dayOffset: number;
  start: string;
  finish: string;
}

export function TimelinePage() {
  const { id = "" } = useParams();
  const queryClient = useQueryClient();
  const toast = useToast();
  const [formError, setFormError] = useState<string | null>(null);
  const [addEventId, setAddEventId] = useState("");
  const [addDay, setAddDay] = useState(1);
  const [addStart, setAddStart] = useState("09:00");
  const [addFinish, setAddFinish] = useState("10:00");
  const [editing, setEditing] = useState<EditState | null>(null);
  const [deleting, setDeleting] = useState<TemplateProgramItem | null>(null);
  const [viewing, setViewing] = useState<TemplateProgramItem | null>(null);

  const tourQuery = useQuery({ queryKey: ["tour", id], queryFn: () => api.tour(id), enabled: Boolean(id) });
  const programQuery = useQuery({
    queryKey: ["template-program", id],
    queryFn: () => api.templateProgram(id),
    enabled: Boolean(id),
  });
  const eventsQuery = useQuery({
    queryKey: ["events", "all"],
    queryFn: () => api.events({ page: 0, size: 100, sort: "name,asc" }),
  });

  const tour = tourQuery.data;
  const items = useMemo(
    () =>
      [...(programQuery.data ?? [])].sort(
        (a, b) => a.dayOffset - b.dayOffset || a.startTimeMinutes - b.startTimeMinutes,
      ),
    [programQuery.data],
  );
  const events = eventsQuery.data?.content ?? [];
  const days = Math.max(1, tour?.durationDays ?? 1);

  const invalidate = () => {
    queryClient.invalidateQueries({ queryKey: ["template-program", id] });
    queryClient.invalidateQueries({ queryKey: ["tour", id] });
    queryClient.invalidateQueries({ queryKey: ["tours"] });
  };

  const add = useMutation({
    mutationFn: () => {
      const payload = payloadFor(addEventId, addDay - 1, addStart, addFinish);
      if (!payload) {
        throw new ApiError("Выберите мероприятие и укажите корректные время начала и окончания", 400);
      }
      return api.createTemplateProgramItem(id, payload);
    },
    onSuccess: () => {
      toast.push("Мероприятие добавлено в шаблон");
      setFormError(null);
      setAddEventId("");
      invalidate();
    },
    onError: (error) => setFormError(error instanceof ApiError ? error.message : "Не удалось добавить"),
  });

  const saveEdit = useMutation({
    mutationFn: () => {
      if (!editing) throw new ApiError("Нет выбранного мероприятия", 400);
      const payload = payloadFor(editing.eventId, editing.dayOffset, editing.start, editing.finish);
      if (!payload) {
        throw new ApiError("Укажите корректные время начала и окончания", 400);
      }
      return api.updateTemplateProgramItem(id, editing.id, payload);
    },
    onSuccess: () => {
      toast.push("Шаблон программы обновлён");
      setEditing(null);
      setFormError(null);
      invalidate();
    },
    onError: (error) => setFormError(error instanceof ApiError ? error.message : "Не удалось сохранить"),
  });

  const remove = useMutation({
    mutationFn: (itemId: string) => api.deleteTemplateProgramItem(id, itemId),
    onSuccess: () => {
      toast.push("Мероприятие удалено из шаблона");
      setDeleting(null);
      invalidate();
    },
    onError: (error) => toast.push(error instanceof ApiError ? error.message : "Не удалось удалить", "error"),
  });

  const openEdit = (item: TemplateProgramItem) => {
    setFormError(null);
    setEditing({
      id: item.id,
      eventId: item.eventId ?? events.find((event) => event.name === item.eventName)?.id ?? "",
      dayOffset: item.dayOffset,
      start: item.startTime,
      finish: item.finishTime ?? formatMinutes(item.startTimeMinutes + item.duration),
    });
  };

  const selectAddEvent = (eventId: string) => {
    setAddEventId(eventId);
    const event = events.find((entry) => entry.id === eventId);
    const startMinutes = parseTime(addStart);
    if (event && startMinutes !== null) {
      setAddFinish(formatMinutes(Math.min(1439, startMinutes + event.duration)));
    }
  };

  return (
    <>
      <Card
        title={tour ? `Карта приключений · ${tour.name}` : "Карта приключений"}
        subtitle={
          tour
            ? `Шаблон тура без конкретных дат · ${tour.durationDays ?? "—"} дн. · ${tour.country ?? "Россия"} · ${formatMoney(tour.price)}`
            : undefined
        }
        actions={
          <>
            <Link className="btn btn--subtle btn--sm" to="/tours">
              ← К экспедициям
            </Link>
            <Link className="btn btn--subtle btn--sm" to="/journal">
              Бортовой журнал
            </Link>
          </>
        }
      >
        <p className="table__muted" style={{ marginTop: -6 }}>
          Время указано в часовом поясе тура ({tour?.timezone || "Europe/Samara"}). Даты подставляются при
          формировании программы конкретной группы.
        </p>
        <PageState
          loading={programQuery.isLoading}
          error={programQuery.error ? (programQuery.error as Error).message : null}
          empty={items.length === 0}
          emptyText="Шаблон программы пуст. Добавьте мероприятия в блоке редактирования ниже."
        >
          <div className="adventure-legend">
            <span className="badge badge--neutral">
              {items.length} {plural(items.length, "мероприятие", "мероприятия", "мероприятий")}
            </span>
            <span className="badge badge--gray">{days} {plural(days, "день", "дня", "дней")}</span>
          </div>
          <div className="timeline">
            {items.map((item, index) => (
              <div className="timeline__item timeline--neutral" key={item.id}>
                <span className="timeline__dot" />
                {index < items.length - 1 && <span className="timeline__connector" />}
                <div className="timeline__card">
                  <EventCardContent
                    header={
                      <div className="timeline__meta">
                        <span className="pagination__info">День {item.dayOffset + 1}</span>
                        <StatusBadge color="neutral" label={item.typeLabel} />
                      </div>
                    }
                    title={item.eventName}
                    titleClass="timeline__name"
                    description={item.description}
                    descClass="timeline__desc"
                    onOpen={() => setViewing(item)}
                  >
                    <p className="timeline__date">
                      {item.startTime}–{item.finishTime ?? formatMinutes(item.startTimeMinutes + item.duration)}
                      {" · "}
                      {durationLabel(item.duration)}
                    </p>
                  </EventCardContent>
                  <div className="timeline__actions">
                    <Button variant="ghost" size="sm" onClick={() => setDeleting(item)}>
                      Убрать
                    </Button>
                  </div>
                </div>
              </div>
            ))}
          </div>
        </PageState>
      </Card>

      <Card title="Редактирование программы тура (шаблон)">
        <p className="table__muted" style={{ marginTop: -6 }}>
          Изменения здесь влияют на шаблон тура и на программы новых групп. Уже созданные группы сохраняют
          собственную программу.
        </p>
        {formError && <div className="login__error">{formError}</div>}

        <div className="adventure-add">
          <Field label="Мероприятие">
            <Select aria-label="Выбор мероприятия из справочника" value={addEventId} onChange={(event) => selectAddEvent(event.target.value)}>
              <option value="">Выберите из справочника…</option>
              {events.map((event) => (
                <option key={event.id} value={event.id}>
                  {event.name} · {event.typeLabel} · {durationLabel(event.duration)}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="День тура">
            <Select aria-label="День тура" value={addDay} onChange={(event) => setAddDay(Number(event.target.value))}>
              {Array.from({ length: days }, (_, i) => i + 1).map((day) => (
                <option key={day} value={day}>
                  День {day}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Начало">
            <TextInput
              type="time"
              aria-label="Время начала"
              value={addStart}
              onChange={(event) => {
                setAddStart(event.target.value);
                const startMinutes = parseTime(event.target.value);
                const chosen = events.find((entry) => entry.id === addEventId);
                if (startMinutes !== null && chosen) {
                  setAddFinish(formatMinutes(Math.min(1439, startMinutes + chosen.duration)));
                }
              }}
            />
          </Field>
          <Field label="Окончание">
            <TextInput
              type="time"
              aria-label="Время окончания"
              value={addFinish}
              onChange={(event) => setAddFinish(event.target.value)}
            />
          </Field>
          <div className="adventure-add__action">
            <Button
              onClick={() => {
                setFormError(null);
                add.mutate();
              }}
              disabled={add.isPending || !addEventId}
            >
              {add.isPending ? "Добавляем…" : "Добавить"}
            </Button>
          </div>
        </div>

        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>День</th>
                <th>Мероприятие</th>
                <th>Начало</th>
                <th>Окончание</th>
                <th>Длительность</th>
                <th style={{ textAlign: "right" }}>Действия</th>
              </tr>
            </thead>
            <tbody>
              {items.map((item) => {
                
                return (
                  <tr key={item.id}>
                    <td>
                      {editing && editing.id === item.id ? (
                        <Select
                          aria-label="День мероприятия в туре"
                          value={editing.dayOffset + 1}
                          onChange={(event) => setEditing({ ...editing, dayOffset: Number(event.target.value) - 1 })}
                        >
                          {Array.from({ length: days }, (_, i) => i + 1).map((day) => (
                            <option key={day} value={day}>
                              День {day}
                            </option>
                          ))}
                        </Select>
                      ) : (
                        <span className="nowrap">День {item.dayOffset + 1}</span>
                      )}
                    </td>
                    <td>
                      <div className="table__primary">
                        <span className="table__title">{item.eventName}</span>
                        <span className="table__muted">{item.description ?? item.typeLabel}</span>
                      </div>
                    </td>
                    <td>
                      {editing && editing.id === item.id ? (
                        <TextInput
                          type="time"
                          aria-label={`Начало: ${item.eventName}`}
                          value={editing.start}
                          onChange={(event) => setEditing({ ...editing, start: event.target.value })}
                        />
                      ) : (
                        item.startTime
                      )}
                    </td>
                    <td>
                      {editing && editing.id === item.id ? (
                        <TextInput
                          type="time"
                          aria-label={`Окончание: ${item.eventName}`}
                          value={editing.finish}
                          onChange={(event) => setEditing({ ...editing, finish: event.target.value })}
                        />
                      ) : (
                        item.finishTime ?? formatMinutes(item.startTimeMinutes + item.duration)
                      )}
                    </td>
                    <td className="table__muted nowrap">
                      {editing && editing.id === item.id
                        ? durationLabel(Math.max(0, (parseTime(editing.finish) ?? 0) - (parseTime(editing.start) ?? 0)))
                        : durationLabel(item.duration)}
                    </td>
                    <td>
                      <div className="table__actions">
                        {editing && editing.id === item.id ? (
                          <>
                            <Button
                              size="sm"
                              onClick={() => saveEdit.mutate()}
                              disabled={saveEdit.isPending}
                            >
                              Сохранить
                            </Button>
                            <Button variant="ghost" size="sm" onClick={() => setEditing(null)}>
                              Отмена
                            </Button>
                          </>
                        ) : (
                          <Button variant="subtle" size="sm" onClick={() => openEdit(item)}>
                            Изменить
                          </Button>
                        )}
                      </div>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </Card>

      {viewing && (
        <Modal
          title={viewing.eventName}
          subtitle={`День ${viewing.dayOffset + 1} · ${viewing.typeLabel} · ${viewing.startTime}–${viewing.finishTime ?? formatMinutes(viewing.startTimeMinutes + viewing.duration)} · ${durationLabel(viewing.duration)}`}
          onClose={() => setViewing(null)}
        >
          {viewing.description ? (
            <p className="event-card__fulltext">{viewing.description}</p>
          ) : (
            <p className="table__muted">Описание для мероприятия не заполнено.</p>
          )}
        </Modal>
      )}

      {deleting && (
        <ConfirmDialog
          title={`Убрать «${deleting.eventName}» из шаблона?`}
          text="Уже созданные группы не изменятся."
          busy={remove.isPending}
          onConfirm={() => remove.mutate(deleting.id)}
          onClose={() => setDeleting(null)}
        />
      )}
    </>
  );
}
