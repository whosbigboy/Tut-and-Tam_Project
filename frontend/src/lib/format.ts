export const MONTHS = [
  "января",
  "февраля",
  "марта",
  "апреля",
  "мая",
  "июня",
  "июля",
  "августа",
  "сентября",
  "октября",
  "ноября",
  "декабря",
];

function zonedParts(value: string, timeZone: string): Record<string, string> | null {
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return null;
  try {
    const parts = new Intl.DateTimeFormat("en-GB", {
      timeZone,
      day: "2-digit",
      month: "2-digit",
      year: "numeric",
      hour: "2-digit",
      minute: "2-digit",
      hour12: false,
    }).formatToParts(date);
    return Object.fromEntries(parts.map((part) => [part.type, part.value]));
  } catch {
    return null;
  }
}

export function formatDate(value: string | null | undefined, timeZone?: string | null): string {
  if (!value) return "—";
  if (timeZone) {
    const parts = zonedParts(value, timeZone);
    if (parts) return `${parts.day}.${parts.month}.${parts.year}`;
  }
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return "—";
  return `${String(date.getDate()).padStart(2, "0")}.${String(date.getMonth() + 1).padStart(2, "0")}.${date.getFullYear()}`;
}

export function formatDateTime(value: string | null | undefined, timeZone?: string | null): string {
  if (!value) return "—";
  if (timeZone) {
    const parts = zonedParts(value, timeZone);
    if (parts) return `${parts.day}.${parts.month}.${parts.year}, ${parts.hour}:${parts.minute}`;
  }
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return "—";
  return `${formatDate(value)}, ${String(date.getHours()).padStart(2, "0")}:${String(date.getMinutes()).padStart(2, "0")}`;
}

/** Время в часовом поясе тура, затем время по Москве в скобках. */
export function formatDateTimeWithMsk(value: string | null | undefined, timeZone?: string | null): string {
  if (!value) return "—";
  const local = formatDateTime(value, timeZone || "Europe/Samara");
  const msk = formatDateTime(value, "Europe/Moscow");
  return `${local} (${msk} МСК)`;
}

export function formatTimeWithMsk(value: string | null | undefined, timeZone?: string | null): string {
  const localParts = value ? zonedParts(value, timeZone || "Europe/Samara") : null;
  const mskParts = value ? zonedParts(value, "Europe/Moscow") : null;
  if (!localParts || !mskParts) return "—";
  return `${localParts.hour}:${localParts.minute} (${mskParts.hour}:${mskParts.minute} МСК)`;
}

export function formatDay(value: string | null | undefined): string {
  if (!value) return "—";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return "—";
  return `${date.getDate()} ${MONTHS[date.getMonth()]}`;
}

export function formatMoney(value: number | null | undefined): string {
  if (value === null || value === undefined) return "—";
  return `${new Intl.NumberFormat("ru-RU", { maximumFractionDigits: 0 }).format(value)} ₽`;
}

/** ISO-строка -> значение для <input type="datetime-local"> (локальное время). */
export function toLocalInput(value: string | null | undefined): string {
  if (!value) return "";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return "";
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

/** Значение datetime-local -> ISO-строка UTC. */
export function fromLocalInput(value: string): string | null {
  if (!value) return null;
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? null : date.toISOString();
}

/** ISO-строка -> значение datetime-local в часовом поясе тура. */
export function toZonedLocalInput(value: string | null | undefined, timeZone?: string | null): string {
  if (!value) return "";
  const parts = zonedParts(value, timeZone || "Europe/Samara");
  if (!parts) return "";
  return `${parts.year}-${parts.month}-${parts.day}T${parts.hour}:${parts.minute}`;
}

/** Значение datetime-local (время тура) -> ISO-строка UTC. */
export function fromZonedLocalInput(value: string, timeZone?: string | null): string | null {
  const match = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})$/.exec(value);
  if (!match) return null;
  const [, y, mo, d, h, mi] = match;
  const target = Date.UTC(Number(y), Number(mo) - 1, Number(d), Number(h), Number(mi));
  let ts = target;
  for (let i = 0; i < 2; i += 1) {
    const parts = zonedParts(new Date(ts).toISOString(), timeZone || "Europe/Samara");
    if (!parts) return null;
    const asUTC = Date.UTC(
      Number(parts.year),
      Number(parts.month) - 1,
      Number(parts.day),
      Number(parts.hour) % 24,
      Number(parts.minute),
    );
    ts += target - asUTC;
  }
  return new Date(ts).toISOString();
}

export function todayIso(): string {
  return new Date().toISOString().slice(0, 10);
}

export function daysUntil(value: string | null | undefined): number | null {
  if (!value) return null;
  const diff = new Date(value).getTime() - Date.now();
  return Math.ceil(diff / 86_400_000);
}

export function initials(fio: string | null | undefined): string {
  if (!fio) return "—";
  return fio
    .split(/\s+/)
    .slice(0, 2)
    .map((part) => part.charAt(0).toUpperCase())
    .join("");
}

export function plural(count: number, one: string, few: string, many: string): string {
  const mod10 = count % 10;
  const mod100 = count % 100;
  if (mod10 === 1 && mod100 !== 11) return one;
  if (mod10 >= 2 && mod10 <= 4 && (mod100 < 10 || mod100 >= 20)) return few;
  return many;
}
