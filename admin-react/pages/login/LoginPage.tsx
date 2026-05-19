import { FormEvent, useState } from "react";
import { LogIn, ShieldCheck } from "lucide-react";
import { Navigate, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../../auth/AuthProvider";

interface LoginLocationState {
  from?: {
    pathname?: string;
  };
}

export function LoginPage(): JSX.Element {
  const { isAuthenticated, login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [email, setEmail] = useState("admin@example.com");
  const [password, setPassword] = useState("");
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  if (isAuthenticated) {
    return <Navigate replace to="/dashboard" />;
  }

  const handleSubmit = async (event: FormEvent<HTMLFormElement>): Promise<void> => {
    event.preventDefault();
    setErrorMessage(null);
    setIsSubmitting(true);

    try {
      await login({ email, password });
      const state = location.state as LoginLocationState | null;
      navigate(state?.from?.pathname ?? "/dashboard", { replace: true });
    } catch (error: unknown) {
      const message = error instanceof Error ? error.message : "로그인에 실패했습니다.";
      setErrorMessage(message);
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <main className="login-page">
      <section className="login-card">
        <div className="login-mark">
          <ShieldCheck size={28} />
        </div>
        <p className="eyebrow">Meeting Flow Admin</p>
        <h1>관리자 로그인</h1>
        <p className="login-copy">관리자 권한이 있는 계정으로만 운영 콘솔에 접근할 수 있습니다.</p>
        <form className="form-stack" onSubmit={handleSubmit}>
          <label>
            관리자 이메일
            <input
              autoComplete="email"
              name="email"
              required
              type="email"
              value={email}
              onChange={(event): void => setEmail(event.target.value)}
            />
          </label>
          <label>
            비밀번호
            <input
              autoComplete="current-password"
              name="password"
              required
              type="password"
              value={password}
              onChange={(event): void => setPassword(event.target.value)}
            />
          </label>
          {errorMessage ? <p className="form-error">{errorMessage}</p> : null}
          <button className="primary-button full-width" disabled={isSubmitting} type="submit">
            <LogIn size={18} />
            {isSubmitting ? "확인 중" : "관리자 로그인"}
          </button>
        </form>
      </section>
    </main>
  );
}
