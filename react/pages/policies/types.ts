export type PolicyType = "terms" | "privacy" | "marketing" | "age";

export interface PolicySection {
  id: string;
  title: string;
  body: string;
}

export interface PolicyOperatorInfo {
  companyName: string;
  address: string;
  contactEmail: string;
  contactPhone: string;
  privacyOfficer: string;
}

export interface PolicyTableOfContentItem {
  id: string;
  label: string;
}

export interface PolicyDocument {
  type: PolicyType;
  title: string;
  summary: string;
  effectiveDate: string;
  versionLabel: string;
  updatedReason: string;
  operatorInfo: PolicyOperatorInfo;
  tableOfContents: Array<PolicyTableOfContentItem>;
  sections: Array<PolicySection>;
}
