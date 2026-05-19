import React from 'react';
import { Modal } from '../ui/Modal';

export interface ConfirmModalProps {
  isOpen: boolean;
  title: string;
  message: string;
  onConfirm: () => void;
  onCancel: () => void;
  confirmText?: string;
  cancelText?: string;
}

export const ConfirmModal: React.FC<ConfirmModalProps> = ({
  isOpen,
  title,
  message,
  onConfirm,
  onCancel,
  confirmText = "확인",
  cancelText = "취소"
}) => {
  return (
    <Modal isOpen={isOpen} title={title}>
      <div className="flex flex-col">
        <p className="text-gray-600 mb-6 leading-relaxed">
          {message}
        </p>
        
        <div className="flex gap-3 justify-end mt-2">
          <button
            onClick={onCancel}
            className="flex-1 px-4 py-3 rounded-lg bg-gray-50 text-gray-700 font-medium hover:bg-gray-100 transition-colors active:scale-[0.98]"
          >
            {cancelText}
          </button>
          <button
            onClick={onConfirm}
            className="flex-1 px-4 py-3 rounded-lg bg-brand-500 text-white font-medium hover:bg-brand-600 transition-colors shadow-sm active:scale-[0.98]"
          >
            {confirmText}
          </button>
        </div>
      </div>
    </Modal>
  );
};
