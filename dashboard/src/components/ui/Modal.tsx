import { useEffect } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { X } from 'lucide-react';

interface ModalProps {
    isOpen: boolean;
    onClose: () => void;
    title: string;
    children: React.ReactNode;
}

export const Modal = ({ isOpen, onClose, title, children }: ModalProps) => {
    // Close on Escape key
    useEffect(() => {
        const handleEscape = (e: KeyboardEvent) => {
            if (e.key === 'Escape') onClose();
        };

        if (isOpen) {
            document.addEventListener('keydown', handleEscape);
            document.body.style.overflow = 'hidden';
        }

        return () => {
            document.removeEventListener('keydown', handleEscape);
            document.body.style.overflow = 'unset';
        };
    }, [isOpen, onClose]);

    return (
        <AnimatePresence>
            {isOpen && (
                <>
                    {/* Backdrop */}
                    <motion.div
                        initial={{ opacity: 0 }}
                        animate={{ opacity: 1 }}
                        exit={{ opacity: 0 }}
                        onClick={onClose}
                        className="fixed inset-0 z-50 backdrop-blur-sm flex items-center justify-center p-4"
                        style={{ backgroundColor: 'rgba(0, 0, 0, 0.4)' }}
                    >
                        {/* Content */}
                        <motion.div
                            initial={{ scale: 0.95, opacity: 0, y: 20 }}
                            animate={{ scale: 1, opacity: 1, y: 0 }}
                            exit={{ scale: 0.95, opacity: 0, y: 20 }}
                            onClick={(e) => e.stopPropagation()}
                            className="w-full max-w-md rounded-3xl shadow-2xl relative overflow-hidden"
                            style={{
                                backgroundColor: 'var(--bg-secondary)',
                                border: '1px solid var(--border-hover)',
                                boxShadow: 'var(--shadow-base), 0 0 50px rgba(0,0,0,0.3)',
                            }}
                        >
                            {/* Header */}
                            <div
                                className="flex items-center justify-between p-6 relative"
                                style={{ borderBottom: '1px solid var(--border-primary)' }}
                            >
                                <div
                                    className="absolute top-0 left-0 w-full h-[1px]"
                                    style={{
                                        background: 'linear-gradient(90deg, transparent, var(--accent-blue), transparent)',
                                        opacity: 0.5,
                                    }}
                                />
                                <h3 className="text-xl font-cyber tracking-wide" style={{ color: 'var(--text-primary)' }}>
                                    {title}
                                </h3>
                                <button
                                    onClick={onClose}
                                    className="p-2 rounded-full transition-colors"
                                    style={{ color: 'var(--text-muted)' }}
                                >
                                    <X className="w-5 h-5" />
                                </button>
                            </div>

                            {/* Body */}
                            <div className="p-6">
                                {children}
                            </div>
                        </motion.div>
                    </motion.div>
                </>
            )}
        </AnimatePresence>
    );
};
