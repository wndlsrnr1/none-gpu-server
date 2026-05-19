import { UseQueryOptions } from "@tanstack/react-query";
import axiosInstance from "../axiosInstance";
import { Product, ProductsResponse, ResourceType } from "../../types";

export interface ProductParams {
  keyword?: string;
  resourceType?: ResourceType;
  page?: number;
  size?: number;
  sort?: string[];
}

const products = {
  getProducts: (params?: ProductParams): UseQueryOptions<ProductsResponse, Error, ProductsResponse, (string | ProductParams | undefined)[]> => ({
    queryKey: ["products", params],
    queryFn: async () => {
      const { data } = await axiosInstance.get<any>("/products", {
        params: {
          keyword: params?.keyword,
          resourceType: params?.resourceType,
          page: params?.page ?? 0,
          size: params?.size ?? 20,
          sort: params?.sort,
        },
      });
      return data.body;
    },
    staleTime: 5 * 60 * 1000,
  }),

  getProduct: (productId: number): UseQueryOptions<Product, Error, Product, string[]> => ({
    queryKey: ["products", String(productId)],
    queryFn: async () => {
      const { data } = await axiosInstance.get<any>(`/products/${productId}`);
      return data.body;
    },
    staleTime: 5 * 60 * 1000,
  }),
};

export default products;
