import { useAdminDashboard } from "../../hooks/useAdminDashboard";
import {
  DashboardMetrics,
  DashboardOperations,
  DashboardRecent,
  DashboardTrends
} from "./components/DashboardSections";

export function DashboardPage(): JSX.Element {
  const {
    orderOverviewQuery,
    userOverviewQuery,
    supportOverviewQuery,
    minutesOverviewQuery,
    creditOverviewQuery,
    isLoading
  } = useAdminDashboard();

  return (
    <section className="page">
      <header className="page-header">
        <div>
          <h1>관리자 대시보드</h1>
        </div>
      </header>

      {isLoading ? (
        <div className="loading-row">대시보드 지표를 불러오고 있습니다.</div>
      ) : null}

      <DashboardMetrics
        orderOverview={orderOverviewQuery.data}
        userOverview={userOverviewQuery.data}
        supportOverview={supportOverviewQuery.data}
        minutesOverview={minutesOverviewQuery.data}
        orderState={orderOverviewQuery}
        userState={userOverviewQuery}
        supportState={supportOverviewQuery}
        minutesState={minutesOverviewQuery}
      />
      <DashboardTrends
        orderOverview={orderOverviewQuery.data}
        userOverview={userOverviewQuery.data}
        orderState={orderOverviewQuery}
        userState={userOverviewQuery}
      />
      <DashboardOperations
        orderOverview={orderOverviewQuery.data}
        supportOverview={supportOverviewQuery.data}
        minutesOverview={minutesOverviewQuery.data}
        creditOverview={creditOverviewQuery.data}
      />
      <DashboardRecent
        orderOverview={orderOverviewQuery.data}
        supportOverview={supportOverviewQuery.data}
      />
    </section>
  );
}
