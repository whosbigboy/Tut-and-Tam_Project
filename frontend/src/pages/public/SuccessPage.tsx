import { useState } from "react";
import { Link, useParams } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { api } from "../../api/client";
import { formatMoney } from "../../lib/format";
import { BOT_URL } from "./PublicLayout";

export function SuccessPage() {
  const { contractId = "" } = useParams();
  const query = useQuery({ queryKey: ["contract", contractId], queryFn: () => api.contract(contractId) });
  const contract = query.data;
  const [copied, setCopied] = useState(false);

  const copyNumber = async () => {
    if (!contract) return;
    try {
      await navigator.clipboard.writeText(contract.contractNumber);
      setCopied(true);
      window.setTimeout(() => setCopied(false), 2000);
    } catch {
      setCopied(false);
    }
  };

  if (query.isLoading) return <div className="public-state">Загружаем договор…</div>;
  if (query.error || !contract) {
    return (
      <div className="public-state public-state--error">
        <p>{(query.error as Error | null)?.message ?? "Договор не найден"}</p>
        <Link className="btn btn--primary" to="/catalog">
          В каталог
        </Link>
      </div>
    );
  }

  return (
    <div className="public-page success-page">
      <div className="success-card">
        <span className="success-card__icon" aria-hidden="true">
          ✓
        </span>
        <p className="public-kicker">Оплата прошла</p>
        <h1>Заявка оформлена</h1>
        <p className="success-card__lead">
          Номер договора отправлен на email и сохранён на этой странице. Telegram-бот пришлёт его после
          запуска и команды /start.
        </p>

        <div className="success-number">
          <span>Номер договора</span>
          <strong>{contract.contractNumber}</strong>
          <button type="button" className="btn btn--subtle btn--sm" onClick={copyNumber}>
            {copied ? "Скопировано" : "Скопировать"}
          </button>
        </div>

        <dl className="summary-list success-summary">
          <div>
            <dt>Тур</dt>
            <dd>{contract.tourName}</dd>
          </div>
          <div>
            <dt>Туристов</dt>
            <dd>{contract.touristsCount}</dd>
          </div>
          <div>
            <dt>Сумма</dt>
            <dd>{formatMoney(contract.totalPrice)}</dd>
          </div>
          <div>
            <dt>Статус</dt>
            <dd>{contract.statusLabel}</dd>
          </div>
        </dl>

        {contract.notificationSentAt ? (
          <p className="public-muted">Сообщение отправлено в Telegram.</p>
        ) : (
          <p className="public-muted">
            Если сообщение не пришло, запустите бота — менеджер сможет отправить договор повторно из раздела
            «Договоры».
          </p>
        )}

        <div className="booking-actions">
          <a className="btn btn--primary btn--md" href={BOT_URL} target="_blank" rel="noreferrer">
            Запустить бота
          </a>
          <Link className="btn btn--subtle btn--md" to="/catalog">
            Выбрать ещё тур
          </Link>
        </div>
      </div>
    </div>
  );
}
