import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api, ApiError } from "../api/client";
import { useToast } from "./Toast";
import { Button, Field, Modal, PageState, Select, TextInput } from "./ui";
import type { TemplateProgramItem } from "../types";

const MINUTES_MAX = 1439;

function timeToMinutes(value: string): number | null {
  const match = /^(\d{1,2}):(\d{2})$/.exec(value.trim());
  if (!match) return null;
  const hours = Number(match[1]);
  const minutes = Number(match[2]);
  if (hours > 23 || minutes > 59) return null;
  return hours * 60 + minutes;
}

function minutesToTime(value: number): string {
  const hours = Math.floor(value / 60) % 24;
  const minutes = value % 60;
  return `${String(hours).padStart(2, "0")}:${String(minutes).padStart(2, "0")}`;
}

interface Props {
  tourId: string;
  tourName: string;
  timezone: string | null | undefined;
  onClose: () => void;
}

export function TemplateProgramModal({ tourId, tourName, timezone, onClose }: Props) {
  const toast = useToast();
  const queryClient = useQueryClient();
  const query = useQuery({
    queryKey: ["template-program", tourId],
    queryFn: () => api.templateProgram(tourId),
    enabled: Boolean(tourId),
  });
  const [day, setDay] = useState("0");
  const [time, setTime] = useState("10:00");
  const [eventName, setEventName] = useState("");
  const [duration, setDuration] = useState("60");
  const [type, setType] = useState("0");
  const [editingId, setEditingId] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const resetForm = () => {
    setDay("0");
    setTime("10:00");
    setEventName("");
    setDuration("60");
    setType("0");
    setEditingId(null);
    setError(null);
  };

  const fillForm = (item: TemplateProgramItem) => {
    setDay(String(item.dayOffset));
    setTime(minutesToTime(item.startTimeMinutes));
    setEventName(item.eventName);
    setDuration(String(item.duration));
    setType(String(item.type));
    setEditingId(item.id);
    setError(null);
  };

  const invalidate = () => {
    queryClient.invalidateQueries({ queryKey: ["template-program", tourId] });
    queryClient.invalidateQueries({ queryKey: ["public-tour", tourId] });
    queryClient.invalidateQueries({ queryKey: ["timeline", tourId] });
  };

  const buildPayload = () => {
    const dayNum = Number(day);
    const minutes = timeToMinutes(time);
    const durationNum = Number(duration);
    if (!Number.isInteger(dayNum) || dayNum < 0 || dayNum > 365) {
      setError("День программы: целое число от 0 (первый день) до 365");
      return null;
    }
    if (minutes === null || minutes > MINUTES_MAX) {
      setError("Время: формат ЧЧ:ММ, например 10:00");
      return null;
    }
    if (eventName.trim().length < 2) {
      setError("Название мероприятия: минимум 2 символа");
      return null;
    }
    if (!Number.isInteger(durationNum) || durationNum < 15 || durationNum > 1440) {
      setError("Длительность: от 15 до 1440 минут");
      return null;
    }
    const typeNum = Number(type);
    return {
      dayOffset: dayNum,
      startTimeMinutes: minutes,
      eventName: eventName.trim(),
      duration: durationNum,
      type: typeNum,
    };
  };

  const save = useMutation({
    mutationFn: async () => {
      const payload = buildPayload();
      if (!payload) throw new ApiError("Проверьте поля формы", 400);
      if (editingId) return api.updateTemplateProgramItem(tourId, editingId, payload);
      return api.createTemplateProgramItem(tourId, payload);
    },
    onSuccess: () => {
      toast.push(editingId ? "Мероприятие шаблона обновлено" : "Мероприятие добавлено в шаблон");
      resetForm();
      invalidate();
    },
    onError: (err) => {
      const text = err instanceof ApiError ? err.message : "Не удалось сохранить мероприятие";
      setError(text);
      toast.push(text, "error");
    },
  });

  const remove = useMutation({
    mutationFn: (itemId: string) => api.deleteTemplateProgramItem(tourId, itemId),
    onSuccess: () => {
      toast.push("Мероприятие удалено из шаблона");
      invalidate();
    },
    onError: (err) => toast.push(err instanceof ApiError ? err.message : "Не удалось удалить", "error"),
  });

  const items = query.data ?? [];

  return (
    <Modal
      title={`Программа тура «${tourName}»`}
      onClose={onClose}
      footer={
        <Button variant="ghost" onClick={onClose}>
          Закрыть
        </Button>
      }
    >
      <p className="table__muted" style={{ marginBottom: 12 }}>
        Время указывается в часовом поясе тура ({timezone || "Europe/Samara"}). Изменения шаблона
        применяются к новым группам; в уже созданных группах расписание меняется отдельно на странице группы.
      </p>

      <PageState
        loading={query.isLoading}
        error={query.error ? (query.error as Error).message : null}
        empty={items.length === 0}
        emptyText="В шаблоне пока нет мероприятий."
      >
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>День</th>
                <th>Время</th>
                <th>Мероприятие</th>
                <th>Длит.</th>
                <th>Тип</th>
                <th style={{ textAlign: "right" }}>Действия</th>
              </tr>
            </thead>
            <tbody>
              {[...items]
                .sort((a, b) => a.dayOffset - b.dayOffset || a.startTimeMinutes - b.startTimeMinutes)
                .map((item) => (
                  <tr key={item.id}>
                    <td>День {item.dayOffset + 1}</td>
                    <td className="nowrap">{minutesToTime(item.startTimeMinutes)}</td>
                    <td className="table__title">{item.eventName}</td>
                    <td className="nowrap">{item.duration} мин</td>
                    <td>{item.typeLabel}</td>
                    <td>
                      <div className="table__actions">
                        <Button variant="subtle" size="sm" onClick={() => fillForm(item)}>
                          Изменить
                        </Button>
                        <Button variant="ghost" size="sm" onClick={() => remove.mutate(item.id)} disabled={remove.isPending}>
                          Удалить
                        </Button>
                      </div>
                    </td>
                  </tr>
                ))}
            </tbody>
          </table>
        </div>
      </PageState>

      <div className="program-editor" style={{ marginTop: 16 }}>
        <h3>{editingId ? "Изменить мероприятие" : "Добавить мероприятие"}</h3>
        {error && (
          <div className="login__error" role="alert">
            {error}
          </div>
        )}
        <div className="form-grid">
          <Field label="День (0 — первый)">
            <TextInput
              inputMode="numeric"
              value={day}
              maxLength={3}
              onChange={(event) => setDay(event.target.value.replace(/\D+/g, ""))}
            />
          </Field>
          <Field label="Время, ЧЧ:ММ">
            <TextInput value={time} placeholder="10:00" maxLength={5} onChange={(event) => setTime(event.target.value)} />
          </Field>
          <Field label="Мероприятие">
            <TextInput
              value={eventName}
              maxLength={120}
              onChange={(event) => setEventName(event.target.value)}
            />
          </Field>
          <Field label="Длительность, мин">
            <TextInput
              inputMode="numeric"
              value={duration}
              maxLength={4}
              onChange={(event) => setDuration(event.target.value.replace(/\D+/g, ""))}
            />
          </Field>
          <Field label="Тип">
            <Select value={type} onChange={(event) => setType(event.target.value)}>
              <option value="0">Трансфер</option>
              <option value="1">Экскурсия</option>
              <option value="2">Питание</option>
              <option value="3">Проживание</option>
              <option value="4">Активность</option>
            </Select>
          </Field>
        </div>
        <div className="actions-row" style={{ marginTop: 12 }}>
          <Button onClick={() => save.mutate()} disabled={save.isPending}>
            {save.isPending ? "Сохраняем…" : editingId ? "Сохранить изменение" : "Добавить"}
          </Button>
          {editingId && (
            <Button variant="ghost" onClick={resetForm} disabled={save.isPending}>
              Отменить редактирование
            </Button>
          )}
        </div>
      </div>
    </Modal>
  );
}
