import { UseMutationOptions, UseQueryOptions } from "@tanstack/react-query";
import axiosInstance from "../axiosInstance";
import { Payment, CreatePaymentRequest, PaymentSuccessRequest } from "../../types";

const payments = {
  createPayment: (): UseMutationOptions<Payment, Error, CreatePaymentRequest, unknown> => ({
    mutationFn: async (data) => {
      const { data: result } = await axiosInstance.post<any>("/payments", data);
      return result.body;
    },
  }),

  getPayment: (paymentId: number): UseQueryOptions<Payment, Error, Payment, string[]> => ({
    queryKey: ["payment", String(paymentId)],
    queryFn: async () => {
      const { data } = await axiosInstance.get<any>(`/payments/${paymentId}`);
      return data.body;
    },
    staleTime: 30 * 1000,
  }),

  confirmPaymentSuccess: (): UseMutationOptions<Payment, Error, PaymentSuccessRequest, unknown> => ({
    mutationFn: async (data) => {
      const { data: result } = await axiosInstance.post<any>("/payments/success", data);
      return result.body;
    },
  }),
};

export default payments;
