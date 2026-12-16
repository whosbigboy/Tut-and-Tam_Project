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
import { formatDate, formatDateTimeWithMsk, fromZonedLocalInput, initials, toZonedLocalInput } from "../lib/format";
import { useDebounced } from "../lib/useDebounced";
import { CAPACITY_MAX, CAPACITY_MIN, filterDigits, filterTitle, isValidTitle, parseBoundedInt } from "../lib/validation";
import type { Group, GroupPayload } from "../types";

interface FormState {
  name: string;
  tourId: string;
  guideId: string;
  managerId: string;
  creationDatetime: string;
  startDate: string;
  finishDate: string;
  capacity: string;
  status: string;
}

const emptyForm: FormState = {
  name: "",
  tourId: "",
  guideId: "",
  managerId: "",
  creationDatetime: "",
  startDate: "",
  finishDate: "",
  capacity: "10",
  status: "OPEN",
};

export function GroupsPage() {
  const [search, setSearch] = useState("");
  const q = useDebounced(search);
  const [tourFilter, setTourFilter] = useState("");
  const [statusFilter, setStatusFilter] = useState("");
  const [guideFilter, setGuideFilter] = useState("");
  const [dateFrom, setDateFrom] = useState("");
  const [dateTo, setDateTo] = useState("");
  const [seatsFilter, setSeatsFilter] = useState("");
  const [sortDir, setSortDir] = useState<"asc" | "desc">("asc");
  const [page, setPage] = useState(0);
  const [creating, setCreating] = useState(false);
  const [editing, setEditing] = useState<Group | null>(null);
  const [form, setForm] = useState<FormState>(emptyForm);
  const [touched, setTouched] = useState<Record<string, boolean>>({});
  const [attempted, setAttempted] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [deleting, setDeleting] = useState<Group | null>(null);
  const [membersOf, setMembersOf] = useState<Group | null>(null);
  const [memberToAdd, setMemberToAdd] = useState("");
  const [memberCount, setMemberCount] = useState("1");
  const queryClient = useQueryClient();
  const toast = useToast();

  const toursQuery = useQuery({
    queryKey: ["tours", "all"],
    queryFn: () => api.tours({ size: 100, sort: "name,asc" }),
  });
  const guidesQuery = useQuery({ queryKey: ["guides"], queryFn: api.guides });

  const query = useQuery({
    queryKey: ["groups", q, tourFilter, statusFilter, guideFilter, dateFrom, dateTo, seatsFilter, sortDir, page],
    queryFn: () =>
      api.groups({
        q,
        tourId: tourFilter || undefined,
        status: statusFilter || undefined,
        guideId: guideFilter || undefined,
        dateFrom: dateFrom ? new Date(`${dateFrom}T00:00:00`).toISOString() : undefined,
        dateTo: dateTo ? new Date(`${dateTo}T23:59:59`).toISOString() : undefined,
        seats: seatsFilter || undefined,
        page,
        size: 10,
        sort: `startDate,${sortDir}`,
      }),
  });

  const membersQuery = useQuery({
    queryKey: ["members", membersOf?.id],
    queryFn: () => api.members(membersOf!.id),
    enabled: Boolean(membersOf),
  });
  const touristsQuery = useQuery({
    queryKey: ["tourists", "for-group"],
    queryFn: () => api.tourists({ size: 100, sort: "fio,asc" }),
    enabled: Boolean(membersOf),
  });

  const invalidate = () => {
    queryClient.invalidateQueries({ queryKey: ["groups"] });
    queryClient.invalidateQueries({ queryKey: ["members"] });
    queryClient.invalidateQueries({ queryKey: ["dashboard"] });
  };

  const zoneOf = (tourId: string | null) =>
    toursQuery.data?.content.find((tour) => tour.id === tourId)?.timezone || "Europe/Samara";
  const formZone = zoneOf(form.tourId || null);

  const formErrors: Record<string, string> = {};
  if (!isValidTitle(form.name)) formErrors.name = "Название: 2–100 символов";
  const capacityValue = parseBoundedInt(form.capacity, 2, 10);
  if (capacityValue === null) formErrors.capacity = "Вместимость группы: от 2 до 10 человек";
  const startIso = fromZonedLocalInput(form.startDate, formZone);
  const finishIso = fromZonedLocalInput(form.finishDate, formZone);
  if (startIso && finishIso && finishIso < startIso) {
    formErrors.finishDate = "Окончание не может быть раньше начала";
  }
  if (!form.startDate && form.finishDate) formErrors.startDate = "Укажите дату начала";
  const showNameError = () => (touched.name || attempted ? formErrors.name : undefined);
  const showFieldError = (key: string) => (touched[key] || attempted ? formErrors[key] : undefined);
  const memberCountValue = parseBoundedInt(memberCount, CAPACITY_MIN, CAPACITY_MAX);

  const save = useMutation({
    mutationFn: async () => {
      if (Object.keys(formErrors).length > 0) {
        setAttempted(true);
        throw new ApiError(Object.values(formErrors)[0] ?? "Проверьте поля формы", 400);
      }
      const payload: GroupPayload = {
        name: form.name.trim(),
        tourId: form.tourId || null,
        guideId: form.guideId || null,
        managerId: form.managerId || null,
        creationDatetime: null,
        startDate: fromZonedLocalInput(form.startDate, formZone),
        finishDate: fromZonedLocalInput(form.finishDate, formZone),
        capacity: capacityValue ?? 10,
        status: form.status || "OPEN",
      };
      return editing ? api.updateGroup(editing.id, payload) : api.createGroup(payload);
    },
    onSuccess: () => {
      toast.push(editing ? "Группа обновлена" : "Группа создана");
      setCreating(false);
      setEditing(null);
      setFormError(null);
      setTouched({});
      setAttempted(false);
      invalidate();
    },
    onError: (error) => setFormError(error instanceof ApiError ? error.message : "Не удалось сохранить группу"),
  });

  const remove = useMutation({
    mutationFn: (id: string) => api.deleteGroup(id),
    onSuccess: () => {
      toast.push("Группа удалена");
      setDeleting(null);
      invalidate();
    },
    onError: (error) => toast.push(error instanceof ApiError ? error.message : "Не удалось удалить", "error"),
  });

  const addMember = useMutation({
    mutationFn: () => api.addMember(membersOf!.id, memberToAdd, memberCountValue ?? 1),
    onSuccess: () => {
      toast.push("Турист добавлен в группу");
      setMemberToAdd("");
      setMemberCount("1");
      invalidate();
    },
    onError: (error) => toast.push(error instanceof ApiError ? error.message : "Не удалось добавить", "error"),
  });

  const removeMember = useMutation({
    mutationFn: (memberId: string) => api.removeMember(membersOf!.id, memberId),
    onSuccess: () => {
      toast.push("Турист исключён из группы");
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
    setForm({ ...emptyForm, tourId: tourFilter });
    reset();
    setCreating(true);
  };

  const openEdit = (group: Group) => {
    setForm({
      name: group.name,
      tourId: group.tourId ?? "",
      guideId: group.guideId ?? "",
      managerId: group.managerId ?? "",
      creationDatetime: "",
      startDate: toZonedLocalInput(group.startDate, zoneOf(group.tourId)),
      finishDate: toZonedLocalInput(group.finishDate, zoneOf(group.tourId)),
      capacity: String(group.capacity ?? 10),
      status: group.status || "OPEN",
    });
    reset();
    setEditing(group);
  };

  const closeModal = () => {
    setCreating(false);
    setEditing(null);
    reset();
  };

  const modalOpen = creating || editing !== null;
  const currentMemberIds = new Set((membersQuery.data?.content ?? []).map((member) => member.touristId));

  return (
    <Card title="Реестр групп" actions={<Button onClick={openCreate}>Новая группа</Button>}>
      <div className="toolbar">
        <TextInput
          className="input toolbar__search"
          aria-label="Поиск групп"
          maxLength={100}
          value={search}
          onChange={(event) => {
            setSearch(filterTitle(event.target.value, 100));
            setPage(0);
          }}
        />
        <Select
          value={tourFilter}
          onChange={(event) => {
            setTourFilter(event.target.value);
            setPage(0);
          }}
          style={{ maxWidth: 300 }}
        >
          <option value="">Все туры</option>
          {toursQuery.data?.content.map((tour) => (
            <option key={tour.id} value={tour.id}>
              {tour.name}
            </option>
          ))}
        </Select>
        <Select
          aria-label="Фильтр по статусу"
          value={statusFilter}
          onChange={(event) => {
            setStatusFilter(event.target.value);
            setPage(0);
          }}
          style={{ maxWidth: 160 }}
        >
          <option value="">Любой статус</option>
          <option value="OPEN">Открыта</option>
          <option value="CLOSED">Закрыта</option>
          <option value="CANCELLED">Отменена</option>
        </Select>
        <Select
          aria-label="Фильтр по гиду"
          value={guideFilter}
          onChange={(event) => {
            setGuideFilter(event.target.value);
            setPage(0);
          }}
          style={{ maxWidth: 200 }}
        >
          <option value="">Любой гид</option>
          {guidesQuery.data?.map((guide) => (
            <option key={guide.id} value={guide.id}>
              {guide.fio}
            </option>
          ))}
        </Select>
        <Select
          aria-label="Свободные места"
          value={seatsFilter}
          onChange={(event) => {
            setSeatsFilter(event.target.value);
            setPage(0);
          }}
          style={{ maxWidth: 190 }}
        >
          <option value="">Любые места</option>
          <option value="free">Есть свободные места</option>
          <option value="full">Мест нет</option>
        </Select>
        <TextInput
          className="input"
          type="date"
          aria-label="Дата начала от"
          value={dateFrom}
          onChange={(event) => {
            setDateFrom(event.target.value);
            setPage(0);
          }}
          style={{ maxWidth: 155 }}
        />
        <TextInput
          className="input"
          type="date"
          aria-label="Дата начала до"
          value={dateTo}
          onChange={(event) => {
            setDateTo(event.target.value);
            setPage(0);
          }}
          style={{ maxWidth: 155 }}
        />
        <Button
          variant="subtle"
          size="sm"
          onClick={() => {
            setSortDir((current) => (current === "asc" ? "desc" : "asc"));
            setPage(0);
          }}
          title="Переключить направление сортировки по дате начала"
        >
          {sortDir === "asc" ? "Дата старта ↑ (ближайшие)" : "Дата старта ↓ (поздние)"}
        </Button>
      </div>

      <PageState
        loading={query.isLoading}
        error={query.error ? (query.error as Error).message : null}
        empty={!query.data || query.data.content.length === 0}
        emptyText="Групп нет. Создайте группу и привяжите тур."
      >
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Группа</th>
                <th>Тур</th>
                <th className="col-date">Даты (тура / МСК)</th>
                <th>Гид</th>
                <th>Места</th>
                <th>Статус</th>
                <th style={{ textAlign: "right" }}>Действия</th>
              </tr>
            </thead>
            <tbody>
              {query.data?.content.map((group) => (
                <tr key={group.id}>
                  <td className="table__title">{group.name}</td>
                  <td>{group.tourId ? <Link to={`/tours/${group.tourId}`}>{group.tourName}</Link> : "—"}</td>
                  <td className="col-date table__muted">
                    {group.startDate && group.finishDate ? (
                      <>
                        {formatDateTimeWithMsk(group.startDate, zoneOf(group.tourId))}
                        <br />— {formatDateTimeWithMsk(group.finishDate, zoneOf(group.tourId))}
                      </>
                    ) : (
                      <>создана {formatDate(group.creationDatetime)}</>
                    )}
                  </td>
                  <td className="table__muted">{group.guideName ?? "не назначен"}</td>
                  <td className="nowrap">
                    {group.participants}/{group.capacity ?? 10} · свободно {group.freeSeats}
                  </td>
                  <td>
                    <span className={`badge ${group.status === "OPEN" ? "badge--green" : "badge--gray"}`}>
                      {group.status === "OPEN" ? "Открыта" : group.status === "CANCELLED" ? "Отменена" : group.status === "CLOSED" ? "Закрыта" : group.status || "—"}
                    </span>
                  </td>
                  <td>
                    <div className="table__actions">
                      <Link className="btn btn--subtle btn--sm" to={`/groups/${group.id}/program`}>
                        Карта приключений
                      </Link>
                      <Button
                        variant="subtle"
                        size="sm"
                        onClick={() => {
                          setMembersOf(group);
                          setMemberToAdd("");
                          setMemberCount("1");
                        }}
                      >
                        Состав
                      </Button>
                      <Button variant="subtle" size="sm" onClick={() => openEdit(group)}>
                        Изменить
                      </Button>
                      <Button variant="ghost" size="sm" onClick={() => setDeleting(group)}>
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
          title={editing ? "Редактировать группу" : "Новая группа"}
          onClose={closeModal}
          footer={
            <>
              <Button variant="ghost" onClick={closeModal} disabled={save.isPending}>
                Отмена
              </Button>
              <Button onClick={() => save.mutate()} disabled={save.isPending || Object.keys(formErrors).length > 0}>
                {save.isPending ? "Сохраняем…" : "Сохранить"}
              </Button>
            </>
          }
        >
          {formError && <div className="login__error">{formError}</div>}
          <Field label="Название группы" error={showNameError()}>
            <TextInput
              value={form.name}
              maxLength={100}
              aria-invalid={Boolean(showNameError())}
              onChange={(event) => setForm({ ...form, name: filterTitle(event.target.value) })}
              onBlur={() => setTouched((current) => ({ ...current, name: true }))}
            />
          </Field>
          <Field label="Тур">
            <Select value={form.tourId} onChange={(event) => setForm({ ...form, tourId: event.target.value })}>
              <option value="">Без тура</option>
              {toursQuery.data?.content.map((tour) => (
                <option key={tour.id} value={tour.id}>
                  {tour.name}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Гид">
            <Select value={form.guideId} onChange={(event) => setForm({ ...form, guideId: event.target.value })}>
              <option value="">Не назначен</option>
              {guidesQuery.data?.map((guide) => (
                <option key={guide.id} value={guide.id}>
                  {guide.fio}
                </option>
              ))}
            </Select>
          </Field>
          <div className="form-grid">
            <Field label={`Начало группы (время тура: ${formZone})`}>
              <TextInput
                type="datetime-local"
                value={form.startDate}
                onChange={(event) => setForm({ ...form, startDate: event.target.value })}
              />
            </Field>
            <Field label={`Окончание группы (время тура: ${formZone})`} error={showFieldError("finishDate")}>
              <TextInput
                type="datetime-local"
                value={form.finishDate}
                aria-invalid={Boolean(showFieldError("finishDate"))}
                onChange={(event) => setForm({ ...form, finishDate: event.target.value })}
              />
            </Field>
            <Field label="Вместимость, человек" error={showFieldError("capacity")}>
              <TextInput
                inputMode="numeric"
                value={form.capacity}
                maxLength={2}
                aria-invalid={Boolean(showFieldError("capacity"))}
                onChange={(event) => setForm({ ...form, capacity: filterDigits(event.target.value, 2) })}
                onBlur={() => setTouched((current) => ({ ...current, capacity: true }))}
              />
            </Field>
            <Field label="Статус">
              <Select value={form.status} onChange={(event) => setForm({ ...form, status: event.target.value })}>
                <option value="OPEN">Открыта</option>
                <option value="CANCELLED">Отменена</option>
                <option value="CLOSED">Закрыта</option>
              </Select>
            </Field>
          </div>
        </Modal>
      )}

      {membersOf && (
        <Modal
          title={`Состав · ${membersOf.name}`}
          subtitle={membersOf.tourName ?? undefined}
          onClose={() => setMembersOf(null)}
          wide
        >
          <div className="toolbar">
            <Select
              className="input"
              value={memberToAdd}
              onChange={(event) => setMemberToAdd(event.target.value)}
              style={{ flex: 1 }}
              aria-label="Турист"
            >
              <option value="">Выберите туриста</option>
              {touristsQuery.data?.content
                .filter((tourist) => !currentMemberIds.has(tourist.id))
                .map((tourist) => (
                  <option key={tourist.id} value={tourist.id}>
                    {tourist.fio}
                  </option>
                ))}
            </Select>
            <TextInput
              className="input"
              inputMode="numeric"
              aria-label="Количество туристов"
              value={memberCount}
              maxLength={2}
              style={{ maxWidth: 110 }}
              onChange={(event) => setMemberCount(filterDigits(event.target.value, 2))}
            />
            <Button
              onClick={() => addMember.mutate()}
              disabled={!memberToAdd || memberCountValue === null || addMember.isPending}
            >
              Добавить
            </Button>
          </div>

          <PageState
            loading={membersQuery.isLoading}
            empty={!membersQuery.data || membersQuery.data.content.length === 0}
            emptyText="В группе пока нет туристов."
          >
            <div className="list">
              {membersQuery.data?.content.map((member) => (
                <div className="list__row" key={member.id}>
                  <span className="avatar" style={{ width: 32, height: 32, fontSize: 11 }}>
                    {initials(member.touristFio)}
                  </span>
                  <div className="list__main">
                    <p className="list__title">{member.touristFio ?? "Турист"}</p>
                    <p className="list__meta">{member.numberOfParticipants} чел. в бронировании</p>
                  </div>
                  <Button
                    variant="ghost"
                    size="sm"
                    onClick={() => removeMember.mutate(member.id)}
                    disabled={removeMember.isPending}
                  >
                    Убрать
                  </Button>
                </div>
              ))}
            </div>
          </PageState>
        </Modal>
      )}

      {deleting && (
        <ConfirmDialog
          title={`Удалить группу «${deleting.name}»?`}
          text="Удалить можно только пустую группу — сначала исключите всех туристов."
          busy={remove.isPending}
          onConfirm={() => remove.mutate(deleting.id)}
          onClose={() => setDeleting(null)}
        />
      )}
    </Card>
  );
}
