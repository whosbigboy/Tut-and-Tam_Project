import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api, ApiError } from "../api/client";
import { useToast } from "../components/Toast";
import { Button, Card, ConfirmDialog, Field, Modal, PageState, Pagination, Select, TextInput } from "../components/ui";
import { formatDateTime, formatMoney } from "../lib/format";
import type { BookingContract } from "../types";

const statuses: { code: string; label: string }[] = [
  { code: "CREATED", label: "Создан" },
  { code: "PENDING_PAYMENT", label: "Ожидает оплаты" },
  { code: "PAID", label: "Оплачен" },
  { code: "CANCELLED", label: "Отменён" },
];

export function ContractsPage() {
  const [status, setStatus] = useState("");
  const [tourId, setTourId] = useState("");
  const [dateFrom, setDateFrom] = useState("");
  const [dateTo, setDateTo] = useState("");
  const [sort, setSort] = useState("createdAt,desc");
  const [page, setPage] = useState(0);
  const [deleting, setDeleting] = useState<BookingContract | null>(null);
  const [creating, setCreating] = useState(false);
  const [createTouristId, setCreateTouristId] = useState("");
  const [createTourId, setCreateTourId] = useState("");
  const [createError, setCreateError] = useState<string | null>(null);
  const [createdContract, setCreatedContract] = useState<BookingContract | null>(null);
  const [copied, setCopied] = useState(false);
  const queryClient = useQueryClient();
  const toast = useToast();

  const toursQuery = useQuery({
    queryKey: ["tours", "contracts-filter"],
    queryFn: () => api.tours({ page: 0, size: 100, sort: "name,asc" }),
  });

  const createTouristsQuery = useQuery({
    queryKey: ["tourists", "contract-create"],
    queryFn: () => api.tourists({ q: "", page: 0, size: 100, sort: "fio,asc" }),
    enabled: creating && !createdContract,
  });

  const createToursQuery = useQuery({
    queryKey: ["tours", "contract-create"],
    queryFn: () => api.tours({ q: "", active: true, page: 0, size: 100, sort: "name,asc" }),
    enabled: creating && !createdContract,
  });

  const selectedTourist = createTouristsQuery.data?.content.find((item) => item.id === createTouristId) ?? null;
  const selectedTour = createToursQuery.data?.content.find((item) => item.id === createTourId) ?? null;
  const canCreate = Boolean(createTouristId && createTourId);

  const openCreate = () => {
    setCreateTouristId("");
    setCreateTourId("");
    setCreateError(null);
    setCreatedContract(null);
    setCopied(false);
    setCreating(true);
  };

  const resetCreate = () => {
    setCreatedContract(null);
    setCreateTouristId("");
    setCreateTourId("");
    setCreateError(null);
    setCopied(false);
  };

  const closeCreate = () => {
    if (createContract.isPending) return;
    setCreating(false);
    setCreateError(null);
    setCreatedContract(null);
    setCopied(false);
  };

  const copyCreatedNumber = async () => {
    const number = createdContract?.contractNumber;
    if (!number) return;
    try {
      await navigator.clipboard.writeText(number);
      setCopied(true);
      window.setTimeout(() => setCopied(false), 1600);
    } catch {
      toast.push("Не удалось скопировать номер — выделите его вручную", "error");
    }
  };

  const dateError = (() => {
    if (dateFrom && dateTo && dateFrom > dateTo) {
      return "Дата «с» не может быть позже даты «по»";
    }
    return null;
  })();

  const query = useQuery({
    queryKey: ["manager-contracts", status, tourId, dateFrom, dateTo, sort, page],
    enabled: !dateError,
    queryFn: () =>
      api.managerContracts({
        status: status || null,
        tourId: tourId || undefined,
        dateFrom: dateFrom ? new Date(`${dateFrom}T00:00:00`).toISOString() : undefined,
        dateTo: dateTo ? new Date(`${dateTo}T23:59:59`).toISOString() : undefined,
        sort,
        page,
        size: 20,
      }),
  });

  const changeStatus = useMutation({
    mutationFn: ({ id, next }: { id: string; next: string }) => api.updateContractStatus(id, next),
    onSuccess: () => {
      toast.push("Статус договора обновлён");
      queryClient.invalidateQueries({ queryKey: ["manager-contracts"] });
      queryClient.invalidateQueries({ queryKey: ["public-tours"] });
    },
    onError: (error) => toast.push(error instanceof ApiError ? error.message : "Не удалось обновить статус", "error"),
  });

  const resend = useMutation({
    mutationFn: (contract: BookingContract) => api.resendContractNotification(contract.id),
    onSuccess: () => toast.push("Уведомление отправлено повторно"),
    onError: (error) => toast.push(error instanceof ApiError ? error.message : "Не удалось отправить", "error"),
  });

  const remove = useMutation({
    mutationFn: (id: string) => api.deleteContract(id),
    onSuccess: () => {
      toast.push("Договор удалён");
      setDeleting(null);
      queryClient.invalidateQueries({ queryKey: ["manager-contracts"] });
      queryClient.invalidateQueries({ queryKey: ["public-tours"] });
    },
    onError: (error) => toast.push(error instanceof ApiError ? error.message : "Не удалось удалить", "error"),
  });

  const createContract = useMutation({
    mutationFn: () => api.createManagerContract({ touristId: createTouristId, tourId: createTourId }),
    onSuccess: (contract) => {
      setCreatedContract(contract);
      setCreateError(null);
      setCopied(false);
      queryClient.invalidateQueries({ queryKey: ["manager-contracts"] });
      queryClient.invalidateQueries({ queryKey: ["dashboard"] });
      queryClient.invalidateQueries({ queryKey: ["public-tours"] });
      toast.push("Договор создан");
    },
    onError: (error) =>
      setCreateError(error instanceof ApiError ? error.message : "Не удалось создать договор"),
  });

  const hasFilters = Boolean(status || tourId || dateFrom || dateTo || sort !== "createdAt,desc");

  return (
    <Card title="Договоры и заявки" actions={<Button onClick={openCreate}>Создать договор</Button>}>
      <div className="toolbar">
        <Select
          value={status}
          onChange={(event) => {
            setStatus(event.target.value);
            setPage(0);
          }}
          style={{ maxWidth: 190 }}
          aria-label="Статус договора"
        >
          <option value="">Все статусы</option>
          {statuses.map((item) => (
            <option key={item.code} value={item.code}>
              {item.label}
            </option>
          ))}
        </Select>
        <Select
          aria-label="Фильтр по туру"
          value={tourId}
          onChange={(event) => {
            setTourId(event.target.value);
            setPage(0);
          }}
          style={{ maxWidth: 240 }}
        >
          <option value="">Все туры</option>
          {toursQuery.data?.content.map((tour) => (
            <option key={tour.id} value={tour.id}>
              {tour.name}
            </option>
          ))}
        </Select>
        <TextInput
          className="input"
          type="date"
          aria-label="Дата договора с"
          title="Дата договора с"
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
          aria-label="Дата договора по"
          title="Дата договора по"
          value={dateTo}
          onChange={(event) => {
            setDateTo(event.target.value);
            setPage(0);
          }}
          style={{ maxWidth: 155 }}
        />
        <Select
          aria-label="Сортировка договоров"
          value={sort}
          onChange={(event) => {
            setSort(event.target.value);
            setPage(0);
          }}
          style={{ maxWidth: 230 }}
        >
          <option value="createdAt,desc">Сначала новые</option>
          <option value="createdAt,asc">Сначала старые</option>
          <option value="number,asc">Номер договора: А–Я</option>
          <option value="number,desc">Номер договора: Я–А</option>
        </Select>
        <div className="toolbar__spacer" />
        <span className="badge badge--neutral">
          {query.data ? `${query.data.totalElements} договоров` : "…"}
        </span>
      </div>

      <PageState
        loading={!dateError && query.isLoading}
        error={dateError ?? (query.error ? (query.error as Error).message : null)}
        empty={!dateError && (!query.data || query.data.content.length === 0)}
        emptyText={
          hasFilters
            ? "Договоров по выбранным фильтрам нет."
            : "Заявок пока нет. Создайте договор вручную или оформите заявку на публичном сайте."
        }
      >
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Договор</th>
                <th>Тур</th>
                <th>Туристы</th>
                <th>Сумма</th>
                <th>Создан</th>
                <th>Статус</th>
                <th style={{ textAlign: "right" }}>Действия</th>
              </tr>
            </thead>
            <tbody>
              {query.data?.content.map((contract) => (
                <tr key={contract.id}>
                  <td>
                    <div className="table__primary">
                      <span className="table__title">{contract.contractNumber}</span>
                      <span className="table__muted">
                        {contract.customerTgUsername ? `@${contract.customerTgUsername}` : "Telegram не указан"}
                        {contract.customerEmail ? ` · ${contract.customerEmail}` : ""}
                      </span>
                    </div>
                  </td>
                  <td className="table__muted">{contract.tourName ?? "—"}</td>
                  <td>
                    {contract.touristsCount}
                    <span className="table__muted">
                      {" "}· {contract.tourists[0]?.fullName ?? ""}
                      {contract.tourists.length > 1 ? ` и ещё ${contract.tourists.length - 1}` : ""}
                    </span>
                  </td>
                  <td>{formatMoney(contract.totalPrice)}</td>
                  <td className="table__muted nowrap">{formatDateTime(contract.createdAt)}</td>
                  <td style={{ minWidth: 180 }}>
                    <Select
                      value={contract.status}
                      onChange={(event) => changeStatus.mutate({ id: contract.id, next: event.target.value })}
                      aria-label={`Статус договора ${contract.contractNumber}`}
                    >
                      {statuses.map((item) => (
                        <option key={item.code} value={item.code}>
                          {item.label}
                        </option>
                      ))}
                    </Select>
                  </td>
                  <td>
                    <div className="table__actions">
                      <Button
                        variant="subtle"
                        size="sm"
                        disabled={resend.isPending || contract.status !== "PAID"}
                        onClick={() => resend.mutate(contract)}
                      >
                        Отправить в Telegram
                      </Button>
                      <Button variant="ghost" size="sm" onClick={() => setDeleting(contract)}>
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

      {deleting && (
        <ConfirmDialog
          title={`Удалить договор ${deleting.contractNumber}?`}
          text="Запись и состав туристов будут удалены без возможности восстановления."
          busy={remove.isPending}
          onConfirm={() => remove.mutate(deleting.id)}
          onClose={() => setDeleting(null)}
        />
      )}

      {creating && (
        <Modal
          title={createdContract ? "Договор создан" : "Новый договор"}
          subtitle={
            createdContract
              ? "Передайте номер туристу — по нему он входит в Telegram-бота."
              : "Договор привязывается к существующему туристу и туру. Номер создаётся автоматически."
          }
          onClose={closeCreate}
          footer={
            createdContract ? (
              <>
                <Button variant="ghost" onClick={resetCreate}>
                  Создать ещё
                </Button>
                <Button onClick={closeCreate}>Готово</Button>
              </>
            ) : (
              <>
                <Button variant="ghost" onClick={closeCreate} disabled={createContract.isPending}>
                  Отмена
                </Button>
                <Button type="submit" form="create-contract-form" disabled={!canCreate || createContract.isPending}>
                  {createContract.isPending ? "Создаём…" : "Создать договор"}
                </Button>
              </>
            )
          }
        >
          {createdContract ? (
            <div className="contract-created">
              <div className="contract-created__icon" aria-hidden="true">
                ✓
              </div>
              <div className="contract-created__number" aria-live="polite">
                <span>Номер договора</span>
                <div className="contract-created__number-row">
                  <strong>{createdContract.contractNumber}</strong>
                  <Button variant="ghost" size="sm" onClick={copyCreatedNumber}>
                    {copied ? "Скопировано" : "Скопировать"}
                  </Button>
                </div>
              </div>
              <p className="contract-created__meta">
                Договор: <strong>{createdContract.tourists[0]?.fullName ?? selectedTourist?.fio ?? "—"}</strong> ·{" "}
                {createdContract.tourName ?? "—"} · статус «{createdContract.statusLabel}». Оплату можно отметить в
                списке договоров.
              </p>
            </div>
          ) : (
            <form
              id="create-contract-form"
              className="contract-create-form"
              onSubmit={(event) => {
                event.preventDefault();
                if (canCreate && !createContract.isPending) createContract.mutate();
              }}
            >
              <Field
                label="Турист *"
                hint="Берётся из «Базы туристов». При необходимости туриста можно завести там заранее."
                error={createTouristsQuery.isError ? "Не удалось загрузить список туристов" : undefined}
              >
                <Select
                  aria-label="Турист для договора"
                  value={createTouristId}
                  onChange={(event) => {
                    setCreateTouristId(event.target.value);
                    setCreateError(null);
                  }}
                  required
                  disabled={createTouristsQuery.isLoading}
                >
                  <option value="">{createTouristsQuery.isLoading ? "Загрузка…" : "Выберите туриста"}</option>
                  {createTouristsQuery.data?.content.map((tourist) => (
                    <option key={tourist.id} value={tourist.id}>
                      {tourist.fio}
                      {tourist.tgUsername ? ` · @${tourist.tgUsername}` : " · без Telegram"}
                    </option>
                  ))}
                </Select>
              </Field>
              <Field
                label="Тур *"
                error={createToursQuery.isError ? "Не удалось загрузить список туров" : undefined}
              >
                <Select
                  aria-label="Тур для договора"
                  value={createTourId}
                  onChange={(event) => {
                    setCreateTourId(event.target.value);
                    setCreateError(null);
                  }}
                  required
                  disabled={createToursQuery.isLoading}
                >
                  <option value="">{createToursQuery.isLoading ? "Загрузка…" : "Выберите тур"}</option>
                  {createToursQuery.data?.content.map((tour) => (
                    <option key={tour.id} value={tour.id}>
                      {tour.name}
                      {tour.durationDays ? ` · ${tour.durationDays} дн.` : ""}
                      {tour.price != null ? ` · ${formatMoney(tour.price)}` : ""}
                    </option>
                  ))}
                </Select>
              </Field>

              {selectedTourist && selectedTour && (
                <div className="contract-create-summary">
                  <div>
                    <span>Турист</span>
                    <strong>{selectedTourist.fio}</strong>
                  </div>
                  <div>
                    <span>Тур</span>
                    <strong>{selectedTour.name}</strong>
                  </div>
                  <div>
                    <span>Туристов в договоре</span>
                    <strong>1</strong>
                  </div>
                  {selectedTour.price != null && (
                    <div className="contract-create-summary__total">
                      <span>Итого</span>
                      <strong>{formatMoney(selectedTour.price)}</strong>
                    </div>
                  )}
                </div>
              )}

              {createError && (
                <div className="field__error" role="alert">
                  {createError}
                </div>
              )}

              <div className="contract-create-note">
                <span aria-hidden="true">ℹ</span>
                <span>
                  Номер договора генерируется на сервере в формате <b>TT-2026-XXXXXX</b>. По этому номеру турист
                  авторизуется в Telegram-боте.
                </span>
              </div>
            </form>
          )}
        </Modal>
      )}
    </Card>
  );
}
