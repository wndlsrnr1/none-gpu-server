import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { getPolicyDocument } from "../policyCatalog";
import type { PolicyDocument, PolicyType } from "../types";

export function usePolicyDocument(
  policyType: PolicyType,
): UseQueryResult<PolicyDocument, Error> {
  return useQuery({
    queryKey: ["policyDocument", policyType],
    queryFn: (): Promise<PolicyDocument> => getPolicyDocument(policyType),
    staleTime: Infinity,
  });
}
