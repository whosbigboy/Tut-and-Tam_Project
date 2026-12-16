/** Общие правила валидации форм. Все фильтры ввода — здесь, чтобы правила не расходились. */

export const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[A-Za-zА-Яа-яЁё]{2,}$/;
export const PERSON_NAME_RE = /^[A-Za-zА-Яа-яЁё]+(?:[ '\-][A-Za-zА-Яа-яЁё]+)*$/;
export const TELEGRAM_USERNAME_RE = /^[A-Za-z0-9_]{5,32}$/;
export const CONTRACT_NUMBER_RE = /^TT-\d{4}-[A-HJ-NP-Z2-9]{6}$/;
export const TEXT_NAME_RE = /^[A-Za-zА-Яа-яЁё0-9№«»"'().,+\-:!?/ ]{2,100}$/;

export const PHONE_DIGITS = 10;
export const TRIP_MAX_DAYS = 14;
export const PRICE_MIN = 1000;
export const PRICE_MAX = 10_000_000;
export const CAPACITY_MIN = 1;
export const CAPACITY_MAX = 10;

export function onlyDigits(value: string): string {
  return value.replace(/\D+/g, "");
}

/** Оставляет в строке только цифры: ввод букв в числовые поля блокируется. */
export function filterDigits(value: string, max = 12): string {
  return onlyDigits(value).slice(0, max);
}

/** Маска +7 (XXX) XXX-XX-XX. Храним только национальные 10 цифр. */
export function formatPhone(value: string): string {
  let digits = onlyDigits(value);
  if (!digits) return "";
  if (digits.startsWith("8")) digits = `7${digits.slice(1)}`;
  if (!digits.startsWith("7")) digits = `7${digits}`;
  digits = digits.slice(0, 11);
  const national = digits.slice(1);
  let result = "+7";
  if (national.length > 0) result += ` (${national.slice(0, 3)}`;
  if (national.length >= 3) result += ")";
  if (national.length > 3) result += ` ${national.slice(3, 6)}`;
  if (national.length > 6) result += `-${national.slice(6, 8)}`;
  if (national.length > 8) result += `-${national.slice(8, 10)}`;
  return result;
}

/** Национальная часть номера без +7 — именно её хранит бэкенд. */
export function phoneDigits(value: string): string {
  const digits = onlyDigits(value);
  if (digits.startsWith("8")) return digits.slice(1, 11);
  if (digits.startsWith("7")) return digits.slice(1, 11);
  return digits.slice(0, PHONE_DIGITS);
}

export function isValidPhone(value: string): boolean {
  return new RegExp(`^\\d{${PHONE_DIGITS}}$`).test(phoneDigits(value));
}

/** Нормализует ввод к 11 цифрам 7XXXXXXXXXX (как хранит сервер). */
export function normalizedPhone11(value: string): string {
  const digits = onlyDigits(value);
  if (digits.length === 11 && digits.startsWith("8")) return `7${digits.slice(1)}`;
  if (digits.length === 11 && digits.startsWith("7")) return digits;
  if (digits.length === 10) return `7${digits}`;
  return "";
}

/** Проверка телефона в публичной анкете; сообщение показывается под полем. */
export function bookingPhoneError(value: string): string | null {
  const raw = value.trim();
  if (!raw) return "Укажите телефон";
  if (/[^0-9+()\-\s]/.test(raw)) {
    return "Телефон: только цифры, пробелы, скобки, дефис и +";
  }
  if (!normalizedPhone11(raw)) {
    return "Телефон: укажите 11 цифр, например +7 (912) 345-67-89";
  }
  return null;
}

export function normalizeEmail(value: string): string {
  return value.replace(/\s+/g, "").toLowerCase();
}

export function isValidEmail(value: string): boolean {
  return EMAIL_RE.test(normalizeEmail(value));
}

/** Telegram username вводится с @ или без; храним без @ и в нижнем регистре. */
export function normalizeTelegramUsername(value: string): string {
  return value.trim().replace(/\s+/g, "").replace(/^@+/, "").toLowerCase();
}

export function telegramUsernameError(value: string): string | null {
  const normalized = normalizeTelegramUsername(value);
  if (!TELEGRAM_USERNAME_RE.test(normalized)) {
    return "Telegram username: 5–32 символа, латиница, цифры и «_», например @ivan_petrov";
  }
  return null;
}

/** Блокирует цифры и спецсимволы в ФИО, сохраняя кириллицу, латиницу, пробел, дефис и апостроф. */
export function filterPersonName(value: string): string {
  return value.replace(/[^A-Za-zА-Яа-яЁё '\-]/g, "").replace(/\s{2,}/g, " ").slice(0, 50);
}

export function isValidPersonName(value: string): boolean {
  const trimmed = value.trim();
  return trimmed.length >= 2 && trimmed.length <= 50 && PERSON_NAME_RE.test(trimmed);
}

/** Названия туров и групп: буквы, цифры, пробел и базовая пунктуация. */
export function filterTitle(value: string, max = 100): string {
  return value.replace(/[^A-Za-zА-Яа-яЁё0-9№«»"'().,+\-:!?/ ]/g, "").slice(0, max);
}

export function isValidTitle(value: string, min = 2, max = 100): boolean {
  const trimmed = value.trim();
  return trimmed.length >= min && trimmed.length <= max && TEXT_NAME_RE.test(trimmed);
}

export function filterFreeText(value: string, max: number): string {
  return value.slice(0, max);
}

export function formatThousands(value: string): string {
  const digits = onlyDigits(value);
  if (!digits) return "";
  return digits.replace(/\B(?=(\d{3})+(?!\d))/g, " ");
}

export function parseBoundedInt(value: string, min: number, max: number): number | null {
  const digits = onlyDigits(value);
  if (!digits) return null;
  const parsed = Number(digits);
  if (!Number.isSafeInteger(parsed) || parsed < min || parsed > max) return null;
  return parsed;
}

export function todayInput(): string {
  const now = new Date();
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
}

function parseYmd(value: string): Date | null {
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(value);
  if (!match) return null;
  const date = new Date(Number(match[1]), Number(match[2]) - 1, Number(match[3]));
  if (
    date.getFullYear() !== Number(match[1])
    || date.getMonth() !== Number(match[2]) - 1
    || date.getDate() !== Number(match[3])
  ) {
    return null;
  }
  return date;
}

/** Самая ранняя допустимая дата рождения: ровно 120 лет назад. */
export function minBirthdateInput(): string {
  const now = new Date();
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${now.getFullYear() - 120}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
}

export function birthdateError(value: string): string | null {
  if (!value.trim()) return "Укажите дату рождения";
  const date = parseYmd(value);
  if (!date) return "Некорректная дата рождения";
  const today = parseYmd(todayInput())!;
  if (date.getTime() > today.getTime()) return "Дата рождения не может быть в будущем";
  if (date.getTime() < parseYmd(minBirthdateInput())!.getTime()) {
    return "Возраст не может превышать 120 лет";
  }
  return null;
}

/** Возраст (полных лет) на указанную дату YYYY-MM-DD. */
export function ageOnDate(birth: string, onDate: string): number | null {
  const birthDate = parseYmd(birth);
  const target = parseYmd(onDate);
  if (!birthDate || !target) return null;
  let age = target.getFullYear() - birthDate.getFullYear();
  const beforeBirthday = target.getMonth() < birthDate.getMonth()
    || (target.getMonth() === birthDate.getMonth() && target.getDate() < birthDate.getDate());
  if (beforeBirthday) age -= 1;
  return age;
}

/** Дата ISO-момента в календаре указанного часового пояса (YYYY-MM-DD). */
export function dateInputInZone(iso: string | null | undefined, timeZone: string | null | undefined): string {
  if (!iso) return "";
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return "";
  try {
    return new Intl.DateTimeFormat("en-CA", {
      timeZone: timeZone || "Europe/Samara",
      year: "numeric",
      month: "2-digit",
      day: "2-digit",
    }).format(date);
  } catch {
    return new Intl.DateTimeFormat("en-CA", {
      timeZone: "Europe/Samara",
      year: "numeric",
      month: "2-digit",
      day: "2-digit",
    }).format(date);
  }
}

/** Совместимый алиас для старых вызовов. */
export function moscowDateInput(iso: string | null | undefined): string {
  return dateInputInZone(iso, "Europe/Moscow");
}

export function dateDiffDays(start: string, finish: string): number | null {
  if (!start || !finish) return null;
  const from = new Date(start).getTime();
  const to = new Date(finish).getTime();
  if (Number.isNaN(from) || Number.isNaN(to)) return null;
  return Math.round((to - from) / 86_400_000);
}

/** Проверка дат поездки: начало не раньше сегодня, окончание не раньше начала, не дольше 14 дней. */
export function tripDateError(start: string, finish: string, options: { allowPastStart?: boolean } = {}): string | null {
  if (!start) return "Укажите дату начала";
  if (!finish) return "Укажите дату окончания";
  const startDate = new Date(start).getTime();
  const finishDate = new Date(finish).getTime();
  if (Number.isNaN(startDate) || Number.isNaN(finishDate)) return "Некорректная дата";
  const today = new Date(`${todayInput()}T00:00:00`).getTime();
  if (!options.allowPastStart && startDate < today) return "Дата начала не может быть раньше сегодняшней";
  if (finishDate < startDate) return "Дата окончания не может быть раньше даты начала";
  const days = Math.round((finishDate - startDate) / 86_400_000);
  if (days > TRIP_MAX_DAYS) return `Максимальная длительность — ${TRIP_MAX_DAYS} дней`;
  return null;
}

export function requiredTextError(value: string, message = "Заполните поле"): string | null {
  return value.trim() ? null : message;
}
