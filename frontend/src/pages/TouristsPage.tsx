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
  TextInput,
} from "../components/ui";
import { formatDate } from "../lib/format";
import { useDebounced } from "../lib/useDebounced";
import {
  filterDigits,
  filterPersonName,
  formatPhone,
  isValidEmail,
  isValidPersonName,
  isValidPhone,
  normalizeEmail,
  normalizeTelegramUsername,
  phoneDigits,
  telegramUsernameError,
  todayInput,
} from "../lib/validation";
import type { Tourist, TouristPayload } from "../types";

function displayTelegram(value: string | null | undefined): string {
  if (!value) return "—";
  return `@${value.replace(/^@+/, "")}`;
}

interface FormState {
  fio: string;
  phoneNumber: string;
  email: string;
  birthdate: string;
  medicalType: string;
  tgUsername: string;
}

const emptyForm: FormState = {
  fio: "",
  phoneNumber: "",
  email: "",
  birthdate: "",
  medicalType: "0",
  tgUsername: "",
};

const medicalEmptyOptions = [{ code: 0, label: "Не указано" }];

function validate(form: FormState): Record<string, string> {
  const errors: Record<string, string> = {};
  if (!isValidPersonName(form.fio)) errors.fio = "ФИО: «Фамилия Имя Отчество», 2–50 букв, пробел, дефис или апостроф";
  if (form.phoneNumber && !isValidPhone(form.phoneNumber)) errors.phoneNumber = "Телефон: 10 цифр после +7";
  if (form.email && !isValidEmail(form.email)) errors.email = "Почта: name@domain.tld";
  if (form.birthdate) {
    const birth = new Date(form.birthdate).getTime();
    if (Number.isNaN(birth)) errors.birthdate = "Некорректная дата";
    else if (birth > Date.now()) errors.birthdate = "Дата не может быть в будущем";
    else if (birth < new Date("1900-01-01").getTime()) errors.birthdate = "Дата слишком ранняя";
  }
  if (form.tgUsername) {
    const usernameError = telegramUsernameError(form.tgUsername);
    if (usernameError) errors.tgUsername = usernameError;
  }
  return errors;
}

export function TouristsPage() {
  const [search, setSearch] = useState("");
  const q = useDebounced(search);
  const [page, setPage] = useState(0);
  const [creating, setCreating] = useState(false);
  const [editing, setEditing] = useState<Tourist | null>(null);
  const [form, setForm] = useState<FormState>(emptyForm);
  const [touched, setTouched] = useState<Record<string, boolean>>({});
  const [attempted, setAttempted] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [deleting, setDeleting] = useState<Tourist | null>(null);
  const queryClient = useQueryClient();
  const toast = useToast();

  const query = useQuery({
    queryKey: ["tourists", q, page],
    queryFn: () => api.tourists({ q, page, size: 12, sort: "fio,asc" }),
  });
  const dictionaries = useQuery({
    queryKey: ["public-dictionaries"],
    queryFn: () => api.publicDictionaries(),
  });
  const medicalOptions = dictionaries.data?.medicalTypes ?? medicalEmptyOptions;
  const medicalLabel = (code: number | null) =>
    medicalOptions.find((option) => option.code === (code ?? 0))?.label ?? "—";

  const invalidate = () => {
    queryClient.invalidateQueries({ queryKey: ["tourists"] });
    queryClient.invalidateQueries({ queryKey: ["dashboard"] });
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
      const payload: TouristPayload = {
        fio: form.fio.trim(),
        phoneNumber: form.phoneNumber ? phoneDigits(form.phoneNumber) : null,
        email: form.email ? normalizeEmail(form.email) : null,
        birthdate: form.birthdate ? new Date(`${form.birthdate}T00:00:00`).toISOString() : null,
        medicalType: Number(form.medicalType),
        tgUsername: form.tgUsername ? normalizeTelegramUsername(form.tgUsername) : null,
      };
      return editing ? api.updateTourist(editing.id, payload) : api.createTourist(payload);
    },
    onSuccess: () => {
      toast.push(editing ? "Турист обновлён" : "Турист добавлен");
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
    mutationFn: (id: string) => api.deleteTourist(id),
    onSuccess: () => {
      toast.push("Турист удалён");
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

  const openEdit = (tourist: Tourist) => {
    setForm({
      fio: tourist.fio,
      phoneNumber: tourist.phoneNumber ? formatPhone(tourist.phoneNumber) : "",
      email: tourist.email ?? "",
      birthdate: tourist.birthdate ? tourist.birthdate.slice(0, 10) : "",
      medicalType: String(tourist.medicalType ?? 0),
      tgUsername: tourist.tgUsername ? `@${tourist.tgUsername.replace(/^@+/, "")}` : "",
    });
    reset();
    setEditing(tourist);
  };

  const closeModal = () => {
    setCreating(false);
    setEditing(null);
    reset();
  };

  const modalOpen = creating || editing !== null;

  return (
    <Card title="База туристов" actions={<Button onClick={openCreate}>Добавить туриста</Button>}>
      <div className="toolbar">
        <TextInput
          className="input toolbar__search"
          aria-label="Поиск туристов"
          maxLength={100}
          value={search}
          onChange={(event) => {
            setSearch(event.target.value.slice(0, 100));
            setPage(0);
          }}
        />
        <div className="toolbar__spacer" />
        <span className="badge badge--neutral">{query.data ? `${query.data.totalElements} человек` : "…"}</span>
      </div>

      <PageState
        loading={query.isLoading}
        error={query.error ? (query.error as Error).message : null}
        empty={!query.data || query.data.content.length === 0}
        emptyText="Туристов не найдено."
      >
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Турист</th>
                <th>Контакты</th>
                <th>Дата рождения</th>
                <th>Telegram username</th>
                <th>Здоровье</th>
                <th style={{ textAlign: "right" }}>Действия</th>
              </tr>
            </thead>
            <tbody>
              {query.data?.content.map((tourist) => (
                <tr key={tourist.id}>
                  <td>
                    <div className="table__primary">
                      <span className="table__title">{tourist.fio}</span>
                      <span className="table__muted">в базе с {formatDate(tourist.createdAt)}</span>
                    </div>
                  </td>
                  <td>
                    <div className="table__primary">
                      <span>{tourist.phoneNumber ? formatPhone(tourist.phoneNumber) : "—"}</span>
                      <span className="table__muted">{tourist.email ?? "—"}</span>
                    </div>
                  </td>
                  <td className="table__muted">{formatDate(tourist.birthdate)}</td>
                  <td className="table__muted">
                    {displayTelegram(tourist.tgUsername)}
                  </td>
                  <td className="table__muted">{medicalLabel(tourist.medicalType)}</td>
                  <td>
                    <div className="table__actions">
                      <Button variant="subtle" size="sm" onClick={() => openEdit(tourist)}>
                        Изменить
                      </Button>
                      <Button variant="ghost" size="sm" onClick={() => setDeleting(tourist)}>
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
          title={editing ? "Редактировать туриста" : "Новый турист"}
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
              <Field label="ФИО (Фамилия Имя Отчество)" error={showError("fio")} hint="Фамилия первой, например: Иванов Иван Сергеевич">
                <TextInput
                  value={form.fio}
                  maxLength={50}
                  placeholder="Иванов Иван Отчество"
                  aria-invalid={Boolean(showError("fio"))}
                  onChange={(event) => setForm({ ...form, fio: filterPersonName(event.target.value) })}
                  onBlur={() => markTouched("fio")}
                />
              </Field>
            </div>
            <Field label="Телефон" error={showError("phoneNumber")}>
              <TextInput
                type="tel"
                inputMode="tel"
                value={form.phoneNumber}
                maxLength={18}
                aria-invalid={Boolean(showError("phoneNumber"))}
                onChange={(event) => {
                  const digits = filterDigits(event.target.value, 11);
                  setForm({ ...form, phoneNumber: digits ? formatPhone(digits) : "" });
                }}
                onBlur={() => {
                  markTouched("phoneNumber");
                  if (form.phoneNumber) setForm({ ...form, phoneNumber: formatPhone(form.phoneNumber) });
                }}
              />
            </Field>
            <Field label="Почта" error={showError("email")}>
              <TextInput
                type="email"
                inputMode="email"
                value={form.email}
                maxLength={100}
                aria-invalid={Boolean(showError("email"))}
                onChange={(event) => setForm({ ...form, email: event.target.value.replace(/\s+/g, "") })}
                onBlur={() => {
                  markTouched("email");
                  if (form.email) setForm({ ...form, email: normalizeEmail(form.email) });
                }}
              />
            </Field>
            <Field label="Дата рождения" error={showError("birthdate")}>
              <TextInput
                type="date"
                min="1900-01-01"
                max={todayInput()}
                value={form.birthdate}
                aria-invalid={Boolean(showError("birthdate"))}
                onChange={(event) => setForm({ ...form, birthdate: event.target.value })}
                onBlur={() => markTouched("birthdate")}
              />
            </Field>
            <Field label="Уровень здоровья">
              <Select
                value={form.medicalType}
                onChange={(event) => setForm({ ...form, medicalType: event.target.value })}
              >
                {medicalOptions.map((option) => (
                  <option key={option.code} value={option.code}>
                    {option.label}
                  </option>
                ))}
              </Select>
            </Field>
            <div className="form-grid--full">
              <Field label="Telegram username" error={showError("tgUsername")}>
                <TextInput
                  value={form.tgUsername}
                  maxLength={33}
                  placeholder="например, @ivan_petrov"
                  aria-invalid={Boolean(showError("tgUsername"))}
                  onChange={(event) =>
                    setForm({ ...form, tgUsername: event.target.value.replace(/[^A-Za-z0-9_@]/g, "").slice(0, 33) })
                  }
                  onBlur={() => markTouched("tgUsername")}
                />
              </Field>
            </div>
          </div>
        </Modal>
      )}

      {deleting && (
        <ConfirmDialog
          title={`Удалить туриста «${deleting.fio}»?`}
          text="Если турист состоит в группе, удаление будет заблокировано."
          busy={remove.isPending}
          onConfirm={() => remove.mutate(deleting.id)}
          onClose={() => setDeleting(null)}
        />
      )}
    </Card>
  );
}
