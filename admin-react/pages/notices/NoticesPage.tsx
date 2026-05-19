import { useSearchParams } from "react-router-dom";
import { NoticeCategoryManagementPanel } from "./components/NoticeCategoryManagementPanel";
import { NoticeListPanel } from "./components/NoticeListPanel";

type NoticeManagementTab = "notices" | "categories";

function resolveTab(tab: string | null): NoticeManagementTab {
  return tab === "categories" ? "categories" : "notices";
}

export function NoticesPage(): JSX.Element {
  const [searchParams, setSearchParams] = useSearchParams();
  const activeTab = resolveTab(searchParams.get("tab"));

  const selectTab = (tab: NoticeManagementTab): void => {
    if (tab === "categories") {
      setSearchParams({ tab: "categories" });
      return;
    }

    setSearchParams({});
  };

  return (
    <section className="page">
      <header className="page-header">
        <div>
          <p className="eyebrow">프론트 공지와 카테고리를 한 곳에서 관리</p>
          <h1>공지 관리</h1>
        </div>
      </header>
      <div className="section-tabs" role="tablist" aria-label="공지 관리 보기">
        <button
          className={activeTab === "notices" ? "section-tab section-tab-active" : "section-tab"}
          role="tab"
          type="button"
          aria-selected={activeTab === "notices"}
          onClick={(): void => selectTab("notices")}
        >
          공지
        </button>
        <button
          className={activeTab === "categories" ? "section-tab section-tab-active" : "section-tab"}
          role="tab"
          type="button"
          aria-selected={activeTab === "categories"}
          onClick={(): void => selectTab("categories")}
        >
          카테고리
        </button>
      </div>
      {activeTab === "categories" ? <NoticeCategoryManagementPanel /> : <NoticeListPanel />}
    </section>
  );
}
