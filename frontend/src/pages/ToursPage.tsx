import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Link } from "react-router-dom";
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
  TextInput,
} from "../components/ui";
import { formatMoney } from "../lib/format";
import { useDebounced } from "../lib/useDebounced";
import {
  CAPACITY_MAX,
  CAPACITY_MIN,
  PRICE_MAX,
  PRICE_MIN,
  TRIP_MAX_DAYS,
  filterDigits,
  filterFreeText,
  filterTitle,
  formatThousands,
  isValidTitle,
  onlyDigits,
  parseBoundedInt,
} from "../lib/validation";
import type { Tour, TourPayload } from "../types";

interface FormState {
  name: string;
  direction: string;
  country: string;
  timezone: string;
  imageUrl: string;
  description: string;
  price: string;
  capacity: string;
  durationDays: string;
  active: boolean;
}

const emptyForm: FormState = {
  name: "",
  direction: "",
  country: "Россия",
  timezone: "Europe/Samara",
  imageUrl: "",
  description: "",
  price: "",
  capacity: "10",
  durationDays: "7",
  active: true,
};

function toForm(tour: Tour): FormState {
  return {
    name: tour.name,
    direction: tour.direction ?? "",
    country: tour.country ?? "Россия",
    timezone: tour.timezone ?? "Europe/Samara",
    imageUrl: tour.imageUrl ?? "",
    description: tour.description ?? "",
    price: tour.price === null || tour.price === undefined ? "" : String(tour.price),
    capacity: tour.capacity === null || tour.capacity === undefined ? "10" : String(tour.capacity),
    durationDays: tour.durationDays === null || tour.durationDays === undefined ? "7" : String(tour.durationDays),
    active: Boolean(tour.active),
  };
}

function toPayload(form: FormState): TourPayload {
  return {
    name: form.name.trim(),
    direction: form.direction.trim() || null,
    country: form.country.trim() || null,
    timezone: form.timezone.trim() || null,
    imageUrl: form.imageUrl.trim() || null,
    description: form.description.trim() || null,
    price: form.price === "" ? null : Number(onlyDigits(form.price)),
    capacity: form.capacity === "" ? null : Number(onlyDigits(form.capacity)),
    startDate: null,
    finishDate: null,
    durationDays: Number(onlyDigits(form.durationDays)),
    active: form.active,
  };
}

function validate(form: FormState, _isEdit: boolean): Record<string, string> {
  const errors: Record<string, string> = {};
  if (!isValidTitle(form.name)) errors.name = "Название: 2–100 символов";
  if (form.direction.trim() && !isValidTitle(form.direction)) {
    errors.direction = "Направление: 2–100 символов";
  }
  if (form.country.trim() && !isValidTitle(form.country)) {
    errors.country = "Страна: 2–100 символов";
  }
  if (!/^[A-Za-z_]+(?:\/[A-Za-z0-9_+-]+)+$/.test(form.timezone.trim())) {
    errors.timezone = "Часовой пояс: например Europe/Samara";
  }
  if (form.imageUrl.trim() && !/^https?:\/\//.test(form.imageUrl.trim())) {
    errors.imageUrl = "Ссылка на фото: http:// или https://";
  }
  if (form.imageUrl.length > 500) errors.imageUrl = "Ссылка на фото: не более 500 символов";
  if (form.price === "" || parseBoundedInt(form.price, PRICE_MIN, PRICE_MAX) === null) {
    errors.price = `Цена: от ${PRICE_MIN} до ${PRICE_MAX} ₽`;
  }
  const durationValue = parseBoundedInt(form.durationDays, 1, TRIP_MAX_DAYS);
  if (durationValue === null) errors.durationDays = `Длительность: от 1 до ${TRIP_MAX_DAYS} дней`;
  if (form.capacity === "" || parseBoundedInt(form.capacity, CAPACITY_MIN, CAPACITY_MAX) === null) {
    errors.capacity = `Мест: от ${CAPACITY_MIN} до ${CAPACITY_MAX}`;
  }
  if (form.description.length > 255) errors.description = "Описание: не более 255 символов";
  return errors;
}

export function ToursPage() {
  const [search, setSearch] = useState("");
  const q = useDebounced(search);
  const [activeFilter, setActiveFilter] = useState<string>("");
  const [sort, setSort] = useState<string>("createdAt,desc");
  const [page, setPage] = useState(0);
  const [editing, setEditing] = useState<Tour | null>(null);
  const [creating, setCreating] = useState(false);
  const [form, setForm] = useState<FormState>(emptyForm);
  const [touched, setTouched] = useState<Record<string, boolean>>({});
  const [attempted, setAttempted] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [deleting, setDeleting] = useState<Tour | null>(null);
  const queryClient = useQueryClient();
  const toast = useToast();

  const query = useQuery({
    queryKey: ["tours", q, activeFilter, sort, page],
    queryFn: () =>
      api.tours({
        q,
        active: activeFilter === "" ? null : activeFilter === "true",
        page,
        size: 10,
        sort,
      }),
  });

  const invalidate = () => queryClient.invalidateQueries({ queryKey: ["tours"] });
  const errors = validate(form, editing !== null);
  const showError = (field: string) => (touched[field] || attempted ? errors[field] : undefined);
  const markTouched = (field: string) => setTouched((current) => ({ ...current, [field]: true }));

  const save = useMutation({
    mutationFn: async () => {
      if (Object.keys(errors).length > 0) {
        setAttempted(true);
        throw new ApiError("Проверьте выделенные поля", 400);
      }
      const payload = toPayload(form);
      return editing ? api.updateTour(editing.id, payload) : api.createTour(payload);
    },
    onSuccess: () => {
      toast.push(editing ? "Тур обновлён, туристы получат уведомление" : "Тур создан");
      setCreating(false);
      setEditing(null);
      setFormError(null);
      setTouched({});
      setAttempted(false);
      invalidate();
    },
    onError: (error) => {
      setFormError(error instanceof ApiError ? error.message : "Не удалось сохранить тур");
    },
  });

  const remove = useMutation({
    mutationFn: (id: string) => api.deleteTour(id),
    onSuccess: () => {
      toast.push("Тур удалён");
      setDeleting(null);
      invalidate();
    },
    onError: (error) => toast.push(error instanceof ApiError ? error.message : "Не удалось удалить тур", "error"),
  });

  const report = useMutation({
    mutationFn: (id: string) => api.tourReport(id),
    onSuccess: () => toast.push("Отчёт скачан"),
    onError: (error) => toast.push(error instanceof ApiError ? error.message : "Ошибка отчёта", "error"),
  });

  const resetFormState = () => {
    setTouched({});
    setAttempted(false);
    setFormError(null);
  };

  const openCreate = () => {
    setForm(emptyForm);
    resetFormState();
    setCreating(true);
  };

  const openEdit = (tour: Tour) => {
    setForm(toForm(tour));
    resetFormState();
    setEditing(tour);
  };

  const closeModal = () => {
    setCreating(false);
    setEditing(null);
    resetFormState();
  };

  const modalOpen = creating || editing !== null;

  return (
    <Card title="Реестр экспедиций" actions={<Button onClick={openCreate}>Новый тур</Button>}>
      <div className="toolbar">
        <TextInput
          className="input toolbar__search"
          aria-label="Поиск туров"
          maxLength={100}
          value={search}
          onChange={(event) => {
            setSearch(filterTitle(event.target.value, 100));
            setPage(0);
          }}
        />
        <Select
          value={activeFilter}
          onChange={(event) => {
            setActiveFilter(event.target.value);
            setPage(0);
          }}
          style={{ maxWidth: 190 }}
        >
          <option value="">Все туры</option>
          <option value="true">Только активные</option>
          <option value="false">Архив</option>
        </Select>
        <Select
          aria-label="Сортировка экспедиций"
          value={sort}
          onChange={(event) => {
            setSort(event.target.value);
            setPage(0);
          }}
          style={{ maxWidth: 220 }}
        >
          <option value="createdAt,desc">Сначала новые</option>
          <option value="createdAt,asc">Сначала старые</option>
          <option value="name,asc">Название: А–Я</option>
          <option value="name,desc">Название: Я–А</option>
        </Select>
        <div className="toolbar__spacer" />
        <span className="badge badge--neutral">
          {query.data ? `${query.data.totalElements} туров` : "…"}
        </span>
      </div>

      <PageState
        loading={query.isLoading}
        error={query.error ? (query.error as Error).message : null}
        empty={!query.data || query.data.content.length === 0}
        emptyText="Туров не найдено. Создайте первый тур."
      >
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Тур</th>
                <th>Направление</th>
                <th>Длительность</th>
                <th>Цена</th>
                <th>Группы</th>
                <th>Статус</th>
                <th style={{ textAlign: "right" }}>Действия</th>
              </tr>
            </thead>
            <tbody>
              {query.data?.content.map((tour) => (
                <tr key={tour.id}>
                  <td>
                    <div className="table__primary">
                      <Link className="table__title" to={`/tours/${tour.id}`}>
                        {tour.name}
                      </Link>
                      <span className="table__muted">{tour.description ?? "Без описания"}</span>
                    </div>
                  </td>
                  <td>{tour.direction ?? "—"}</td>
                  <td className="table__muted nowrap">
                    {tour.durationDays ?? "—"} дн. · {tour.country ?? "Россия"}
                  </td>
                  <td className="nowrap">{formatMoney(tour.price)}</td>
                  <td>{tour.groups}</td>
                  <td>
                    <span className={`badge ${tour.active ? "badge--green" : "badge--gray"}`}>
                      {tour.active ? "Активен" : "Архив"}
                    </span>
                  </td>
                  <td>
                    <div className="table__actions">
                      <Link className="btn btn--subtle btn--sm" to={`/tours/${tour.id}`}>
                        Карта приключений
                      </Link>
                      <Button variant="subtle" size="sm" onClick={() => openEdit(tour)}>
                        Изменить
                      </Button>
                      <Button variant="subtle" size="sm" onClick={() => report.mutate(tour.id)}>
                        Отчёт
                      </Button>
                      <Button variant="ghost" size="sm" onClick={() => setDeleting(tour)}>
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
          title={editing ? "Редактировать тур" : "Новый тур"}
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
          <div className="form-grid">
            <div className="form-grid--full">
              <Field label="Название" error={showError("name")}>
                <TextInput
                  value={form.name}
                  maxLength={100}
                  aria-invalid={Boolean(showError("name"))}
                  onChange={(event) => setForm({ ...form, name: filterTitle(event.target.value) })}
                  onBlur={() => markTouched("name")}
                />
              </Field>
            </div>
            <Field label="Направление" error={showError("direction")}>
              <TextInput
                value={form.direction}
                maxLength={100}
                aria-invalid={Boolean(showError("direction"))}
                onChange={(event) => setForm({ ...form, direction: filterTitle(event.target.value) })}
                onBlur={() => markTouched("direction")}
              />
            </Field>
            <Field label="Страна" error={showError("country")}>
              <TextInput
                value={form.country}
                maxLength={100}
                aria-invalid={Boolean(showError("country"))}
                onChange={(event) => setForm({ ...form, country: filterTitle(event.target.value) })}
                onBlur={() => markTouched("country")}
              />
            </Field>
            <Field label="Часовой пояс (IANA)" error={showError("timezone")}>
              <TextInput
                value={form.timezone}
                maxLength={64}
                placeholder="Europe/Samara"
                aria-invalid={Boolean(showError("timezone"))}
                onChange={(event) => setForm({ ...form, timezone: filterFreeText(event.target.value, 64) })}
                onBlur={() => markTouched("timezone")}
              />
            </Field>
            <Field label="Ссылка на фото" error={showError("imageUrl")}>
              <TextInput
                value={form.imageUrl}
                maxLength={500}
                placeholder="https://…"
                aria-invalid={Boolean(showError("imageUrl"))}
                onChange={(event) => setForm({ ...form, imageUrl: filterFreeText(event.target.value, 500) })}
                onBlur={() => markTouched("imageUrl")}
              />
            </Field>
            <Field label="Цена, ₽" error={showError("price")}>
              <TextInput
                inputMode="numeric"
                value={formatThousands(form.price)}
                aria-invalid={Boolean(showError("price"))}
                onChange={(event) => setForm({ ...form, price: filterDigits(event.target.value, 8) })}
                onBlur={() => markTouched("price")}
              />
            </Field>
            <Field label="Длительность, дней" error={showError("durationDays")}>
              <TextInput
                inputMode="numeric"
                value={form.durationDays}
                maxLength={2}
                aria-invalid={Boolean(showError("durationDays"))}
                onChange={(event) => setForm({ ...form, durationDays: filterDigits(event.target.value, 2) })}
                onBlur={() => markTouched("durationDays")}
              />
            </Field>
            <Field label="Мест в группе по умолчанию" error={showError("capacity")}>
              <TextInput
                inputMode="numeric"
                value={form.capacity}
                maxLength={2}
                aria-invalid={Boolean(showError("capacity"))}
                onChange={(event) => setForm({ ...form, capacity: filterDigits(event.target.value, 2) })}
                onBlur={() => markTouched("capacity")}
              />
            </Field>
            <label className="checkbox">
              <input
                type="checkbox"
                checked={form.active}
                onChange={(event) => setForm({ ...form, active: event.target.checked })}
              />
              Тур активен
            </label>
            <div className="form-grid--full">
              <Field label="Описание" error={showError("description")}>
                <textarea
                  className="input"
                  value={form.description}
                  maxLength={255}
                  onChange={(event) => setForm({ ...form, description: filterFreeText(event.target.value, 255) })}
                  onBlur={() => markTouched("description")}
                />
              </Field>
            </div>
          </div>
        </Modal>
      )}

      {deleting && (
        <ConfirmDialog
          title={`Удалить тур «${deleting.name}»?`}
          text="Удаление возможно только если у тура нет групп и записей журнала. Действие необратимо."
          busy={remove.isPending}
          onConfirm={() => remove.mutate(deleting.id)}
          onClose={() => setDeleting(null)}
        />
      )}
    </Card>
  );
}
