import { UseMutationOptions } from "@tanstack/react-query";
import axiosInstance from "../axiosInstance";
import { Order, CreateOrderRequest } from "../../types";

const orders = {
  createOrder: (): UseMutationOptions<Order, Error, CreateOrderRequest, unknown> => ({
    mutationFn: async (data) => {
      const { data: result } = await axiosInstance.post<any>("/orders", data);
      return result.body;
    },
  }),
};

export default orders;
