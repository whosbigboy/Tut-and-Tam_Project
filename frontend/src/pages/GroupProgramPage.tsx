import { useMemo, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Link, useParams } from "react-router-dom";
import { api, ApiError } from "../api/client";
import { EventCardContent } from "../components/EventCardContent";
import { useToast } from "../components/Toast";
import { Button, Card, Modal, PageState, Select, StatusBadge, TextInput } from "../components/ui";
import {
  formatDateTimeWithMsk,
  fromZonedLocalInput,
  plural,
  toZonedLocalInput,
} from "../lib/format";
import type { GroupProgramItem } from "../types";

function statusColor(code: number): "green" | "blue" | "red" | "gray" {
  switch (code) {
    case 1:
      return "blue";
    case 2:
      return "red";
    case 3:
      return "gray";
    default:
      return "green";
  }
}

function durationLabel(minutes: number): string {
  if (minutes >= 60) {
    const hours = Math.floor(minutes / 60);
    const rest = minutes % 60;
    return rest ? `${hours} ч ${rest} мин` : `${hours} ч`;
  }
  return `${minutes} мин`;
}

interface EditState {
  id: string;
  start: string;
  finish: string;
  status: string;
}

export function GroupProgramPage() {
  const { groupId = "" } = useParams();
  const queryClient = useQueryClient();
  const toast = useToast();
  const [editing, setEditing] = useState<EditState | null>(null);
  const [formError, setFormError] = useState<string | null>(null);
  const [viewing, setViewing] = useState<GroupProgramItem | null>(null);

  const groupQuery = useQuery({
    queryKey: ["group", groupId],
    queryFn: () => api.group(groupId),
    enabled: Boolean(groupId),
  });
  const tourId = groupQuery.data?.tourId ?? "";
  const tourQuery = useQuery({
    queryKey: ["tour", tourId],
    queryFn: () => api.tour(tourId),
    enabled: Boolean(tourId),
  });
  const programQuery = useQuery({
    queryKey: ["group-program", groupId],
    queryFn: () => api.groupProgram(groupId),
    enabled: Boolean(groupId),
  });

  const group = groupQuery.data;
  const tour = tourQuery.data;
  const zone = tour?.timezone || "Europe/Samara";
  const items = useMemo(
    () =>
      [...(programQuery.data ?? [])].sort(
        (a, b) => new Date(a.startDate).getTime() - new Date(b.startDate).getTime(),
      ),
    [programQuery.data],
  );

  const invalidate = () => {
    queryClient.invalidateQueries({ queryKey: ["group-program", groupId] });
    queryClient.invalidateQueries({ queryKey: ["group-program-journal"] });
    queryClient.invalidateQueries({ queryKey: ["group", groupId] });
    queryClient.invalidateQueries({ queryKey: ["groups"] });
    queryClient.invalidateQueries({ queryKey: ["dashboard"] });
  };

  const save = useMutation({
    mutationFn: (auto: boolean) => {
      if (!editing) throw new ApiError("Нет выбранного мероприятия", 400);
      const startDate = fromZonedLocalInput(editing.start, zone);
      const finishDate = fromZonedLocalInput(editing.finish, zone);
      if (!startDate || !finishDate) {
        throw new ApiError("Укажите корректные дату и время начала и окончания", 400);
      }
      if (new Date(finishDate).getTime() < new Date(startDate).getTime()) {
        throw new ApiError("Окончание не может быть раньше начала", 400);
      }
      return api.updateGroupProgramItem(groupId, editing.id, {
        startDate,
        finishDate,
        ...(auto ? { autoStatus: true } : { status: Number(editing.status) }),
      });
    },
    onSuccess: () => {
      toast.push("Программа группы обновлена");
      setEditing(null);
      setFormError(null);
      invalidate();
    },
    onError: (error) => setFormError(error instanceof ApiError ? error.message : "Не удалось сохранить"),
  });

  const openEdit = (item: GroupProgramItem) => {
    setFormError(null);
    setEditing({
      id: item.id,
      start: toZonedLocalInput(item.startDate, zone),
      finish: toZonedLocalInput(item.finishDate, zone),
      status: String(item.status),
    });
  };

  return (
    <>
      <Card
        title={group ? `Карта приключений · ${group.name}` : "Карта приключений группы"}
        subtitle={
          group
            ? `${group.tourName ?? "Тур не указан"} · ${group.startDate ? formatDateTimeWithMsk(group.startDate, zone) : "даты не заданы"} — ${group.finishDate ? formatDateTimeWithMsk(group.finishDate, zone) : "—"} · участников: ${group.participants}`
            : undefined
        }
        actions={
          <>
            <Link className="btn btn--subtle btn--sm" to="/groups">
              ← К группам
            </Link>
            <Link className="btn btn--subtle btn--sm" to="/journal">
              Бортовой журнал
            </Link>
          </>
        }
      >
        <p className="table__muted" style={{ marginTop: -6 }}>
          Конкретные даты и статусы этой группы. Время указано в часовом поясе тура ({zone}) и по Москве.
          Изменения здесь затрагивают только эту группу.
        </p>
        <PageState
          loading={programQuery.isLoading || groupQuery.isLoading}
          error={
            programQuery.error
              ? (programQuery.error as Error).message
              : groupQuery.error
                ? (groupQuery.error as Error).message
                : null
          }
          empty={items.length === 0}
          emptyText="Программа группы пуста. Заполните шаблон тура и создайте группу заново."
        >
          <div className="adventure-legend">
            <span className="badge badge--neutral">
              {items.length} {plural(items.length, "мероприятие", "мероприятия", "мероприятий")}
            </span>
            <span className="badge badge--green">В плане</span>
            <span className="badge badge--blue">Выполнено</span>
            <span className="badge badge--red">Просрочено</span>
            <span className="badge badge--gray">Отменено</span>
          </div>
          <div className="timeline">
            {items.map((item, index) => (
              <div className={`timeline__item timeline--${statusColor(item.status)}`} key={item.id}>
                <span className="timeline__dot" />
                {index < items.length - 1 && <span className="timeline__connector" />}
                <div className="timeline__card">
                  <EventCardContent
                    header={
                      <div className="timeline__meta">
                        <span className="pagination__info">День {(item.dayOffset ?? 0) + 1}</span>
                        <StatusBadge color={statusColor(item.status)} label={item.statusLabel} />
                      </div>
                    }
                    title={item.eventName}
                    titleClass="timeline__name"
                    description={item.description}
                    descClass="timeline__desc"
                    onOpen={() => setViewing(item)}
                  >
                    <p className="timeline__date">{formatDateTimeWithMsk(item.startDate, zone)}</p>
                    <p className="timeline__date">до {formatDateTimeWithMsk(item.finishDate, zone)}</p>
                    <p className="timeline__date">{item.typeLabel} · {durationLabel(item.duration)}</p>
                  </EventCardContent>
                </div>
              </div>
            ))}
          </div>
        </PageState>
      </Card>

      {viewing && (
        <Modal
          title={viewing.eventName}
          subtitle={`${group?.name ?? "Группа"} · День ${(viewing.dayOffset ?? 0) + 1} · ${viewing.statusLabel} · ${formatDateTimeWithMsk(viewing.startDate, zone)} — ${formatDateTimeWithMsk(viewing.finishDate, zone)} · ${viewing.typeLabel} · ${durationLabel(viewing.duration)}`}
          onClose={() => setViewing(null)}
        >
          {viewing.description ? (
            <p className="event-card__fulltext">{viewing.description}</p>
          ) : (
            <p className="table__muted">Описание для мероприятия не заполнено.</p>
          )}
        </Modal>
      )}

      <Card title="Редактирование программы группы">
        <p className="table__muted" style={{ marginTop: -6 }}>
          День мероприятия фиксирован. Можно менять только время начала и окончания (в часовом поясе тура) и
          статус. Добавление и удаление мероприятий в программе группы запрещено.
        </p>
        {formError && <div className="login__error">{formError}</div>}
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>День</th>
                <th>Мероприятие</th>
                <th>Начало (время тура)</th>
                <th>Окончание (время тура)</th>
                <th>Статус</th>
                <th style={{ textAlign: "right" }}>Действия</th>
              </tr>
            </thead>
            <tbody>
              {items.map((item) => {
                
                return (
                  <tr key={item.id}>
                    <td className="nowrap">День {(item.dayOffset ?? 0) + 1}</td>
                    <td>
                      <div className="table__primary">
                        <span className="table__title">{item.eventName}</span>
                        <span className="table__muted">{item.description ?? item.typeLabel}</span>
                      </div>
                    </td>
                    <td>
                      {editing && editing.id === item.id ? (
                        <TextInput
                          type="datetime-local"
                          aria-label={`Начало: ${item.eventName}`}
                          value={editing.start}
                          onChange={(event) => setEditing({ ...editing, start: event.target.value })}
                        />
                      ) : (
                        <span className="nowrap">{formatDateTimeWithMsk(item.startDate, zone)}</span>
                      )}
                    </td>
                    <td>
                      {editing && editing.id === item.id ? (
                        <TextInput
                          type="datetime-local"
                          aria-label={`Окончание: ${item.eventName}`}
                          value={editing.finish}
                          onChange={(event) => setEditing({ ...editing, finish: event.target.value })}
                        />
                      ) : (
                        <span className="nowrap">{formatDateTimeWithMsk(item.finishDate, zone)}</span>
                      )}
                    </td>
                    <td>
                      {editing && editing.id === item.id ? (
                        <Select
                          aria-label={`Статус: ${item.eventName}`}
                          value={editing.status}
                          onChange={(event) => setEditing({ ...editing, status: event.target.value })}
                        >
                          <option value="0">В плане</option>
                          <option value="1">Выполнено</option>
                          <option value="2">Просрочено</option>
                          <option value="3">Отменено</option>
                        </Select>
                      ) : (
                        <StatusBadge color={statusColor(item.status)} label={item.statusLabel} />
                      )}
                    </td>
                    <td>
                      <div className="table__actions">
                        {editing && editing.id === item.id ? (
                          <>
                            <Button size="sm" onClick={() => save.mutate(false)} disabled={save.isPending}>
                              Сохранить
                            </Button>
                            <Button
                              variant="subtle"
                              size="sm"
                              onClick={() => save.mutate(true)}
                              disabled={save.isPending}
                              title="Статус будет рассчитываться автоматически по времени окончания"
                            >
                              Автостатус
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
    </>
  );
}
