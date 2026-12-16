import { useState } from "react";
import { useMutation, useQuery } from "@tanstack/react-query";
import { api, ApiError } from "../api/client";
import { useToast } from "../components/Toast";
import { Button, Card, Field, PageState, Select, TextInput } from "../components/ui";
import { todayIso } from "../lib/format";

function firstDayOfMonth(): string {
  const now = new Date();
  return new Date(now.getFullYear(), now.getMonth(), 1).toISOString().slice(0, 10);
}

function periodError(from: string, to: string): string | null {
  if (!from) return "Укажите начало периода";
  if (!to) return "Укажите конец периода";
  const start = new Date(from).getTime();
  const finish = new Date(to).getTime();
  if (Number.isNaN(start) || Number.isNaN(finish)) return "Некорректная дата";
  if (finish < start) return "Конец периода не может быть раньше начала";
  if (finish - start > 366 * 86_400_000) return "Максимальный период — 366 дней";
  return null;
}

export function ReportsPage() {
  const toast = useToast();
  const toursQuery = useQuery({
    queryKey: ["tours", "reports"],
    queryFn: () => api.tours({ size: 100, sort: "name,asc" }),
  });
  const [tourId, setTourId] = useState("");
  const [format, setFormat] = useState("xlsx");
  const [includeAi, setIncludeAi] = useState(true);
  const [periodFormat, setPeriodFormat] = useState("xlsx");
  const [periodAi, setPeriodAi] = useState(false);
  const [from, setFrom] = useState(firstDayOfMonth());
  const [to, setTo] = useState(todayIso());
  const [selected, setSelected] = useState<string[]>([]);
  const [error, setError] = useState<string | null>(null);

  const tours = toursQuery.data?.content ?? [];
  const datesError = periodError(from, to);

  const tourReport = useMutation({
    mutationFn: async () => {
      if (!tourId) throw new ApiError("Выберите тур", 400);
      return api.tourReport(tourId, format, includeAi);
    },
    onSuccess: () => toast.push("Отчёт по туру скачан"),
    onError: (caught) => setError(caught instanceof ApiError ? caught.message : "Ошибка формирования отчёта"),
  });

  const periodReport = useMutation({
    mutationFn: async () => {
      if (selected.length === 0) throw new ApiError("Выберите хотя бы один тур", 400);
      if (datesError) throw new ApiError(datesError, 400);
      return api.periodReport(from, to, selected, periodFormat, periodAi);
    },
    onSuccess: () => toast.push("Отчёт за период скачан"),
    onError: (caught) => setError(caught instanceof ApiError ? caught.message : "Ошибка формирования отчёта"),
  });

  const toggleTour = (id: string) => {
    setSelected((current) =>
      current.includes(id) ? current.filter((item) => item !== id) : [...current, id],
    );
  };

  return (
    <PageState loading={toursQuery.isLoading} error={toursQuery.error ? (toursQuery.error as Error).message : null}>
      {error && (
        <div className="login__error" style={{ marginBottom: 16 }}>
          {error}
        </div>
      )}
      <div className="grid-2">
        <Card title="Отчёт по туру">
          <div className="form-grid">
            <div className="form-grid--full">
              <Field label="Тур">
                <Select value={tourId} onChange={(event) => setTourId(event.target.value)}>
                  <option value="">Выберите тур</option>
                  {tours.map((tour) => (
                    <option key={tour.id} value={tour.id}>
                      {tour.name} · {tour.durationDays ?? "—"} дн.
                    </option>
                  ))}
                </Select>
              </Field>
            </div>
            <div className="form-grid--full">
              <Field label="Формат">
                <Select value={format} onChange={(event) => setFormat(event.target.value)}>
                  <option value="xlsx">Excel (.xlsx)</option>
                  <option value="docx">Word (.docx)</option>
                </Select>
              </Field>
            </div>
            <label className="list__row form-grid--full" style={{ cursor: "pointer" }}>
              <input
                type="checkbox"
                checked={includeAi}
                onChange={(event) => setIncludeAi(event.target.checked)}
                style={{ accentColor: "#1d6b56", width: 16, height: 16 }}
              />
              <span className="list__main">
                <span className="list__title">Добавить ИИ-анализ тура</span>
              </span>
            </label>
          </div>
          <div className="actions-row">
            <Button
              onClick={() => {
                setError(null);
                tourReport.mutate();
              }}
              disabled={tourReport.isPending || !tourId}
            >
              {tourReport.isPending ? "Формируем…" : `Скачать .${format}`}
            </Button>
          </div>
        </Card>

        <Card title="Отчёт по турам за период">
          <div className="form-grid">
            <Field label="Период с" error={datesError ?? undefined}>
              <TextInput
                type="date"
                value={from}
                max={to || undefined}
                aria-invalid={Boolean(datesError)}
                onChange={(event) => setFrom(event.target.value)}
              />
            </Field>
            <Field label="по">
              <TextInput
                type="date"
                value={to}
                min={from || undefined}
                aria-invalid={Boolean(datesError)}
                onChange={(event) => setTo(event.target.value)}
              />
            </Field>
          </div>

          <p className="field__label" style={{ margin: "16px 0 8px" }}>
            Туры ({selected.length} выбрано)
          </p>
          <div className="list" style={{ maxHeight: 230, overflowY: "auto" }}>
            {tours.map((tour) => (
              <label key={tour.id} className="list__row" style={{ cursor: "pointer" }}>
                <input
                  type="checkbox"
                  checked={selected.includes(tour.id)}
                  onChange={() => toggleTour(tour.id)}
                  style={{ accentColor: "#1d6b56", width: 16, height: 16 }}
                />
                <div className="list__main">
                  <p className="list__title">{tour.name}</p>
                  <p className="list__meta">
                    {tour.durationDays ?? "—"} дн. · {tour.country ?? "Россия"} · {tour.events} мероприятий
                  </p>
                </div>
              </label>
            ))}
            {tours.length === 0 && <p className="empty-inline">Туров нет</p>}
          </div>

          <div className="form-grid" style={{ marginTop: 12 }}>
            <Field label="Формат">
              <Select value={periodFormat} onChange={(event) => setPeriodFormat(event.target.value)}>
                <option value="xlsx">Excel (.xlsx)</option>
                <option value="docx">Word (.docx)</option>
              </Select>
            </Field>
            <label className="list__row" style={{ cursor: "pointer", alignSelf: "end" }}>
              <input
                type="checkbox"
                checked={periodAi}
                onChange={(event) => setPeriodAi(event.target.checked)}
                style={{ accentColor: "#1d6b56", width: 16, height: 16 }}
              />
              <span className="list__main">
                <span className="list__title">ИИ-анализ периода</span>
              </span>
            </label>
          </div>

          <div className="actions-row">
            <Button
              onClick={() => {
                setError(null);
                periodReport.mutate();
              }}
              disabled={periodReport.isPending || selected.length === 0 || Boolean(datesError)}
            >
              {periodReport.isPending ? "Формируем…" : `Скачать .${periodFormat}`}
            </Button>
            <Button variant="ghost" onClick={() => setSelected([])} disabled={selected.length === 0}>
              Снять выбор
            </Button>
          </div>
        </Card>
      </div>
    </PageState>
  );
}
