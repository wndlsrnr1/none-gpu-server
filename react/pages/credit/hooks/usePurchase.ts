
import { useState } from 'react';
import { useNavigate } from 'react-router';
import { useQuery, useMutation } from '@tanstack/react-query';
import productsApi from '../../../api/modules/products';
import ordersApi from '../../../api/modules/orders';
import paymentsApi from '../../../api/modules/payments';
import type { Product } from '../../../types';
import { CREDIT_PACKAGES } from '../constants';

interface PurchaseResult {
  selectedId: string | null;
  isProcessing: boolean;
  isSuccessModalOpen: boolean;
  errorMessage: string | null;
  handleSelect: (id: string) => void;
  handlePurchase: () => Promise<void>;
  closeSuccessModal: () => void;
  navigate: ReturnType<typeof useNavigate>;
  successMessage: string | null;
}

export function usePurchase(): PurchaseResult {
  const navigate = useNavigate();
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [isProcessing, setIsProcessing] = useState(false);
  const [isSuccessModalOpen, setIsSuccessModalOpen] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [successMessage, setSuccessMessage] = useState<string | null>(null);

  // 1. Fetch Products from Backend
  const { data: productsResponse } = useQuery(productsApi.getProducts({ page: 0, size: 50 }));
  const backendProducts = productsResponse?.results || [];

  // Mutations
  const { mutateAsync: createOrder } = useMutation(ordersApi.createOrder());
  const { mutateAsync: createPayment } = useMutation(paymentsApi.createPayment());
  const { mutateAsync: confirmPayment } = useMutation(paymentsApi.confirmPaymentSuccess());

  const handleSelect = (id: string): void => {
    const pkg = CREDIT_PACKAGES.find((candidate): boolean => candidate.id === id);
    if (!pkg?.isPurchasable) return;

    setSelectedId(id);
    setErrorMessage(null);
  };

  const handlePurchase = async (): Promise<void> => {
    if (!selectedId) return;
    
    // Find matching package
    const pkg = CREDIT_PACKAGES.find((candidate): boolean => candidate.id === selectedId);
    if (!pkg?.isPurchasable) return;

    const product: Product | undefined = backendProducts.find((candidate): boolean => (
      candidate.resourceType === pkg.resourceType
      && Number(candidate.price) === pkg.price
      && Number(candidate.amount) === pkg.productAmountMinutes
    ));
    
    if (!product) {
       setErrorMessage("상품 정보가 일치하지 않거나 서버에 등록되지 않았습니다.");
       return;
    }

    setIsProcessing(true);
    setErrorMessage(null);

    try {
      // Step 1: Create Order
      const order = await createOrder({
        orderItems: [{ productId: product.id, quantity: 1 }]
      });

      // Step 2: Create Payment
      const payment = await createPayment({
        orderId: order.id,
        amount: order.totalPrice,
        paymentMethod: 'CARD'
      });

      // Step 3: Confirm Success
      await confirmPayment({
        paymentKey: payment.pgTransactionId,
        orderId: order.id
      });

      setIsProcessing(false);
      setSuccessMessage(pkg.successMessage);
      
      setIsSuccessModalOpen(true);
    } catch (error: unknown) {
      console.error('Purchase Error:', error);
      setIsProcessing(false);
      setErrorMessage(error instanceof Error ? error.message : '결제 중 오류가 발생했습니다.');
    }
  };

  const closeSuccessModal = (): void => {
    setIsSuccessModalOpen(false);
    navigate('/credit');
  };

  return {
    selectedId,
    isProcessing,
    isSuccessModalOpen,
    errorMessage,
    handleSelect,
    handlePurchase,
    closeSuccessModal,
    navigate,
    successMessage
  };
}
