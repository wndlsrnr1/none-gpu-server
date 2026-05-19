import { FormEvent, useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { NOTICE_AUDIENCE_LABELS } from "../../../constants";
import { useActiveNoticeCategories, useAdminNotice, useCreateNotice, useUpdateNotice } from "../../../hooks/useAdminNotices";
import { NoticeAudience, NoticeCategory, NoticeCreateRequest, NoticeFormValues, NoticeUpdateRequest } from "../../../types";

interface NoticeFormProps {
  mode: "create" | "edit";
  noticeId: string;
}

const DEFAULT_VALUES: NoticeFormValues = {
  title: "",
  summary: "",
  content: "",
  category: "",
  categoryId: "",
  audience: "ALL",
  isPinned: false,
  isNew: false,
  publishedAt: ""
};

function splitContentLines(content: string): Array<string> {
  return content
    .split("\n")
    .map((line: string): string => line.trim())
    .filter((line: string): boolean => line.length > 0);
}

function nullableNumber(value: string): number | null {
  if (!value.trim()) {
    return null;
  }

  return Number(value);
}

function nullableString(value: string): string | null {
  return value.trim() ? value.trim() : null;
}

function toCreateRequest(values: NoticeFormValues): NoticeCreateRequest {
  return {
    title: values.title,
    summary: values.summary,
    content: splitContentLines(values.content),
    categoryId: nullableNumber(values.categoryId),
    category: nullableString(values.category),
    audience: values.audience,
    isPinned: values.isPinned,
    isNew: values.isNew,
    publishedAt: nullableString(values.publishedAt)
  };
}

function toUpdateRequest(values: NoticeFormValues): NoticeUpdateRequest {
  return toCreateRequest(values);
}

export function NoticeForm({ mode, noticeId }: NoticeFormProps): JSX.Element {
  const navigate = useNavigate();
  const noticeQuery = useAdminNotice(noticeId);
  const categoriesQuery = useActiveNoticeCategories();
  const createNotice = useCreateNotice();
  const updateNotice = useUpdateNotice(noticeId);
  const [values, setValues] = useState<NoticeFormValues>(DEFAULT_VALUES);
  const isEditMode = mode === "edit";
  const categories = categoriesQuery.data?.results ?? [];
  const selectedCategoryId = values.categoryId.trim();
  const hasSelectedCategory = categories.some((category: NoticeCategory): boolean => (
    String(category.id) === selectedCategoryId
  ));

  useEffect((): void => {
    if (isEditMode && noticeQuery.data) {
      setValues({
        title: noticeQuery.data.title,
        summary: noticeQuery.data.summary,
        content: noticeQuery.data.content.join("\n"),
        category: noticeQuery.data.category ?? "",
        categoryId: noticeQuery.data.categoryId === null ? "" : String(noticeQuery.data.categoryId),
        audience: noticeQuery.data.audience,
        isPinned: noticeQuery.data.isPinned,
        isNew: noticeQuery.data.isNew,
        publishedAt: noticeQuery.data.publishedAt ?? ""
      });
    }
  }, [isEditMode, noticeQuery.data]);

  const submitNotice = async (event: FormEvent<HTMLFormElement>): Promise<void> => {
    event.preventDefault();

    if (isEditMode) {
      await updateNotice.mutateAsync(toUpdateRequest(values));
      navigate(`/notices/${noticeId}`);
      return;
    }

    await createNotice.mutateAsync(toCreateRequest(values));
    navigate("/notices");
  };

  const changeCategory = (categoryId: string): void => {
    const selectedCategory = categories.find((category: NoticeCategory): boolean => String(category.id) === categoryId);
    setValues((current): NoticeFormValues => ({
      ...current,
      categoryId,
      category: selectedCategory?.code ?? ""
    }));
  };

  return (
    <form className="form-grid" onSubmit={submitNotice}>
      <label>
        대상
        <select
          value={values.audience}
          onChange={(event): void => setValues((current): NoticeFormValues => ({
            ...current,
            audience: event.target.value as NoticeAudience
          }))}
        >
          <option value="ALL">{NOTICE_AUDIENCE_LABELS.ALL}</option>
          <option value="USER">{NOTICE_AUDIENCE_LABELS.USER}</option>
          <option value="ADMIN">{NOTICE_AUDIENCE_LABELS.ADMIN}</option>
        </select>
      </label>
      <label className="full-span">
        제목
        <input
          required
          value={values.title}
          onChange={(event): void => setValues((current): NoticeFormValues => ({ ...current, title: event.target.value }))}
        />
      </label>
      <label className="full-span">
        요약
        <input
          required
          value={values.summary}
          onChange={(event): void => setValues((current): NoticeFormValues => ({ ...current, summary: event.target.value }))}
        />
      </label>
      <label className="full-span">
        본문
        <textarea
          required
          rows={8}
          value={values.content}
          onChange={(event): void => setValues((current): NoticeFormValues => ({ ...current, content: event.target.value }))}
        />
      </label>
      <label>
        카테고리
        <select
          required
          value={values.categoryId}
          onChange={(event): void => changeCategory(event.target.value)}
        >
          <option value="">{categoriesQuery.isLoading ? "카테고리 불러오는 중" : "카테고리 선택"}</option>
          {!hasSelectedCategory && selectedCategoryId ? (
            <option value={selectedCategoryId}>{noticeQuery.data?.categoryLabel ?? values.category}</option>
          ) : null}
          {categories.map((category: NoticeCategory): JSX.Element => (
            <option key={category.id} value={category.id}>
              {category.label} ({category.code})
            </option>
          ))}
        </select>
      </label>
      <label className="full-span">
        게시일
        <input
          type="datetime-local"
          value={values.publishedAt}
          onChange={(event): void => setValues((current): NoticeFormValues => ({ ...current, publishedAt: event.target.value }))}
        />
      </label>
      <label className="checkbox-row">
        <input
          checked={values.isPinned}
          type="checkbox"
          onChange={(event): void => setValues((current): NoticeFormValues => ({ ...current, isPinned: event.target.checked }))}
        />
        상단 고정
      </label>
      <label className="checkbox-row">
        <input
          checked={values.isNew}
          type="checkbox"
          onChange={(event): void => setValues((current): NoticeFormValues => ({ ...current, isNew: event.target.checked }))}
        />
        신규 표시
      </label>
      <div className="form-actions full-span">
        <Link className="ghost-button" to="/notices">취소</Link>
        <button className="primary-button" type="submit">공지 저장</button>
      </div>
    </form>
  );
}
