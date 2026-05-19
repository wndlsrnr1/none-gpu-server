import { FormEvent, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useCreateAdminUser } from "../../../hooks/useAdminUsers";
import { AdminUserCreateRequest } from "../../../types";

export function UserCreatePage(): JSX.Element {
  const navigate = useNavigate();
  const createUser = useCreateAdminUser();
  const [values, setValues] = useState<AdminUserCreateRequest>({
    email: "",
    username: "",
    password: ""
  });

  const handleSubmit = async (event: FormEvent<HTMLFormElement>): Promise<void> => {
    event.preventDefault();
    const user = await createUser.mutateAsync(values);
    navigate(`/users/${user.id}`);
  };

  return (
    <section className="page">
      <header className="page-header">
        <div>
          <p className="eyebrow">관리자 계정 생성</p>
          <h1>사용자 생성</h1>
        </div>
        <Link className="ghost-button" to="/users">목록으로</Link>
      </header>
      <section className="content-card narrow-card">
        <form className="form-stack" onSubmit={handleSubmit}>
          <label>
            이메일
            <input
              autoComplete="email"
              required
              type="email"
              value={values.email}
              onChange={(event): void => setValues((current): AdminUserCreateRequest => ({ ...current, email: event.target.value }))}
            />
          </label>
          <label>
            사용자명
            <input
              required
              value={values.username}
              onChange={(event): void => setValues((current): AdminUserCreateRequest => ({ ...current, username: event.target.value }))}
            />
          </label>
          <label>
            비밀번호
            <input
              autoComplete="new-password"
              required
              type="password"
              value={values.password}
              onChange={(event): void => setValues((current): AdminUserCreateRequest => ({ ...current, password: event.target.value }))}
            />
          </label>
          <div className="form-actions">
            <Link className="ghost-button" to="/users">취소</Link>
            <button className="primary-button" type="submit">사용자 생성</button>
          </div>
        </form>
      </section>
    </section>
  );
}
