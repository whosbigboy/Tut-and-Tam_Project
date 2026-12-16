import { useEffect, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api, ApiError } from "../api/client";
import { useToast } from "./Toast";
import { Button, Field, Modal, PageState, Select, TextInput } from "./ui";
import { formatDateTimeWithMsk, fromZonedLocalInput, toZonedLocalInput } from "../lib/format";
import type { GroupProgramItem } from "../types";

interface RowState {
  eventName: string;
  startDate: string;
  duration: string;
  type: string;
}

function rowFromItem(item: GroupProgramItem, timeZone: string | null | undefined): RowState {
  return {
    eventName: item.eventName,
    startDate: toZonedLocalInput(item.startDate, timeZone),
    duration: String(item.duration ?? 60),
    type: String(item.type ?? 0),
  };
}

interface Props {
  groupId: string;
  groupName: string;
  timezone: string | null | undefined;
  onClose: () => void;
}

export function GroupProgramModal({ groupId, groupName, timezone, onClose }: Props) {
  const toast = useToast();
  const queryClient = useQueryClient();
  const query = useQuery({
    queryKey: ["group-program", groupId],
    queryFn: () => api.groupProgram(groupId),
    enabled: Boolean(groupId),
  });
  const [rows, setRows] = useState<Record<string, RowState>>({});
  const [errors, setErrors] = useState<Record<string, string>>({});

  useEffect(() => {
    if (!query.data) return;
    const next: Record<string, RowState> = {};
    for (const item of query.data) next[item.id] = rowFromItem(item, timezone);
    setRows(next);
  }, [query.data, timezone]);

  const save = useMutation({
    mutationFn: async (item: GroupProgramItem) => {
      const row = rows[item.id];
      if (!row) throw new ApiError("Нет данных строки", 400);
      if (row.eventName.trim().length < 2) throw new ApiError("Название: минимум 2 символа", 400);
      const start = fromZonedLocalInput(row.startDate, timezone);
      if (!start) throw new ApiError("Укажите дату и время мероприятия", 400);
      const duration = Number(row.duration);
      if (!Number.isInteger(duration) || duration < 1 || duration > 1440) {
        throw new ApiError("Длительность: от 1 до 1440 минут", 400);
      }
      return api.updateGroupProgramItem(groupId, item.id, {
        eventName: row.eventName.trim(),
        startDate: start,
        duration,
        type: Number(row.type),
      });
    },
    onSuccess: (_data, item) => {
      toast.push("Мероприятие группы обновлено");
      setErrors((current) => {
        const next = { ...current };
        delete next[item.id];
        return next;
      });
      queryClient.invalidateQueries({ queryKey: ["group-program", groupId] });
    },
    onError: (err, item) => {
      const text = err instanceof ApiError ? err.message : "Не удалось обновить мероприятие";
      setErrors((current) => ({ ...current, [item.id]: text }));
      toast.push(text, "error");
    },
  });

  const updateRow = (id: string, patch: Partial<RowState>) => {
    setRows((current) => ({ ...current, [id]: { ...current[id], ...patch } }));
  };

  return (
    <Modal
      title={`Программа группы «${groupName}»`}
      onClose={onClose}
      wide
      footer={
        <Button variant="ghost" onClick={onClose}>
          Закрыть
        </Button>
      }
    >
      <p className="table__muted" style={{ marginBottom: 12 }}>
        Расписание конкретной группы. Время хранится и отображается в часовом поясе тура
        ({timezone || "Europe/Samara"}), в скобках — время по Москве. Изменения затрагивают только эту группу
        и не меняют шаблон тура и другие группы.
      </p>
      <PageState
        loading={query.isLoading}
        error={query.error ? (query.error as Error).message : null}
        empty={!query.data || query.data.length === 0}
        emptyText="В группе пока нет мероприятий. Проверьте, что у группы указаны тур и даты."
      >
        <div className="program-rows">
          {query.data?.map((item) => {
            const row = rows[item.id] ?? rowFromItem(item, timezone);
            return (
              <div className="program-row" key={item.id}>
                <div className="program-row__meta">
                  <span className="badge badge--blue">{item.typeLabel}</span>
                  <span className="table__muted">
                    {formatDateTimeWithMsk(item.startDate, timezone)}
                    {item.reminderSent ? " · напоминание отправлено" : " · напоминание ожидает"}
                  </span>
                </div>
                {errors[item.id] && <div className="login__error" role="alert">{errors[item.id]}</div>}
                <div className="form-grid">
                  <div className="form-grid--full">
                    <Field label="Мероприятие">
                      <TextInput
                        value={row.eventName}
                        maxLength={100}
                        onChange={(event) => updateRow(item.id, { eventName: event.target.value })}
                      />
                    </Field>
                  </div>
                  <Field label="Начало (время тура)">
                    <TextInput
                      type="datetime-local"
                      value={row.startDate}
                      onChange={(event) => updateRow(item.id, { startDate: event.target.value })}
                    />
                  </Field>
                  <Field label="Длительность, мин">
                    <TextInput
                      inputMode="numeric"
                      value={row.duration}
                      maxLength={4}
                      onChange={(event) => updateRow(item.id, { duration: event.target.value.replace(/\D+/g, "") })}
                    />
                  </Field>
                  <Field label="Тип">
                    <Select value={row.type} onChange={(event) => updateRow(item.id, { type: event.target.value })}>
                      <option value="0">Трансфер</option>
                      <option value="1">Экскурсия</option>
                      <option value="2">Питание</option>
                      <option value="3">Проживание</option>
                      <option value="4">Активность</option>
                    </Select>
                  </Field>
                </div>
                <div className="actions-row" style={{ marginTop: 8 }}>
                  <Button size="sm" onClick={() => save.mutate(item)} disabled={save.isPending}>
                    {save.isPending ? "Сохраняем…" : "Сохранить"}
                  </Button>
                </div>
              </div>
            );
          })}
        </div>
      </PageState>
    </Modal>
  );
}
