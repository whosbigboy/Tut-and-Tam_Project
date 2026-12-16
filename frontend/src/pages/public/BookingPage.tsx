import { useMemo, useRef, useState, type FormEvent } from "react";
import { Link, useNavigate, useParams, useSearchParams } from "react-router-dom";
import { useMutation, useQuery } from "@tanstack/react-query";
import { api, ApiError } from "../../api/client";
import { formatDate, formatDateTimeWithMsk, formatMoney } from "../../lib/format";
import {
  dateInputInZone,
  ageOnDate,
  birthdateError,
  bookingPhoneError,
  filterPersonName,
  formatPhone,
  isValidEmail,
  isValidPersonName,
  minBirthdateInput,
  normalizeEmail,
  normalizedPhone11,
  normalizeTelegramUsername,
  telegramUsernameError,
  todayInput,
} from "../../lib/validation";
import type { MedicalTypeOption } from "../../types";
import { BOT_URL } from "./PublicLayout";

const MAX_TOURISTS = 8;

interface TouristForm {
  fio: string;
  phone: string;
  birthdate: string;
  medicalType: string;
  email: string;
  tgUsername: string;
}

type FieldKey = keyof TouristForm;
type FieldErrors = Partial<Record<FieldKey, string>>;

function emptyTourist(): TouristForm {
  return { fio: "", phone: "", birthdate: "", medicalType: "0", email: "", tgUsername: "" };
}

function hasAnyData(form: TouristForm): boolean {
  return Boolean(form.fio.trim() || form.phone.trim() || form.birthdate.trim()
    || form.email.trim() || form.tgUsername.trim());
}

function validateTourist(form: TouristForm, medicalTypes: MedicalTypeOption[]): FieldErrors {
  const errors: FieldErrors = {};
  if (!isValidPersonName(form.fio)) {
    errors.fio = "ФИО: 2–50 букв, пробел или дефис";
  }
  const phoneError = bookingPhoneError(form.phone);
  if (phoneError) errors.phone = phoneError;
  const birthError = birthdateError(form.birthdate);
  if (birthError) errors.birthdate = birthError;
  if (!medicalTypes.some((option) => String(option.code) === form.medicalType)) {
    errors.medicalType = "Выберите уровень здоровья";
  }
  if (form.email.trim() && !isValidEmail(form.email)) {
    errors.email = "Укажите корректный email, например name@example.ru";
  }
  if (form.tgUsername.trim() && telegramUsernameError(form.tgUsername)) {
    errors.tgUsername = telegramUsernameError(form.tgUsername) ?? "Проверьте Telegram username";
  }
  return errors;
}

export function BookingPage() {
  const { tourId = "" } = useParams();
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const groupId = searchParams.get("groupId") ?? "";
  const groupStartDate = searchParams.get("startDate") ?? "";
  const guideId = searchParams.get("guideId") ?? "";
  const query = useQuery({ queryKey: ["public-tour", tourId], queryFn: () => api.catalogTour(tourId) });
  const dictionaries = useQuery({ queryKey: ["public-dictionaries"], queryFn: () => api.publicDictionaries() });
  const groupsQuery = useQuery({
    queryKey: ["booking-groups", tourId],
    queryFn: () => api.catalogGroups(tourId, 100),
    enabled: Boolean(groupId),
  });
  const guidesQuery = useQuery({
    queryKey: ["booking-guides", tourId, groupStartDate],
    queryFn: () => api.catalogGuides(tourId, groupStartDate),
    enabled: !groupId && Boolean(groupStartDate),
  });
  const tour = query.data;
  const medicalTypes = dictionaries.data?.medicalTypes ?? [];
  const selectedGroup = groupId ? (groupsQuery.data ?? []).find((group) => group.id === groupId) ?? null : null;
  const customSelection = !groupId && /^\d{4}-\d{2}-\d{2}$/.test(groupStartDate);
  const hasSelection = Boolean(selectedGroup || customSelection);

  const [tourists, setTourists] = useState<TouristForm[]>([emptyTourist()]);
  const [step, setStep] = useState(0);
  const [soloConfirmed, setSoloConfirmed] = useState(false);
  const [touched, setTouched] = useState<Record<number, Partial<Record<FieldKey, boolean>>>>({});
  const [attempted, setAttempted] = useState<Record<number, boolean>>({});
  const [serverErrors, setServerErrors] = useState<Record<number, FieldErrors>>({});
  const [globalError, setGlobalError] = useState<string | null>(null);
  const formTopRef = useRef<HTMLDivElement>(null);

  const maxCount = selectedGroup
    ? Math.max(1, Math.min(MAX_TOURISTS, selectedGroup.freeSeats))
    : MAX_TOURISTS;
  const count = tourists.length;
  const isSummary = step === count;
  const total = useMemo(() => (tour?.price ?? 0) * count, [tour, count]);
  const tourStartDate = useMemo(() => {
    if (selectedGroup) return dateInputInZone(selectedGroup.startDate, tour?.timezone);
    if (groupStartDate) return groupStartDate;
    return dateInputInZone(tour?.startDate, tour?.timezone);
  }, [selectedGroup, groupStartDate, tour?.startDate, tour?.timezone]);

  const goStep = (next: number, clearError = true) => {
    setStep(next);
    if (clearError) setGlobalError(null);
    window.setTimeout(() => {
      formTopRef.current?.scrollIntoView?.({ behavior: "smooth", block: "start" });
    }, 0);
  };

  const clampCount = (value: number) => {
    const integer = Number.isFinite(value) ? Math.trunc(value) : 1;
    return Math.max(1, Math.min(maxCount, integer));
  };

  const updateCount = (nextValue: number) => {
    const next = clampCount(nextValue);
    if (next === count) return;
    setGlobalError(null);
    if (next < count) {
      const removed = tourists.slice(next);
      if (removed.some(hasAnyData)
        && !window.confirm(`Удалить анкеты туристов ${next + 1}–${count}? Введённые данные будут потеряны.`)) {
        return;
      }
      setTourists((current) => current.slice(0, next));
      setTouched((current) => Object.fromEntries(
        Object.entries(current).filter(([key]) => Number(key) < next),
      ));
      setAttempted((current) => Object.fromEntries(
        Object.entries(current).filter(([key]) => Number(key) < next),
      ));
      setServerErrors((current) => Object.fromEntries(
        Object.entries(current).filter(([key]) => Number(key) < next),
      ));
      setStep((current) => {
        if (current >= count) return next;
        if (current >= next) return Math.max(0, next - 1);
        return current;
      });
    } else {
      const extra = next - count;
      setTourists((current) => [...current, ...Array.from({ length: extra }, emptyTourist)]);
      if (step >= count) {
        goStep(count, false);
      }
    }
  };

  const updateField = (index: number, key: FieldKey, value: string) => {
    setTourists((current) => current.map((item, itemIndex) => (
      itemIndex === index ? { ...item, [key]: value } : item
    )));
    setServerErrors((current) => {
      if (!current[index]?.[key]) return current;
      const nextIndexErrors = { ...current[index] };
      delete nextIndexErrors[key];
      return { ...current, [index]: nextIndexErrors };
    });
    setGlobalError(null);
  };

  const markTouched = (index: number, key: FieldKey) => {
    setTouched((current) => ({ ...current, [index]: { ...current[index], [key]: true } }));
  };

  const visibleError = (index: number, key: FieldKey): string | undefined => {
    const local = tourists[index] ? validateTourist(tourists[index], medicalTypes)[key] : undefined;
    const server = serverErrors[index]?.[key];
    if (server) return server;
    if (attempted[index] || touched[index]?.[key]) return local;
    return undefined;
  };

  const validateStep = (index: number): boolean => {
    setAttempted((current) => ({ ...current, [index]: true }));
    const errors = validateTourist(tourists[index], medicalTypes);
    if (Object.keys(errors).length > 0) {
      setGlobalError(`Турист ${index + 1}: проверьте выделенные поля`);
      return false;
    }
    return true;
  };

  const checkGlobalRules = (): boolean => {
    const hasUsername = tourists.some((item) => {
      const normalized = normalizeTelegramUsername(item.tgUsername);
      return Boolean(normalized) && !telegramUsernameError(item.tgUsername);
    });
    if (!hasUsername) {
      setGlobalError(
        "Укажите Telegram username хотя бы у одного туриста — иначе номер договора не сможет прийти в Telegram.",
      );
      return false;
    }
    if (!tourStartDate) {
      setGlobalError("Не выбрана дата начала тура — вернитесь к туру и выберите группу или дату.");
      return false;
    }
    if (customSelection && count === 1 && !soloConfirmed) {
      setGlobalError(
        "В группе должно быть минимум 2 человека. Выберите существующую группу на странице тура "
          + "или подтвердите создание группы для одного: если за 3 дня до старта никто не присоединится, тур будет отменён.",
      );
      return false;
    }
    const hasAdult = tourists.some((item) => {
      const age = ageOnDate(item.birthdate, tourStartDate);
      return age !== null && age >= 18;
    });
    if (!hasAdult) {
      setGlobalError(
        "В договоре должен быть хотя бы один совершеннолетний турист на дату начала тура "
        + `(${formatDate(tour?.startDate ?? null, tour?.timezone)}). Ребёнок без взрослого невозможен.`,
      );
      return false;
    }
    return true;
  };

  const handleNext = () => {
    if (step >= count) return;
    setGlobalError(null);
    if (!validateStep(step)) return;
    if (step < count - 1) {
      goStep(step + 1);
      return;
    }
    if (!checkGlobalRules()) return;
    goStep(count);
  };

  const submit = () => {
    if (!tour) return;
    const allErrors = tourists.map((item) => validateTourist(item, medicalTypes));
    setAttempted(() => Object.fromEntries(tourists.map((_, index) => [index, true])));
    const firstInvalid = allErrors.findIndex((errors) => Object.keys(errors).length > 0);
    if (firstInvalid >= 0) {
      setGlobalError(`Турист ${firstInvalid + 1}: проверьте выделенные поля`);
      goStep(firstInvalid, false);
      return;
    }
    if (!checkGlobalRules()) return;
    setServerErrors({});
    create.mutate();
  };

  const create = useMutation({
    mutationFn: async () => {
      if (!tour) throw new ApiError("Тур не загружен", 400);
      return api.createContract({
        tourId: tour.id,
        touristsCount: tourists.length,
        groupId: selectedGroup?.id ?? null,
        groupStartDate: customSelection ? groupStartDate : null,
        guideId: customSelection && guideId ? guideId : null,
        soloConfirmed: customSelection && tourists.length === 1 ? soloConfirmed : undefined,
        tourists: tourists.map((item) => ({
          fio: item.fio.trim().replace(/\s+/g, " "),
          phone: normalizedPhone11(item.phone),
          birthdate: item.birthdate,
          medicalType: Number(item.medicalType),
          email: item.email.trim() ? normalizeEmail(item.email) : null,
          tgUsername: item.tgUsername.trim() ? normalizeTelegramUsername(item.tgUsername) : null,
        })),
      });
    },
    onSuccess: (contract) => navigate(`/payment/${contract.id}`),
    onError: (error) => {
      if (!(error instanceof ApiError)) {
        setGlobalError("Не удалось создать заявку");
        return;
      }
      const mapped: Record<number, FieldErrors> = {};
      let firstIndex: number | null = null;
      let general = error.message;
      for (const [key, message] of Object.entries(error.fieldErrors ?? {})) {
        const match = /^tourists\[(\d+)\]\.([A-Za-z]+)$/.exec(key);
        if (match) {
          const index = Number(match[1]);
          const field = match[2] as FieldKey;
          mapped[index] = { ...mapped[index], [field]: message };
          if (firstIndex === null || index < firstIndex) firstIndex = index;
        } else if (key === "tourists") {
          general = message;
        }
      }
      setGlobalError(general);
      if (Object.keys(mapped).length > 0) {
        setServerErrors(mapped);
        const target = firstIndex ?? 0;
        setAttempted((current) => ({ ...current, [target]: true }));
        goStep(target, false);
      }
    },
  });

  if (query.isLoading || dictionaries.isLoading) {
    return <div className="public-state">Загружаем тур…</div>;
  }
  if (query.error || !tour) {
    return (
      <div className="public-state public-state--error">
        <p>{(query.error as Error | null)?.message ?? "Тур не найден"}</p>
        <Link className="btn btn--primary" to="/catalog">
          В каталог
        </Link>
      </div>
    );
  }
  if (dictionaries.error) {
    return (
      <div className="public-state public-state--error">
        <p>Не удалось загрузить справочник уровней здоровья. Обновите страницу.</p>
        <Link className="btn btn--primary" to={`/catalog/${tour.id}`}>
          Назад к туру
        </Link>
      </div>
    );
  }
  if (!hasSelection) {
    return (
      <div className="public-state">
        <p>Сначала выберите группу или свои даты на странице тура.</p>
        <Link className="btn btn--primary" to={`/catalog/${tour.id}`}>
          Выбрать даты
        </Link>
      </div>
    );
  }
  if (groupId && !groupsQuery.isLoading && !selectedGroup) {
    return (
      <div className="public-state public-state--error">
        <p>Выбранная группа недоступна. Выберите другую группу или свои даты.</p>
        <Link className="btn btn--primary" to={`/catalog/${tour.id}`}>
          К туру
        </Link>
      </div>
    );
  }
  if (selectedGroup && selectedGroup.freeSeats <= 0) {
    return (
      <div className="public-state">
        <p>В выбранной группе больше нет свободных мест.</p>
        <Link className="btn btn--primary" to={`/catalog/${tour.id}`}>
          Выбрать другую группу
        </Link>
      </div>
    );
  }

  const currentTourist = !isSummary ? tourists[step] : null;
  const medicalLabel = (code: string) => medicalTypes.find((option) => String(option.code) === code)?.label ?? "—";

  return (
    <div className="public-page">
      <nav className="public-breadcrumbs" aria-label="Хлебные крошки">
        <Link to="/catalog">Туры</Link>
        <span>/</span>
        <Link to={`/catalog/${tour.id}`}>{tour.name}</Link>
        <span>/</span>
        <span>Заявка</span>
      </nav>

      <div className="booking-grid">
        <section className="public-panel booking-form" ref={formTopRef}>
          <p className="public-kicker">Заявка на тур</p>
          <h1>{tour.name}</h1>
          <p className="public-muted">
            {selectedGroup ? (
              <>
                Группа «{selectedGroup.name}» ·{" "}
                {formatDateTimeWithMsk(selectedGroup.startDate, tour.timezone)} —{" "}
                {formatDateTimeWithMsk(selectedGroup.finishDate, tour.timezone)} · свободно мест: {selectedGroup.freeSeats}
              </>
            ) : (
              <>
                Свои даты: {groupStartDate} (время тура, {tour.timezone || "Europe/Samara"}), длительность {tour.durationDays} дн.
                {guideId
                  ? ` · Гид: ${(guidesQuery.data ?? []).find((guide) => guide.id === guideId)?.fio ?? "выбран"}`
                  : " · Гид: любой свободный"}
              </>
            )}
          </p>
          <p className="public-muted">
            <Link to={`/catalog/${tour.id}`}>← Изменить группу или даты</Link>
          </p>

          {globalError && (
            <div className="pub-alert" role="alert">
              {globalError}
            </div>
          )}

          <form
            onSubmit={(event: FormEvent) => {
              event.preventDefault();
              if (isSummary) submit();
              else handleNext();
            }}
          >
            <label className="pub-field">
              <span>Количество туристов</span>
              <div className="pub-stepper">
                <button
                  type="button"
                  className="pub-stepper__button"
                  aria-label="Уменьшить количество туристов"
                  onClick={() => updateCount(count - 1)}
                  disabled={count <= 1}
                >
                  −
                </button>
                <input
                  className="pub-input pub-stepper__input"
                  type="number"
                  min={1}
                  max={maxCount}
                  step={1}
                  inputMode="numeric"
                  value={count}
                  aria-label="Количество туристов"
                  onChange={(event) => {
                    const next = event.target.valueAsNumber;
                    if (Number.isNaN(next)) return;
                    updateCount(next);
                  }}
                  onBlur={() => updateCount(count)}
                />
                <button
                  type="button"
                  className="pub-stepper__button"
                  aria-label="Увеличить количество туристов"
                  onClick={() => updateCount(count + 1)}
                  disabled={count >= maxCount}
                >
                  +
                </button>
              </div>
              <small className="pub-hint">От 1 до {maxCount} человек. Для каждого туриста заполняется отдельная анкета.</small>
            </label>

            <ol className="booking-progress" aria-label="Шаги формы">
              {tourists.map((_, index) => {
                const state = index < step ? "done" : index === step ? "current" : "todo";
                return (
                  <li key={`progress-${index}`}>
                    <button
                      type="button"
                      className="booking-progress__step"
                      data-state={state}
                      aria-current={index === step ? "step" : undefined}
                      disabled={state !== "done"}
                      onClick={() => {
                        if (state === "done") goStep(index);
                      }}
                    >
                      <span className="booking-progress__dot" aria-hidden="true">{index + 1}</span>
                      Турист {index + 1}
                    </button>
                  </li>
                );
              })}
              <li>
                <button
                  type="button"
                  className="booking-progress__step"
                  data-state={isSummary ? "current" : "todo"}
                  aria-current={isSummary ? "step" : undefined}
                  disabled
                >
                  <span className="booking-progress__dot" aria-hidden="true">✓</span>
                  Итог
                </button>
              </li>
            </ol>

            {currentTourist && (
              <div className="booking-tourist-form">
                <h2 className="booking-tourist-form__title">Турист {step + 1} из {count}</h2>
                <div className="booking-tourist-grid">
                  <label className="pub-field pub-field--wide" htmlFor={`fio-${step}`}>
                    <span>ФИО</span>
                    <input
                      id={`fio-${step}`}
                      className="pub-input"
                      value={currentTourist.fio}
                      maxLength={50}
                      autoComplete="name"
                      placeholder="Иванов Иван Иванович"
                      aria-invalid={Boolean(visibleError(step, "fio"))}
                      aria-describedby={visibleError(step, "fio") ? `fio-error-${step}` : undefined}
                      onChange={(event) => updateField(step, "fio", filterPersonName(event.target.value))}
                      onBlur={() => markTouched(step, "fio")}
                    />
                    {visibleError(step, "fio") && (
                      <em className="pub-error" id={`fio-error-${step}`}>{visibleError(step, "fio")}</em>
                    )}
                  </label>

                  <label className="pub-field" htmlFor={`phone-${step}`}>
                    <span>Телефон</span>
                    <input
                      id={`phone-${step}`}
                      className="pub-input"
                      type="tel"
                      inputMode="tel"
                      autoComplete="tel"
                      placeholder="+7 (912) 345-67-89"
                      value={currentTourist.phone}
                      maxLength={20}
                      aria-invalid={Boolean(visibleError(step, "phone"))}
                      aria-describedby={visibleError(step, "phone") ? `phone-error-${step}` : undefined}
                      onChange={(event) => updateField(
                        step,
                        "phone",
                        event.target.value.replace(/[^0-9+()\-\s]/g, "").slice(0, 20),
                      )}
                      onBlur={() => markTouched(step, "phone")}
                    />
                    {visibleError(step, "phone") && (
                      <em className="pub-error" id={`phone-error-${step}`}>{visibleError(step, "phone")}</em>
                    )}
                  </label>

                  <label className="pub-field" htmlFor={`birthdate-${step}`}>
                    <span>Дата рождения</span>
                    <input
                      id={`birthdate-${step}`}
                      className="pub-input"
                      type="date"
                      min={minBirthdateInput()}
                      max={todayInput()}
                      value={currentTourist.birthdate}
                      aria-invalid={Boolean(visibleError(step, "birthdate"))}
                      aria-describedby={visibleError(step, "birthdate") ? `birthdate-error-${step}` : undefined}
                      onChange={(event) => updateField(step, "birthdate", event.target.value)}
                      onBlur={() => markTouched(step, "birthdate")}
                    />
                    {visibleError(step, "birthdate") && (
                      <em className="pub-error" id={`birthdate-error-${step}`}>{visibleError(step, "birthdate")}</em>
                    )}
                  </label>

                  <label className="pub-field" htmlFor={`medical-${step}`}>
                    <span>Здоровье</span>
                    <select
                      id={`medical-${step}`}
                      className="pub-input"
                      value={currentTourist.medicalType}
                      aria-invalid={Boolean(visibleError(step, "medicalType"))}
                      aria-describedby={visibleError(step, "medicalType") ? `medical-error-${step}` : undefined}
                      onChange={(event) => updateField(step, "medicalType", event.target.value)}
                      onBlur={() => markTouched(step, "medicalType")}
                    >
                      {medicalTypes.map((option) => (
                        <option key={option.code} value={String(option.code)}>{option.label}</option>
                      ))}
                    </select>
                    {visibleError(step, "medicalType") && (
                      <em className="pub-error" id={`medical-error-${step}`}>{visibleError(step, "medicalType")}</em>
                    )}
                  </label>

                  <label className="pub-field" htmlFor={`email-${step}`}>
                    <span>Email (необязательно)</span>
                    <input
                      id={`email-${step}`}
                      className="pub-input"
                      type="email"
                      inputMode="email"
                      autoComplete="email"
                      placeholder="name@example.ru"
                      value={currentTourist.email}
                      maxLength={100}
                      aria-invalid={Boolean(visibleError(step, "email"))}
                      aria-describedby={visibleError(step, "email") ? `email-error-${step}` : undefined}
                      onChange={(event) => updateField(
                        step,
                        "email",
                        event.target.value.replace(/\s+/g, "").slice(0, 100),
                      )}
                      onBlur={() => markTouched(step, "email")}
                    />
                    {visibleError(step, "email") && (
                      <em className="pub-error" id={`email-error-${step}`}>{visibleError(step, "email")}</em>
                    )}
                  </label>

                  <label className="pub-field" htmlFor={`tg-${step}`}>
                    <span>Telegram username (необязательно)</span>
                    <input
                      id={`tg-${step}`}
                      className="pub-input"
                      autoComplete="off"
                      placeholder="например, @ivan_petrov"
                      value={currentTourist.tgUsername}
                      maxLength={33}
                      aria-invalid={Boolean(visibleError(step, "tgUsername"))}
                      aria-describedby={visibleError(step, "tgUsername") ? `tg-error-${step}` : undefined}
                      onChange={(event) => updateField(
                        step,
                        "tgUsername",
                        event.target.value.replace(/[^A-Za-z0-9_@]/g, "").slice(0, 33),
                      )}
                      onBlur={() => markTouched(step, "tgUsername")}
                    />
                    {visibleError(step, "tgUsername") && (
                      <em className="pub-error" id={`tg-error-${step}`}>{visibleError(step, "tgUsername")}</em>
                    )}
                  </label>
                </div>
                <p className="booking-note">
                  Telegram username нужен хотя бы у одного туриста договора: после запуска бота и команды
                  {" "}<code>/start</code> номер договора и уведомления придут в Telegram. Номер также
                  показывается на странице подтверждения и отправляется на указанный email.
                </p>
              </div>
            )}

            {isSummary && (
              <div className="booking-summary-cards">
                <p className="public-muted">
                  Проверьте данные перед оформлением. Можно вернуться и исправить любую анкету.
                </p>
                {tourists.map((item, index) => (
                  <article className="booking-summary-card" key={`summary-${index}`}>
                    <div className="booking-summary-card__head">
                      <strong>Турист {index + 1}: {item.fio || "—"}</strong>
                      <button
                        type="button"
                        className="btn btn--subtle btn--sm"
                        onClick={() => goStep(index)}
                      >
                        Изменить
                      </button>
                    </div>
                    <dl>
                      <div>
                        <dt>Телефон</dt>
                        <dd>{item.phone ? formatPhone(normalizedPhone11(item.phone) || item.phone) : "—"}</dd>
                      </div>
                      <div>
                        <dt>Дата рождения</dt>
                        <dd>{item.birthdate || "—"}</dd>
                      </div>
                      <div>
                        <dt>Здоровье</dt>
                        <dd>{medicalLabel(item.medicalType)}</dd>
                      </div>
                      <div>
                        <dt>Email</dt>
                        <dd>{item.email || "—"}</dd>
                      </div>
                      <div>
                        <dt>Telegram</dt>
                        <dd>{item.tgUsername ? `@${normalizeTelegramUsername(item.tgUsername)}` : "—"}</dd>
                      </div>
                    </dl>
                  </article>
                ))}
              </div>
            )}

            {isSummary && customSelection && count === 1 && (
              <div className="pub-alert" role="note">
                <p>
                  Вы создаёте группу для одного человека. В группе должно быть минимум 2 человека:
                  если за 3 дня до старта никто не присоединится, группа будет отменена, а вы получите
                  уведомление в Telegram и на email. Можно также выбрать существующую группу на странице тура.
                </p>
                <label className="checkbox" style={{ marginTop: 8 }}>
                  <input
                    type="checkbox"
                    checked={soloConfirmed}
                    onChange={(event) => {
                      setSoloConfirmed(event.target.checked);
                      setGlobalError(null);
                    }}
                  />
                  Подтверждаю создание группы для одного
                </label>
              </div>
            )}

            <div className="booking-total">
              <span>Итого за {count} чел.</span>
              <strong>{formatMoney(total)}</strong>
            </div>

            <div className="booking-nav">
              <div className="booking-nav__group">
                {step > 0 && (
                  <button
                    type="button"
                    className="btn btn--subtle btn--md"
                    onClick={() => goStep(isSummary ? count - 1 : step - 1)}
                  >
                    Назад
                  </button>
                )}
                <a className="btn btn--subtle btn--md" href={BOT_URL} target="_blank" rel="noreferrer">
                  Запустить бота
                </a>
              </div>
              <div className="booking-nav__group">
                {isSummary ? (
                  <button className="btn btn--primary btn--md" type="submit" disabled={create.isPending}>
                    {create.isPending ? "Оформляем…" : "Оформить"}
                  </button>
                ) : (
                  <button className="btn btn--primary btn--md" type="button" onClick={handleNext}>
                    {step === count - 1 ? "Проверить" : "Далее"}
                  </button>
                )}
              </div>
            </div>
          </form>
        </section>

        <aside className="public-panel booking-summary">
          <div className="booking-summary__media">
            {tour.imageUrl && (
              <img
                src={tour.imageUrl}
                alt={tour.name}
                onError={(event) => {
                  event.currentTarget.style.display = "none";
                }}
              />
            )}
          </div>
          <h2>Кратко</h2>
          <dl className="summary-list">
            <div>
              <dt>Цена за человека</dt>
              <dd>{formatMoney(tour.price)}</dd>
            </div>
            <div>
              <dt>Туристов</dt>
              <dd>{count}</dd>
            </div>
            <div>
              <dt>Свободно мест</dt>
              <dd>{selectedGroup ? selectedGroup.freeSeats : "—"}</dd>
            </div>
            <div className="summary-list__total">
              <dt>К оплате</dt>
              <dd>{formatMoney(total)}</dd>
            </div>
          </dl>
          <p className="public-muted">
            Цена и номер договора рассчитываются на сервере. Оплата на следующем шаге — демонстрационная.
          </p>
        </aside>
      </div>
    </div>
  );
}
