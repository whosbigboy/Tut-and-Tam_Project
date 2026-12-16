import { useMemo, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Link } from "react-router-dom";
import { api, ApiError } from "../api/client";
import { useToast } from "../components/Toast";
import {
  Button,
  Card,
  Field,
  Modal,
  PageState,
  Pagination,
  Select,
  StatusBadge,
  TextInput,
} from "../components/ui";
import {
  formatDateTime,
  fromZonedLocalInput,
  toZonedLocalInput,
} from "../lib/format";
import type { GroupProgramEntry } from "../types";

interface EditState {
  start: string;
  finish: string;
  status: string;
}

function JournalDate({ value, zone }: { value: string; zone: string }) {
  return (
    <span className="journal-date">
      {formatDateTime(value, zone)}
      <br />
      <span className="journal-date__msk">({formatDateTime(value, "Europe/Moscow")} МСК)</span>
    </span>
  );
}

export function JournalPage() {
  const [tourId, setTourId] = useState("");
  const [groupId, setGroupId] = useState("");
  const [status, setStatus] = useState("0");
  const [dateFrom, setDateFrom] = useState("");
  const [dateTo, setDateTo] = useState("");
  const [page, setPage] = useState(0);
  const [editing, setEditing] = useState<GroupProgramEntry | null>(null);
  const [editForm, setEditForm] = useState<EditState>({ start: "", finish: "", status: "0" });
  const [formError, setFormError] = useState<string | null>(null);
  const queryClient = useQueryClient();
  const toast = useToast();

  const toursQuery = useQuery({
    queryKey: ["tours", "journal-filter"],
    queryFn: () => api.tours({ page: 0, size: 100, sort: "name,asc" }),
  });
  const groupsQuery = useQuery({
    queryKey: ["groups", "journal-filter"],
    queryFn: () => api.groups({ page: 0, size: 100, sort: "startDate,asc" }),
  });
  const dateError = useMemo(() => {
    if (!dateFrom && !dateTo) return null;
    if (!dateFrom || !dateTo) return "Укажите обе даты";
    if (dateFrom >= dateTo) return "Первая дата должна быть раньше второй";
    return null;
  }, [dateFrom, dateTo]);

  const journalQuery = useQuery({
    queryKey: ["group-program-journal", tourId, groupId, status, dateFrom, dateTo, page],
    enabled: !dateError,
    queryFn: () =>
      api.groupProgramJournal({
        tourId: tourId || undefined,
        groupId: groupId || undefined,
        status: status === "all" ? undefined : Number(status),
        dateFrom: dateFrom ? new Date(`${dateFrom}T00:00:00`).toISOString() : undefined,
        dateTo: dateTo ? new Date(`${dateTo}T23:59:59`).toISOString() : undefined,
        page,
        size: 12,
      }),
  });

  const tours = toursQuery.data?.content ?? [];
  const allGroups = groupsQuery.data?.content ?? [];
  const groups = useMemo(
    () => (tourId ? allGroups.filter((group) => group.tourId === tourId) : allGroups),
    [allGroups, tourId],
  );
  const zoneOf = (id: string) => tours.find((tour) => tour.id === id)?.timezone || "Europe/Samara";
  const filtersChanged = () => {
    setPage(0);
  };

  const invalidate = () => {
    queryClient.invalidateQueries({ queryKey: ["group-program-journal"] });
    queryClient.invalidateQueries({ queryKey: ["group-program"] });
    queryClient.invalidateQueries({ queryKey: ["group"] });
    queryClient.invalidateQueries({ queryKey: ["groups"] });
    queryClient.invalidateQueries({ queryKey: ["dashboard"] });
  };

  const openEdit = (entry: GroupProgramEntry) => {
    const zone = zoneOf(entry.tourId);
    setFormError(null);
    setEditing(entry);
    setEditForm({
      start: toZonedLocalInput(entry.startDate, zone),
      finish: toZonedLocalInput(entry.finishDate, zone),
      status: String(entry.status),
    });
  };

  const save = useMutation({
    mutationFn: (auto: boolean) => {
      if (!editing) throw new ApiError("Нет выбранного мероприятия", 400);
      const zone = zoneOf(editing.tourId);
      const startDate = fromZonedLocalInput(editForm.start, zone);
      const finishDate = fromZonedLocalInput(editForm.finish, zone);
      if (!startDate || !finishDate) {
        throw new ApiError("Укажите корректные дату и время начала и окончания", 400);
      }
      if (new Date(finishDate).getTime() < new Date(startDate).getTime()) {
        throw new ApiError("Окончание не может быть раньше начала", 400);
      }
      return api.updateGroupProgramItem(editing.groupId, editing.id, {
        startDate,
        finishDate,
        ...(auto ? { autoStatus: true } : { status: Number(editForm.status) }),
      });
    },
    onSuccess: () => {
      toast.push("Мероприятие программы группы обновлено");
      setEditing(null);
      setFormError(null);
      invalidate();
    },
    onError: (error) => setFormError(error instanceof ApiError ? error.message : "Не удалось сохранить"),
  });

  return (
    <>
      <Card
        title="Бортовой журнал"
        subtitle="Все мероприятия групп всех туров. По умолчанию — «В плане», ближайшие события выше."
      >
        <div className="toolbar">
          <Select
            aria-label="Фильтр по туру"
            value={tourId}
            onChange={(event) => {
              setTourId(event.target.value);
              setGroupId("");
              filtersChanged();
            }}
            style={{ maxWidth: 240 }}
          >
            <option value="">Все туры</option>
            {tours.map((tour) => (
              <option key={tour.id} value={tour.id}>
                {tour.name}
              </option>
            ))}
          </Select>
          <Select
            aria-label="Фильтр по группам"
            value={groupId}
            onChange={(event) => {
              setGroupId(event.target.value);
              filtersChanged();
            }}
            style={{ maxWidth: 260 }}
          >
            <option value="">Все группы</option>
            {groups.map((group) => (
              <option key={group.id} value={group.id}>
                {group.name}
              </option>
            ))}
          </Select>
          <Select
            aria-label="Фильтр по статусу"
            value={status}
            onChange={(event) => {
              setStatus(event.target.value);
              filtersChanged();
            }}
            style={{ maxWidth: 190 }}
          >
            <option value="0">В плане</option>
            <option value="1">Выполнено</option>
            <option value="2">Просрочено</option>
            <option value="3">Отменено</option>
            <option value="all">Все статусы</option>
          </Select>
          <TextInput
            className="input"
            type="date"
            aria-label="Первая дата периода"
            title="Первая дата периода"
            value={dateFrom}
            onChange={(event) => {
              setDateFrom(event.target.value);
              filtersChanged();
            }}
            style={{ maxWidth: 155 }}
          />
          <TextInput
            className="input"
            type="date"
            aria-label="Вторая дата периода"
            title="Вторая дата периода"
            value={dateTo}
            onChange={(event) => {
              setDateTo(event.target.value);
              filtersChanged();
            }}
            style={{ maxWidth: 155 }}
          />
          <div className="toolbar__spacer" />
          <span className="badge badge--neutral">
            {journalQuery.data ? `${journalQuery.data.totalElements} записей` : "…"}
          </span>
        </div>

        <PageState
          loading={!dateError && journalQuery.isLoading}
          error={dateError ?? (journalQuery.error ? (journalQuery.error as Error).message : null)}
          empty={!journalQuery.data || journalQuery.data.content.length === 0}
          emptyText="Мероприятий по выбранным фильтрам нет."
        >
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Мероприятие</th>
                  <th className="col-tour">Тур</th>
                  <th className="col-group">Группа</th>
                  <th className="col-date">Начало (тура / МСК)</th>
                  <th className="col-date">Окончание (тура / МСК)</th>
                  <th>Статус</th>
                  <th style={{ textAlign: "right" }}>Действия</th>
                </tr>
              </thead>
              <tbody>
                {journalQuery.data?.content.map((entry) => {
                  const zone = zoneOf(entry.tourId);
                  return (
                    <tr key={entry.id}>
                      <td>
                        <div className="table__primary">
                          <span className="table__title">{entry.eventName}</span>
                          <span className="table__muted">
                            День {entry.dayOffset + 1} · {entry.typeLabel}
                            {entry.manualStatus ? " · статус вручную" : ""}
                          </span>
                        </div>
                      </td>
                      <td className="col-tour">{entry.tourName}</td>
                      <td className="col-group">{entry.groupName}</td>
                      <td className="col-date table__muted">
                        <JournalDate value={entry.startDate} zone={zone} />
                      </td>
                      <td className="col-date table__muted">
                        <JournalDate value={entry.finishDate} zone={zone} />
                      </td>
                      <td>
                        <StatusBadge color={entry.colorStatus} label={entry.statusLabel} />
                      </td>
                      <td>
                        <div className="table__actions">
                          <Button variant="subtle" size="sm" onClick={() => openEdit(entry)}>
                            Изменить
                          </Button>
                          <Link className="btn btn--subtle btn--sm" to={`/groups/${entry.groupId}/program`}>
                            Карта
                          </Link>
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
          {journalQuery.data && (
            <Pagination
              page={journalQuery.data.page}
              totalPages={journalQuery.data.totalPages}
              totalElements={journalQuery.data.totalElements}
              onPage={setPage}
            />
          )}
        </PageState>
      </Card>

      {editing && (
        <Modal
          title="Редактировать программу группы"
          subtitle={`${editing.eventName} · ${editing.groupName} · ${editing.tourName}`}
          onClose={() => {
            setEditing(null);
            setFormError(null);
          }}
          footer={
            <>
              <Button
                variant="subtle"
                onClick={() => save.mutate(true)}
                disabled={save.isPending}
                title="Статус будет рассчитываться автоматически по времени окончания"
              >
                Автостатус
              </Button>
              <Button variant="ghost" onClick={() => setEditing(null)} disabled={save.isPending}>
                Отмена
              </Button>
              <Button onClick={() => save.mutate(false)} disabled={save.isPending}>
                {save.isPending ? "Сохраняем…" : "Сохранить"}
              </Button>
            </>
          }
        >
          {formError && <div className="login__error">{formError}</div>}
          <p className="table__muted" style={{ marginTop: -6 }}>
            Время в часовом поясе тура ({zoneOf(editing.tourId)}). День мероприятия и состав программы не
            меняются — изменяется только расписание и статус.
          </p>
          <div className="form-grid">
            <Field label="Начало (время тура)">
              <TextInput
                type="datetime-local"
                value={editForm.start}
                onChange={(event) => setEditForm({ ...editForm, start: event.target.value })}
              />
            </Field>
            <Field label="Окончание (время тура)">
              <TextInput
                type="datetime-local"
                value={editForm.finish}
                onChange={(event) => setEditForm({ ...editForm, finish: event.target.value })}
              />
            </Field>
            <Field label="Статус">
              <Select value={editForm.status} onChange={(event) => setEditForm({ ...editForm, status: event.target.value })}>
                <option value="0">В плане</option>
                <option value="1">Выполнено</option>
                <option value="2">Просрочено</option>
                <option value="3">Отменено</option>
              </Select>
            </Field>
          </div>
        </Modal>
      )}
    </>
  );
}
