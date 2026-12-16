import { useState, type FormEvent } from "react";
import { Link, useNavigate } from "react-router-dom";
import { api, ApiError } from "../api/client";
import { useAuth } from "../auth/AuthContext";
import { Button, Field, TextInput } from "../components/ui";
import { isValidEmail, normalizeEmail } from "../lib/validation";

export function LoginPage() {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [touched, setTouched] = useState<Record<string, boolean>>({});
  const [attempted, setAttempted] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const { login } = useAuth();
  const navigate = useNavigate();

  const fieldErrors: Record<string, string> = {};
  if (!isValidEmail(email)) fieldErrors.email = "Почта: name@domain.tld";
  if (password.length < 6 || password.length > 72 || /\s/.test(password)) {
    fieldErrors.password = "Пароль: 6–72 символа, без пробелов";
  }
  const showError = (field: string) => (touched[field] || attempted ? fieldErrors[field] : undefined);

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    setError(null);
    if (Object.keys(fieldErrors).length > 0) {
      setAttempted(true);
      return;
    }
    setBusy(true);
    try {
      const response = await api.loginManager(normalizeEmail(email), password);
      if (!response.authenticated) {
        setError("Неверная почта или пароль менеджера");
        return;
      }
      login(response);
      navigate("/", { replace: true });
    } catch (caught) {
      setError(caught instanceof ApiError ? caught.message : "Не удалось войти");
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="login">
      <aside className="login__aside">
        <div>
          <div className="login__brand">
            <svg viewBox="0 0 64 64" width="42" height="42" aria-hidden="true">
              <rect width="64" height="64" rx="14" fill="#f4ede1" opacity="0.14" />
              <path d="M10 44 L26 20 L36 34 L43 25 L54 44 Z" fill="#e9d8b6" />
              <circle cx="45" cy="18" r="5" fill="#e2703a" />
            </svg>
            <div>
              <p className="brand__name" style={{ color: "#f7efdf" }}>Тут-И-Там</p>
              <p className="brand__sub">туроператор</p>
            </div>
          </div>
          <h1 className="login__title">
            Экспедиции
            <br />
            под контролем
          </h1>
          <div className="login__orbit" aria-hidden="true">
            <span className="login__sun" />
          </div>
        </div>
        <svg className="login__mountains" viewBox="0 0 600 180" preserveAspectRatio="none" aria-hidden="true">
          <path d="M0 180 L110 74 L180 132 L268 34 L360 140 L430 92 L520 180Z" fill="rgba(233,216,182,0.16)" />
          <path d="M0 180 L90 118 L170 152 L262 78 L350 160 L446 112 L600 180Z" fill="rgba(233,216,182,0.28)" />
        </svg>
      </aside>

      <div className="login__form-wrap">
        <div className="login__card">
          <h1>Вход в кабинет</h1>

          {error && <div className="login__error" role="alert">{error}</div>}

          <form className="login__form" onSubmit={submit} noValidate>
            <Field label="Почта" error={showError("email")}>
              <TextInput
                type="email"
                inputMode="email"
                autoComplete="username"
                maxLength={100}
                value={email}
                aria-invalid={Boolean(showError("email"))}
                onChange={(event) => setEmail(event.target.value.replace(/\s+/g, ""))}
                onBlur={() => {
                  setTouched((current) => ({ ...current, email: true }));
                  setEmail((current) => normalizeEmail(current));
                }}
              />
            </Field>
            <Field label="Пароль" error={showError("password")}>
              <TextInput
                type="password"
                autoComplete="current-password"
                maxLength={72}
                value={password}
                aria-invalid={Boolean(showError("password"))}
                onChange={(event) => setPassword(event.target.value)}
                onBlur={() => setTouched((current) => ({ ...current, password: true }))}
              />
            </Field>
            <Button type="submit" disabled={busy || Object.keys(fieldErrors).length > 0}>
              {busy ? "Входим…" : "Войти"}
            </Button>
          </form>
          <p className="public-muted" style={{ marginTop: 18, textAlign: "center" }}>
            <Link to="/catalog">Смотреть каталог туров без входа</Link>
          </p>
        </div>
      </div>
    </div>
  );
}
