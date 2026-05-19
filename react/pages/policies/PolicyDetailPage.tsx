import React from "react";
import ReactMarkdown from "react-markdown";
import { useParams } from "react-router";
import { AppPageContent, Header } from "../../components/Components";
import { isPolicyType } from "./policyCatalog";
import { usePolicyDocument } from "./hooks/usePolicyDocument";

function formatEffectiveDate(value: string): string {
  return new Intl.DateTimeFormat("ko-KR", {
    year: "numeric",
    month: "long",
    day: "numeric",
  }).format(new Date(value));
}

export function PolicyDetailPage(): React.JSX.Element {
  const { policyType } = useParams();

  if (!isPolicyType(policyType)) {
    return (
      <div className="min-h-screen bg-[#f5f4ef] pb-24">
        <Header title="정책 문서" />

        <AppPageContent as="main" className="pt-8">
          <div className="border border-[#d7d2c8] bg-white px-8 py-10 text-center">
            <h2 className="text-[22px] font-bold tracking-tight text-gray-900">
              정책 문서를 찾지 못했습니다.
            </h2>
            <p className="mt-3 text-[14px] leading-6 text-gray-500">
              잘못된 경로이거나 아직 게시되지 않은 문서일 수 있습니다.
            </p>
          </div>
        </AppPageContent>
      </div>
    );
  }

  const policyDocumentQuery = usePolicyDocument(policyType);

  if (policyDocumentQuery.isLoading) {
    return (
      <div className="min-h-screen bg-[#f5f4ef] pb-24">
        <Header title="정책 문서" />

        <AppPageContent as="main" className="pt-8">
          <div className="border border-[#d7d2c8] bg-white px-8 py-10 text-center text-[15px] text-gray-500">
            정책 문서를 불러오는 중입니다.
          </div>
        </AppPageContent>
      </div>
    );
  }

  if (policyDocumentQuery.isError || !policyDocumentQuery.data) {
    return (
      <div className="min-h-screen bg-[#f5f4ef] pb-24">
        <Header title="정책 문서" />

        <AppPageContent as="main" className="pt-8">
          <div className="border border-[#d7d2c8] bg-white px-8 py-10 text-center">
            <h2 className="text-[22px] font-bold tracking-tight text-gray-900">
              정책 문서를 불러오지 못했습니다.
            </h2>
            <p className="mt-3 text-[14px] leading-6 text-gray-500">
              잠시 후 다시 시도해주세요.
            </p>
          </div>
        </AppPageContent>
      </div>
    );
  }

  const policyDocument = policyDocumentQuery.data;

  return (
    <div className="min-h-screen bg-[#f5f4ef] pb-24">
      <Header title="정책 문서" />

      <AppPageContent as="main" className="pt-8">
        <div className="border border-[#d7d2c8] bg-white">
          <header className="border-b border-[#d7d2c8] px-6 py-8 md:px-10">
            <div className="flex flex-col gap-6 md:flex-row md:items-start md:justify-between">
              <div className="min-w-0">
                <p className="text-[12px] font-semibold uppercase tracking-[0.18em] text-[#6f695f]">
                  Legal Document
                </p>
                <h1 className="mt-3 text-[30px] font-semibold leading-tight tracking-tight text-[#1f1b16] md:text-[36px]">
                  {policyDocument.title}
                </h1>
                <p className="mt-4 max-w-[720px] text-[15px] leading-8 text-[#4d463d]">
                  {policyDocument.summary}
                </p>
              </div>

              <dl className="grid min-w-[240px] grid-cols-[96px_1fr] gap-y-2 text-[13px] leading-6 text-[#5c554b]">
                <dt className="font-semibold text-[#2d2822]">시행일</dt>
                <dd>{formatEffectiveDate(policyDocument.effectiveDate)}</dd>
                <dt className="font-semibold text-[#2d2822]">버전</dt>
                <dd>{policyDocument.versionLabel}</dd>
                <dt className="font-semibold text-[#2d2822]">운영주체</dt>
                <dd>{policyDocument.operatorInfo.companyName}</dd>
                <dt className="font-semibold text-[#2d2822]">문의</dt>
                <dd>{policyDocument.operatorInfo.contactEmail}</dd>
              </dl>
            </div>

            <div className="mt-6 border-t border-[#e5e0d5] pt-5 text-[13px] leading-7 text-[#6c655b]">
              최종 반영 사유: {policyDocument.updatedReason}
            </div>
          </header>

          <div className="grid gap-0 lg:grid-cols-[240px_minmax(0,1fr)]">
            <aside className="border-b border-[#d7d2c8] bg-[#fbfaf7] px-6 py-8 lg:border-b-0 lg:border-r lg:px-8">
              <div className="sticky top-24">
                <h2 className="text-[12px] font-semibold uppercase tracking-[0.18em] text-[#6f695f]">
                  목차
                </h2>
                <nav className="mt-4 flex flex-col gap-3 text-[14px] leading-6 text-[#4d463d]">
                  {policyDocument.tableOfContents.map((item) => (
                    <a
                      key={item.id}
                      href={`#${item.id}`}
                      className="border-l border-[#d7d2c8] pl-3 hover:text-[#171411]"
                    >
                      {item.label}
                    </a>
                  ))}
                </nav>
              </div>
            </aside>

            <article
              data-testid="policy-document"
              className="bg-white px-6 py-8 md:px-10 md:py-10"
            >
              <section className="border-b border-[#e5e0d5] pb-8">
                <h2 className="text-[13px] font-semibold uppercase tracking-[0.18em] text-[#6f695f]">
                  운영 정보
                </h2>
                <dl className="mt-4 grid gap-y-3 text-[15px] leading-7 text-[#3c362f] md:grid-cols-[140px_1fr]">
                  <dt className="font-semibold text-[#201b16]">상호</dt>
                  <dd>{policyDocument.operatorInfo.companyName}</dd>
                  <dt className="font-semibold text-[#201b16]">주소</dt>
                  <dd>{policyDocument.operatorInfo.address}</dd>
                  <dt className="font-semibold text-[#201b16]">대표 문의</dt>
                  <dd>
                    {policyDocument.operatorInfo.contactPhone} /{" "}
                    {policyDocument.operatorInfo.contactEmail}
                  </dd>
                  <dt className="font-semibold text-[#201b16]">책임자</dt>
                  <dd>{policyDocument.operatorInfo.privacyOfficer}</dd>
                </dl>
              </section>

              <div className="space-y-12 pt-10">
                {policyDocument.sections.map((section) => (
                  <section
                    key={section.id}
                    id={section.id}
                    className="scroll-mt-24 space-y-4 border-b border-[#f0ebe2] pb-10 last:border-b-0 last:pb-0"
                  >
                    <h2 className="text-[22px] font-semibold tracking-tight text-[#1f1b16]">
                      {section.title}
                    </h2>
                    <div className="max-w-none text-[15px] leading-8 text-[#3f392f] [&_h3]:mt-8 [&_h3]:text-[18px] [&_h3]:font-semibold [&_h3]:leading-8 [&_ol]:my-4 [&_ol]:list-decimal [&_ol]:pl-6 [&_p]:my-0 [&_ul]:my-4 [&_ul]:list-disc [&_ul]:pl-6">
                      <ReactMarkdown>{section.body}</ReactMarkdown>
                    </div>
                  </section>
                ))}
              </div>
            </article>
          </div>
        </div>
      </AppPageContent>
    </div>
  );
}
