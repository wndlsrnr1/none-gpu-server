import { adminApi } from "./modules/admin";
import { adminCreditOverviewApi } from "./modules/adminCreditOverview";
import { adminCreditsApi } from "./modules/adminCredits";
import { adminMinutesOverviewApi } from "./modules/adminMinutesOverview";
import { adminOrderOverviewApi } from "./modules/adminOrderOverview";
import { adminSupportOverviewApi } from "./modules/adminSupportOverview";
import { adminUserOverviewApi } from "./modules/adminUserOverview";
import { authApi } from "./modules/auth";

const $api = {
  admin: adminApi,
  adminOrderOverview: adminOrderOverviewApi,
  adminUserOverview: adminUserOverviewApi,
  adminSupportOverview: adminSupportOverviewApi,
  adminMinutesOverview: adminMinutesOverviewApi,
  adminCreditOverview: adminCreditOverviewApi,
  adminCredits: adminCreditsApi,
  auth: authApi
};

export default $api;
