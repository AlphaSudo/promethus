import { useState } from 'react';
import { useBankingMutations } from '../hooks/useBanking';
import { useUserAccount } from '../hooks/useUserAccount';
import { Input } from '../components/ui/Input';
import { PageSkeleton } from '../components/ui/Skeleton';
import { useNavigate } from 'react-router-dom';
import { ArrowUpRight, CheckCircle, AlertCircle } from 'lucide-react';
import clsx from 'clsx';
import { motion } from 'framer-motion';
import { useTranslation } from 'react-i18next';
import { toast } from 'sonner';
import { Currency } from '../lib/types';

const UUID_REGEX = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

export const Transfer = () => {
    const navigate = useNavigate();
    const { t } = useTranslation();
    const { account, accountId, isLoading: accountLoading } = useUserAccount();
    const { transfer } = useBankingMutations();

    const [toAccountId, setToAccountId] = useState('');
    const [amount, setAmount] = useState('');
    const [description, setDescription] = useState('');
    const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
    const [error, setError] = useState('');
    const [success, setSuccess] = useState(false);

    if (accountLoading) {
        return <PageSkeleton />;
    }

    const validateForm = (): boolean => {
        const errors: Record<string, string> = {};

        if (!toAccountId.trim()) {
            errors.toAccountId = t('validation.recipientRequired');
        } else if (!UUID_REGEX.test(toAccountId.trim())) {
            errors.toAccountId = t('validation.recipientFormat');
        } else if (toAccountId.trim() === accountId) {
            errors.toAccountId = 'Cannot transfer to yourself';
        }

        if (!amount || amount.trim() === '') {
            errors.amount = t('validation.amountRequired');
        } else if (isNaN(Number(amount)) || Number(amount) <= 0) {
            errors.amount = t('validation.amountPositive');
        }

        setFieldErrors(errors);
        return Object.keys(errors).length === 0;
    };

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!validateForm()) return;

        setError('');

        try {
            const amountNum = Number(amount);
            await transfer.mutateAsync({
                fromAccountId: accountId,
                data: {
                    fromAccountId: accountId,
                    toAccountId: toAccountId.trim(),
                    amount: amountNum.toFixed(2),
                    currency: (account?.currency || Currency.USD) as Currency,
                    transactionId: crypto.randomUUID(),
                    description: description || 'Transfer'
                }
            });

            toast.success(t('toast.transferSuccess'), {
                description: t('toast.transferSuccessDesc', {
                    amount: `$${amountNum.toFixed(2)}`,
                    recipient: toAccountId.trim().substring(0, 8) + '...'
                }),
                duration: 4000,
            });

            setSuccess(true);
            setTimeout(() => navigate('/'), 2000);
        } catch (err: any) {
            const errMsg = err.response?.data?.message || err.message || 'Unknown Error';
            setError(errMsg);
            toast.error(t('toast.error'), { description: errMsg, duration: 5000 });
        }
    };

    if (success) {
        return (
            <div className="min-h-[60vh] flex flex-col items-center justify-center space-y-6">
                <motion.div
                    initial={{ scale: 0.8, opacity: 0 }}
                    animate={{ scale: 1, opacity: 1 }}
                    className="p-8 rounded-full bg-neon-green/10 text-neon-green border border-neon-green/30"
                >
                    <CheckCircle className="w-16 h-16" />
                </motion.div>
                <h2 className="text-3xl font-cyber text-white">{t('transfer.complete')}</h2>
                <p className="text-gray-400">{t('transfer.redirecting')}</p>
            </div>
        )
    }

    return (
        <div className="max-w-2xl mx-auto space-y-8">
            <div className="text-center mb-8">
                <h1 className="text-3xl font-bold text-white font-cyber tracking-wide flex items-center justify-center gap-3">
                    <ArrowUpRight className="text-neon-blue" />
                    {t('transfer.title')}
                </h1>
                <p className="text-gray-400 mt-2 font-mono">{t('transfer.available')}: {account?.balance} {account?.currency}</p>
            </div>

            <motion.div
                initial={{ y: 20, opacity: 0 }}
                animate={{ y: 0, opacity: 1 }}
                className="bg-cyber-gray/50 border border-white/5 rounded-3xl p-8 backdrop-blur-sm relative overflow-hidden"
            >
                <div className="absolute top-0 right-0 w-64 h-64 bg-neon-blue/5 rounded-full blur-3xl -z-10" />

                <form onSubmit={handleSubmit} className="space-y-6 relative z-10">
                    <Input
                        label={t('transfer.recipient')}
                        value={toAccountId}
                        onChange={(e) => { setToAccountId(e.target.value); setFieldErrors(prev => ({ ...prev, toAccountId: '' })); }}
                        className="font-mono"
                        error={fieldErrors.toAccountId}
                        autoFocus
                    />

                    <Input
                        label={t('transfer.amount')}
                        type="number"
                        value={amount}
                        onChange={(e) => { setAmount(e.target.value); setFieldErrors(prev => ({ ...prev, amount: '' })); }}
                        className="text-right text-2xl font-mono text-neon-blue"
                        error={fieldErrors.amount}
                        min="0.01"
                        step="0.01"
                    />

                    <Input
                        label={t('transfer.message')}
                        value={description}
                        onChange={(e) => setDescription(e.target.value)}
                    />

                    <div className="pt-4">
                        {error && (
                            <div className="flex items-center gap-2 text-red-500 bg-red-500/10 p-4 rounded-xl mb-4 border border-red-500/20">
                                <AlertCircle className="w-5 h-5 flex-shrink-0" />
                                <span className="text-sm font-mono">{error}</span>
                            </div>
                        )}

                        <button
                            type="submit"
                            disabled={transfer.isPending}
                            className={clsx(
                                "w-full py-4 rounded-xl font-cyber font-bold text-cyber-black transition-all shadow-[0_0_20px_rgba(0,243,255,0.2)]",
                                transfer.isPending
                                    ? "bg-gray-600 cursor-wait opacity-50"
                                    : "bg-neon-blue hover:bg-white hover:shadow-[0_0_30px_rgba(255,255,255,0.4)]"
                            )}
                        >
                            {transfer.isPending ? t('transfer.processing') : t('transfer.confirm')}
                        </button>
                    </div>
                </form>
            </motion.div>
        </div>
    );
};
