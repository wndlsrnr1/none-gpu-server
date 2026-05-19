import { expect, test } from "@playwright/test";
import { readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const currentFilePath = fileURLToPath(import.meta.url);
const reactRoot = join(dirname(currentFilePath), "..");

const readSource = (relativePath: string): string =>
  readFileSync(join(reactRoot, relativePath), "utf8");

test("@template-unification source contract uses API templates only and submits template prompt", async () => {
  const useTemplates = readSource("hooks/useTemplates.ts");
  const templatesApi = readSource("api/modules/templates.ts");
  const templateSelectionPage = readSource("pages/meeting/TemplateSelectionPage.tsx");
  const templateCard = readSource("pages/templates/components/TemplateCard.tsx");
  const templateFormHook = readSource("pages/templates/hooks/useTemplateForm.ts");
  const templateForm = readSource("pages/templates/components/TemplateForm.tsx");
  const templateTypes = readSource("types.ts");
  const separatorUtils = readSource("utils/documentSeparatorStyle.ts");
  const meetingEditPage = readSource("pages/meetings/MeetingEditPage.tsx");
  const meetingDetailPage = readSource("pages/meeting/detail/index.tsx");

  expect(useTemplates).not.toContain("TEMPLATES");
  expect(useTemplates).not.toContain("systemTemplates");
  expect(useTemplates).not.toContain("isSystemTemplateId");

  expect(templatesApi).not.toContain("isSystemTemplateId");
  expect(templateSelectionPage).not.toContain("isSystemTemplateId");
  expect(templateCard).not.toContain("isSystemTemplateId");
  expect(meetingEditPage).not.toContain("TEMPLATES");
  expect(meetingDetailPage).not.toContain("TEMPLATES");

  expect(templateFormHook).toContain("formData.append('prompt'");
  expect(templateFormHook).toContain("formData.append('companyHeaderCenterText'");
  expect(templateFormHook).toContain("formData.append('documentSeparatorStyle'");
  expect(templateFormHook).not.toContain("companyHeaderLeftText");
  expect(templateFormHook).not.toContain("companyHeaderRightText");
  expect(templateFormHook).toContain("setPrompt");
  expect(templateFormHook).toContain("setDocumentSeparatorStyle");
  expect(templateForm).toContain('data-testid="template-prompt-input"');
  expect(templateForm).toContain("회사정보 입력");
  expect(templateForm).toContain("중앙 문구");
  expect(templateForm).not.toContain("좌측 문구");
  expect(templateForm).not.toContain("우측 문구");
  expect(templateForm).toContain("구분선 입력");
  expect(templateForm).toContain('data-testid="separator-style-select"');
  expect(templateForm).toContain('data-testid="separator-style-preview"');
  expect(separatorUtils).toContain("square-dotted");
  expect(separatorUtils).toContain("dash-dot-dot");
  expect(templatesApi).toContain("normalizeDocumentSeparatorStyle");
  expect(templateTypes).toContain("export type DocumentSeparatorStyle");
  expect(templateTypes).not.toContain("companyHeaderLeftText");
  expect(templateTypes).not.toContain("companyHeaderRightText");
});

test("@template-selection source contract follows copied mobile design", async () => {
  const templateSelectionPage = readSource("pages/meeting/TemplateSelectionPage.tsx");

  expect(templateSelectionPage).not.toContain("../templates/components/TemplateCard");
  expect(templateSelectionPage).toContain("AppPageShell");
  expect(templateSelectionPage).toContain("AppPageHeader");
  expect(templateSelectionPage).toContain("AppPageContent");
  expect(templateSelectionPage).toContain("TemplateSelectionCard");
  expect(templateSelectionPage).toContain("어떤 형식으로 요약할까요?");
  expect(templateSelectionPage).toContain("회의 성격에 맞는 양식을 선택해주세요.");
  expect(templateSelectionPage).toContain("선택한 양식으로 회의기록 생성");
  expect(templateSelectionPage).toContain("생성 중...");
  expect(templateSelectionPage).toContain("h-[3.5rem]");
  expect(templateSelectionPage).toContain("py-[1.5rem]");
  expect(templateSelectionPage).toContain("min-h-[10.9375rem]");
  expect(templateSelectionPage).toContain("h-[3.4375rem]");
  expect(templateSelectionPage).toContain("rounded-[0.75rem]");
  expect(templateSelectionPage).toContain("#F8FAFC");
  expect(templateSelectionPage).toContain("#EEF2F6");
  expect(templateSelectionPage).toContain("#E3E8EF");
  expect(templateSelectionPage).toContain("#2B7FFF");
  expect(templateSelectionPage).toContain("tracking-[-0.02em]");
  expect(templateSelectionPage).not.toMatch(/\[[^\]]*(?:[2-9]|\d{2,})px[^\]]*\]/);
});

test("@template-management source contract follows copied mobile design", async () => {
  const mainPage = readSource("pages/main/index.tsx");
  const bottomNavigationHiddenRoutes = readSource(
    "components/navigation/bottomNavigationHiddenRoutes.json",
  );
  const templateManagerPage = readSource("pages/templates/TemplateManagerPage.tsx");
  const templateList = readSource("pages/templates/components/TemplateList.tsx");

  expect(mainPage).toContain('navigate("/templates")');
  expect(mainPage).not.toContain('navigate("/templates/new")');

  expect(bottomNavigationHiddenRoutes).not.toContain('"path": "/templates"');
  expect(bottomNavigationHiddenRoutes).toContain('"path": "/templates/new"');
  expect(bottomNavigationHiddenRoutes).toContain('"path": "/templates/:id"');
  expect(bottomNavigationHiddenRoutes).toContain('"path": "/templates/:id/edit"');

  expect(templateManagerPage).toContain("AppPageShell");
  expect(templateManagerPage).toContain("AppPageHeader");
  expect(templateManagerPage).toContain("AppPageContent");
  expect(templateManagerPage).not.toContain("<Header");
  expect(templateManagerPage).toContain("회의 양식 관리");
  expect(templateManagerPage).toContain("h-[3.5rem]");
  expect(templateManagerPage).toContain("#F8FAFC");

  expect(templateList).not.toContain("TemplateCard");
  expect(templateList).toContain("회의(보고) 양식");
  expect(templateList).toContain("우리만의 문서스타일로 만들 수 있는 기능입니다");
  expect(templateList).toContain("우리회사 회의 ( 보고 ) 양식 추가");
  expect(templateList).toContain("/assets/templates");
  expect(templateList).toContain("plus.svg");
  expect(templateList).toContain("TemplateManagementCard");
  expect(templateList).toContain("Default");
  expect(templateList).toContain("Custom");
  expect(templateList).toContain("더보기");
  expect(templateList).toContain("수정");
  expect(templateList).toContain("삭제");
  expect(templateList).toContain("window.confirm");
  expect(templateManagerPage).toContain("pb-[6rem]");
  expect(templateManagerPage).toContain("pt-[1.5rem]");
  expect(templateList).toContain("min-h-[2.75rem]");
  expect(templateList).toContain("w-fit");
  expect(templateList).toContain("max-w-full");
  expect(templateList).toContain("min-h-[10.9375rem]");
  expect(templateList).toContain("rounded-[0.75rem]");
  expect(templateList).toContain("#F8FAFC");
  expect(templateList).toContain("#EEF2F6");
  expect(templateList).toContain("#E3E8EF");
  expect(templateList).toContain("#2B7FFF");
  expect(templateList).toContain("tracking-[-0.02em]");
  expect(`${templateManagerPage}\n${templateList}`).not.toMatch(
    /(?<!shadow-)\[[^\]]*(?:[2-9]|\d{2,})px[^\]]*\]/,
  );
});
