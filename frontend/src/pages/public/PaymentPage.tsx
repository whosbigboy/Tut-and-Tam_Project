import { Link, useNavigate, useParams } from "react-router-dom";
import { useMutation, useQuery } from "@tanstack/react-query";
import { api, ApiError } from "../../api/client";
import { formatDate, formatMoney } from "../../lib/format";

export function PaymentPage() {
  const { contractId = "" } = useParams();
  const navigate = useNavigate();
  const query = useQuery({ queryKey: ["contract", contractId], queryFn: () => api.contract(contractId) });
  const contract = query.data;

  const pay = useMutation({
    mutationFn: () => api.payContract(contractId),
    onSuccess: () => navigate(`/success/${contractId}`, { replace: true }),
  });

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

  const paid = contract.status === "PAID";

  return (
    <div className="public-page payment-page">
      <nav className="public-breadcrumbs" aria-label="Хлебные крошки">
        <Link to="/catalog">Туры</Link>
        <span>/</span>
        <span>Оплата</span>
      </nav>

      <div className="payment-card">
        <p className="public-kicker">Договор {contract.contractNumber}</p>
        <h1>{paid ? "Договор уже оплачен" : "Оплата заявки"}</h1>
        <p className="public-muted">
          {contract.tourName} · {formatDate(contract.startDate)} — {formatDate(contract.finishDate)}
        </p>

        <div className="payment-summary">
          <div>
            <span>Туристов</span>
            <strong>{contract.touristsCount}</strong>
          </div>
          <div>
            <span>Статус</span>
            <strong>{contract.statusLabel}</strong>
          </div>
          <div className="payment-summary__total">
            <span>К оплате</span>
            <strong>{formatMoney(contract.totalPrice)}</strong>
          </div>
        </div>

        <h2>Туристы</h2>
        <ul className="payment-tourists">
          {contract.tourists.map((tourist) => (
            <li key={`${tourist.position}-${tourist.fullName}`}>
              <span>{tourist.position}.</span> {tourist.fullName}
            </li>
          ))}
        </ul>

        {pay.error && (
          <div className="pub-alert" role="alert">
            {pay.error instanceof ApiError ? pay.error.message : "Не удалось провести оплату"}
          </div>
        )}

        <div className="booking-actions">
          {paid ? (
            <Link className="btn btn--primary btn--md" to={`/success/${contract.id}`}>
              К договору
            </Link>
          ) : (
            <button className="btn btn--primary btn--md" onClick={() => pay.mutate()} disabled={pay.isPending}>
              {pay.isPending ? "Оплачиваем…" : "Оплатить"}
            </button>
          )}
          <Link className="btn btn--subtle btn--md" to={`/catalog/${contract.tourId}`}>
            Вернуться к туру
          </Link>
        </div>
        <p className="public-muted payment-note">
          Это демонстрационная оплата: реальные деньги не списываются. После успешной оплаты номер договора
          придёт в Telegram и останется на сайте.
        </p>
      </div>
    </div>
  );
}
