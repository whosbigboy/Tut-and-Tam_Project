import { useMemo, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api, ApiError } from "../api/client";
import { useToast } from "../components/Toast";
import { Button, Card, PageState, Pagination, Select, StatusBadge, TextInput } from "../components/ui";
import { formatDateTime } from "../lib/format";

export function SupportPage() {
  const [status, setStatus] = useState("");
  const [tourId, setTourId] = useState("");
  const [groupId, setGroupId] = useState("");
  const [dateFrom, setDateFrom] = useState("");
  const [dateTo, setDateTo] = useState("");
  const [sort, setSort] = useState("createdAt,desc");
  const [page, setPage] = useState(0);
  const queryClient = useQueryClient();
  const toast = useToast();

  const toursQuery = useQuery({
    queryKey: ["tours", "support-filter"],
    queryFn: () => api.tours({ page: 0, size: 100, sort: "name,asc" }),
  });
  const groupsQuery = useQuery({
    queryKey: ["groups", "support-filter"],
    queryFn: () => api.groups({ page: 0, size: 100, sort: "startDate,asc" }),
  });

  const allGroups = groupsQuery.data?.content ?? [];
  const groups = useMemo(
    () => (tourId ? allGroups.filter((group) => group.tourId === tourId) : allGroups),
    [allGroups, tourId],
  );

  const dateError = (() => {
    if (dateFrom && dateTo && dateFrom > dateTo) {
      return "Дата «с» не может быть позже даты «по»";
    }
    return null;
  })();

  const query = useQuery({
    queryKey: ["support", status, tourId, groupId, dateFrom, dateTo, sort, page],
    enabled: !dateError,
    queryFn: () =>
      api.supportTickets({
        status: status || null,
        tourId: tourId || undefined,
        groupId: groupId || undefined,
        dateFrom: dateFrom ? new Date(`${dateFrom}T00:00:00`).toISOString() : undefined,
        dateTo: dateTo ? new Date(`${dateTo}T23:59:59`).toISOString() : undefined,
        sort,
        page,
        size: 10,
      }),
  });

  const resolve = useMutation({
    mutationFn: (id: string) => api.resolveTicket(id),
    onSuccess: () => {
      toast.push("Обращение закрыто");
      queryClient.invalidateQueries({ queryKey: ["support"] });
      queryClient.invalidateQueries({ queryKey: ["dashboard"] });
    },
    onError: (error) => toast.push(error instanceof ApiError ? error.message : "Не удалось закрыть", "error"),
  });

  const hasFilters = Boolean(status || tourId || groupId || dateFrom || dateTo || sort !== "createdAt,desc");

  return (
    <Card title="Обращения туристов">
      <div className="toolbar">
        <Select
          aria-label="Фильтр по статусу"
          value={status}
          onChange={(event) => {
            setStatus(event.target.value);
            setPage(0);
          }}
          style={{ maxWidth: 190 }}
        >
          <option value="">Все обращения</option>
          <option value="NEW">Открытые</option>
          <option value="RESOLVED">Закрытые</option>
        </Select>
        <Select
          aria-label="Фильтр по туру"
          value={tourId}
          onChange={(event) => {
            setTourId(event.target.value);
            setGroupId("");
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
        <Select
          aria-label="Фильтр по группе"
          value={groupId}
          onChange={(event) => {
            setGroupId(event.target.value);
            setPage(0);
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
        <TextInput
          className="input"
          type="date"
          aria-label="Дата обращения с"
          title="Дата обращения с"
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
          aria-label="Дата обращения по"
          title="Дата обращения по"
          value={dateTo}
          onChange={(event) => {
            setDateTo(event.target.value);
            setPage(0);
          }}
          style={{ maxWidth: 155 }}
        />
        <Select
          aria-label="Сортировка по дате"
          value={sort}
          onChange={(event) => {
            setSort(event.target.value);
            setPage(0);
          }}
          style={{ maxWidth: 220 }}
        >
          <option value="createdAt,desc">Сначала новые</option>
          <option value="createdAt,asc">Сначала старые</option>
        </Select>
        <div className="toolbar__spacer" />
        <span className="badge badge--neutral">
          {query.data ? `${query.data.totalElements} всего` : "…"}
        </span>
      </div>

      <PageState
        loading={!dateError && query.isLoading}
        error={dateError ?? (query.error ? (query.error as Error).message : null)}
        empty={!dateError && (!query.data || query.data.content.length === 0)}
        emptyText={hasFilters ? "Обращений по выбранным фильтрам нет." : "Обращений нет — туристы не жалуются."}
      >
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Турист</th>
                <th>Тур / группа</th>
                <th>Сообщение</th>
                <th>Получено</th>
                <th>Статус</th>
                <th style={{ textAlign: "right" }}>Действия</th>
              </tr>
            </thead>
            <tbody>
              {query.data?.content.map((ticket) => (
                <tr key={ticket.id}>
                  <td>
                    <div className="table__primary">
                      <span className="table__title">{ticket.touristFio ?? "Турист"}</span>
                      <span className="table__muted">{ticket.managerEmail ?? "менеджер не назначен"}</span>
                    </div>
                  </td>
                  <td className="table__muted">
                    {ticket.tourName ?? "—"}
                    <br />
                    {ticket.groupName ?? ""}
                  </td>
                  <td style={{ maxWidth: 360 }}>{ticket.message}</td>
                  <td className="table__muted nowrap">{formatDateTime(ticket.createdAt)}</td>
                  <td>
                    <StatusBadge
                      color={ticket.status === "NEW" ? "accent" : "gray"}
                      label={ticket.status === "NEW" ? "Новое" : "Закрыто"}
                    />
                  </td>
                  <td>
                    <div className="table__actions">
                      <Button
                        variant="subtle"
                        size="sm"
                        disabled={ticket.status === "RESOLVED" || resolve.isPending}
                        onClick={() => resolve.mutate(ticket.id)}
                      >
                        Закрыть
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
    </Card>
  );
}
