import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api, ApiError } from "../api/client";
import { useToast } from "../components/Toast";
import {
  Button,
  Card,
  ConfirmDialog,
  Field,
  Modal,
  PageState,
  Pagination,
  Select,
  StatusBadge,
  TextInput,
} from "../components/ui";
import { useDebounced } from "../lib/useDebounced";
import { filterDigits, filterFreeText, filterTitle, isValidTitle, onlyDigits } from "../lib/validation";
import type { EventItem, EventPayload } from "../types";

const eventTypes = [
  { value: 0, label: "Трансфер" },
  { value: 1, label: "Экскурсия" },
  { value: 2, label: "Питание" },
  { value: 3, label: "Проживание" },
  { value: 4, label: "Активность" },
];

interface FormState {
  name: string;
  description: string;
  duration: string;
  type: string;
}

const emptyForm: FormState = { name: "", description: "", duration: "60", type: "1" };

function validate(form: FormState): Record<string, string> {
  const errors: Record<string, string> = {};
  if (!isValidTitle(form.name)) errors.name = "Название: 2–100 символов";
  if (form.description.length > 500) errors.description = "Описание: не более 500 символов";
  const duration = Number(onlyDigits(form.duration));
  if (!form.duration || !Number.isSafeInteger(duration) || duration < 1 || duration > 1440) {
    errors.duration = "Длительность: 1–1440 минут";
  }
  return errors;
}

export function EventsPage() {
  const [search, setSearch] = useState("");
  const q = useDebounced(search);
  const [typeFilter, setTypeFilter] = useState("");
  const [durationFrom, setDurationFrom] = useState("");
  const [durationTo, setDurationTo] = useState("");
  const [page, setPage] = useState(0);
  const [creating, setCreating] = useState(false);
  const [editing, setEditing] = useState<EventItem | null>(null);
  const [form, setForm] = useState<FormState>(emptyForm);
  const [touched, setTouched] = useState<Record<string, boolean>>({});
  const [attempted, setAttempted] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [deleting, setDeleting] = useState<EventItem | null>(null);
  const queryClient = useQueryClient();
  const toast = useToast();

  const durationFromNumber = durationFrom ? Number(durationFrom) : null;
  const durationToNumber = durationTo ? Number(durationTo) : null;
  const durationError = (() => {
    if (durationFromNumber !== null && (durationFromNumber < 1 || durationFromNumber > 1440)) {
      return "Длительность «от»: от 1 до 1440 минут";
    }
    if (durationToNumber !== null && (durationToNumber < 1 || durationToNumber > 1440)) {
      return "Длительность «до»: от 1 до 1440 минут";
    }
    if (durationFromNumber !== null && durationToNumber !== null && durationFromNumber > durationToNumber) {
      return "Длительность «от» не может быть больше длительности «до»";
    }
    return null;
  })();

  const query = useQuery({
    queryKey: ["events", q, typeFilter, durationFrom, durationTo, page],
    enabled: !durationError,
    queryFn: () =>
      api.events({
        q,
        type: typeFilter ? Number(typeFilter) : undefined,
        durationFrom: durationFromNumber ?? undefined,
        durationTo: durationToNumber ?? undefined,
        page,
        size: 12,
        sort: "name,asc",
      }),
  });

  const invalidate = () => {
    queryClient.invalidateQueries({ queryKey: ["events"] });
    queryClient.invalidateQueries({ queryKey: ["template-program"] });
  };
  const errors = validate(form);
  const showError = (field: string) => (touched[field] || attempted ? errors[field] : undefined);
  const markTouched = (field: string) => setTouched((current) => ({ ...current, [field]: true }));

  const save = useMutation({
    mutationFn: async () => {
      if (Object.keys(errors).length > 0) {
        setAttempted(true);
        throw new ApiError("Проверьте выделенные поля", 400);
      }
      const payload: EventPayload = {
        name: form.name.trim(),
        datetime: null,
        duration: Number(onlyDigits(form.duration)),
        type: Number(form.type),
        description: form.description.trim() || null,
      };
      return editing ? api.updateEvent(editing.id, payload) : api.createEvent(payload);
    },
    onSuccess: () => {
      toast.push(editing ? "Мероприятие обновлено" : "Мероприятие создано");
      setCreating(false);
      setEditing(null);
      setFormError(null);
      setTouched({});
      setAttempted(false);
      invalidate();
    },
    onError: (error) => setFormError(error instanceof ApiError ? error.message : "Не удалось сохранить"),
  });

  const remove = useMutation({
    mutationFn: (id: string) => api.deleteEvent(id),
    onSuccess: () => {
      toast.push("Мероприятие удалено");
      setDeleting(null);
      invalidate();
    },
    onError: (error) => toast.push(error instanceof ApiError ? error.message : "Не удалось удалить", "error"),
  });

  const reset = () => {
    setTouched({});
    setAttempted(false);
    setFormError(null);
  };

  const openCreate = () => {
    setForm(emptyForm);
    reset();
    setCreating(true);
  };

  const openEdit = (event: EventItem) => {
    setForm({
      name: event.name,
      description: event.description ?? "",
      duration: String(event.duration),
      type: String(event.type),
    });
    reset();
    setEditing(event);
  };

  const closeModal = () => {
    setCreating(false);
    setEditing(null);
    reset();
  };

  const modalOpen = creating || editing !== null;

  return (
    <Card title="Справочник мероприятий" actions={<Button onClick={openCreate}>Новое мероприятие</Button>}>
      <div className="toolbar">
        <TextInput
          className="input toolbar__search"
          aria-label="Поиск мероприятий"
          placeholder="Поиск по названию"
          maxLength={100}
          value={search}
          onChange={(event) => {
            setSearch(filterTitle(event.target.value, 100));
            setPage(0);
          }}
        />
        <Select
          aria-label="Фильтр по типу мероприятия"
          value={typeFilter}
          onChange={(event) => {
            setTypeFilter(event.target.value);
            setPage(0);
          }}
          style={{ maxWidth: 190 }}
        >
          <option value="">Все типы</option>
          {eventTypes.map((type) => (
            <option key={type.value} value={type.value}>
              {type.label}
            </option>
          ))}
        </Select>
        <TextInput
          className="input"
          type="number"
          min={1}
          max={1440}
          step={1}
          inputMode="numeric"
          aria-label="Длительность от, минут"
          placeholder="Длительность от"
          value={durationFrom}
          maxLength={4}
          onChange={(event) => {
            setDurationFrom(filterDigits(event.target.value, 4));
            setPage(0);
          }}
          style={{ maxWidth: 150 }}
        />
        <TextInput
          className="input"
          type="number"
          min={1}
          max={1440}
          step={1}
          inputMode="numeric"
          aria-label="Длительность до, минут"
          placeholder="Длительность до"
          value={durationTo}
          maxLength={4}
          onChange={(event) => {
            setDurationTo(filterDigits(event.target.value, 4));
            setPage(0);
          }}
          style={{ maxWidth: 150 }}
        />
      </div>

      <PageState
        loading={!durationError && query.isLoading}
        error={durationError ?? (query.error ? (query.error as Error).message : null)}
        empty={!durationError && (!query.data || query.data.content.length === 0)}
        emptyText={
          query.data && (typeFilter || durationFrom || durationTo)
            ? "Мероприятий по выбранным фильтрам нет."
            : "Мероприятий нет. Добавьте первое."
        }
      >
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Мероприятие</th>
                <th>Тип</th>
                <th>Длительность</th>
                <th style={{ textAlign: "right" }}>Действия</th>
              </tr>
            </thead>
            <tbody>
              {query.data?.content.map((event) => (
                <tr key={event.id}>
                  <td>
                    <div className="table__primary">
                      <span className="table__title">{event.name}</span>
                      <span className="table__muted">{event.description ?? "Без описания"}</span>
                    </div>
                  </td>
                  <td>
                    <StatusBadge color="neutral" label={event.typeLabel} />
                  </td>
                  <td className="table__muted">
                    {event.duration >= 60 ? `${Math.round(event.duration / 60)} ч` : `${event.duration} мин`}
                  </td>
                  <td>
                    <div className="table__actions">
                      <Button variant="subtle" size="sm" onClick={() => openEdit(event)}>
                        Изменить
                      </Button>
                      <Button variant="ghost" size="sm" onClick={() => setDeleting(event)}>
                        Удалить
                      </Button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        {query.data && (
          <Pagination
            page={query.data.page}
            totalPages={query.data.totalPages}
            totalElements={query.data.totalElements}
            onPage={setPage}
          />
        )}
      </PageState>

      {modalOpen && (
        <Modal
          title={editing ? "Редактировать мероприятие" : "Новое мероприятие"}
          onClose={closeModal}
          footer={
            <>
              <Button variant="ghost" onClick={closeModal} disabled={save.isPending}>
                Отмена
              </Button>
              <Button onClick={() => save.mutate()} disabled={save.isPending || Object.keys(errors).length > 0}>
                {save.isPending ? "Сохраняем…" : "Сохранить"}
              </Button>
            </>
          }
        >
          {formError && <div className="login__error">{formError}</div>}
          <Field label="Название" error={showError("name")}>
            <TextInput
              value={form.name}
              maxLength={100}
              aria-invalid={Boolean(showError("name"))}
              onChange={(event) => setForm({ ...form, name: filterTitle(event.target.value) })}
              onBlur={() => markTouched("name")}
            />
          </Field>
          <div className="form-grid">
            <Field label="Длительность, мин" error={showError("duration")}>
              <TextInput
                type="number"
                min={1}
                max={1440}
                step={1}
                inputMode="numeric"
                value={form.duration}
                maxLength={4}
                aria-invalid={Boolean(showError("duration"))}
                onChange={(event) => setForm({ ...form, duration: filterDigits(event.target.value, 4) })}
                onBlur={() => {
                  const value = Number(onlyDigits(form.duration));
                  const bounded = Number.isFinite(value) ? Math.max(1, Math.min(1440, value)) : 1;
                  setForm((current) => ({ ...current, duration: String(bounded) }));
                  markTouched("duration");
                }}
              />
            </Field>
            <Field label="Тип">
              <Select value={form.type} onChange={(event) => setForm({ ...form, type: event.target.value })}>
                {eventTypes.map((type) => (
                  <option key={type.value} value={type.value}>
                    {type.label}
                  </option>
                ))}
              </Select>
            </Field>
            <div className="form-grid--full">
              <Field label="Краткое описание" error={showError("description")}>
                <textarea
                  className="input"
                  rows={3}
                  maxLength={500}
                  value={form.description}
                  aria-invalid={Boolean(showError("description"))}
                  onChange={(event) => setForm({ ...form, description: filterFreeText(event.target.value, 500) })}
                  onBlur={() => markTouched("description")}
                />
              </Field>
            </div>
          </div>
        </Modal>
      )}

      {deleting && (
        <ConfirmDialog
          title={`Удалить «${deleting.name}»?`}
          text="Мероприятие, добавленное в программу тура, удалить нельзя — сначала уберите его из программы."
          busy={remove.isPending}
          onConfirm={() => remove.mutate(deleting.id)}
          onClose={() => setDeleting(null)}
        />
      )}
    </Card>
  );
}
