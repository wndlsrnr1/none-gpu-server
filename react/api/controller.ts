
import { authApi } from './modules/auth';
import { userApi } from './modules/user';
import walletApi from './modules/wallet';
import templatesApi from './modules/templates';
import meetingsApi, { meetingsMutations } from './modules/meetings';
import calendarsApi from './modules/calendars';
import supportInquiriesApi from './modules/supportInquiries';
import noticesApi from './modules/notices';
import sttApi from './modules/stt';

// API Controller Aggregator
const $axios = {
  auth: authApi,
  user: userApi,
  wallet: walletApi,
  templates: templatesApi,
  meetings: meetingsApi,
  meetingsMutations,  // Direct async methods for polling
  calendars: calendarsApi,
  supportInquiries: supportInquiriesApi,
  notices: noticesApi,
  stt: sttApi,
};

export default $axios;
