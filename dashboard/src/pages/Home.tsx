import { useState } from 'react';
import { ArrowUpRight, ArrowDownLeft, Wallet, TrendingUp, AlertCircle } from 'lucide-react';
import { motion } from 'framer-motion';
import { useAuth } from 'react-oidc-context';
import { useTranslation } from 'react-i18next';
import { toast } from 'sonner';
import { useQueryClient } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { useTransactions, useBankingMutations } from '../hooks/useBanking';
import { useUserAccount } from '../hooks/useUserAccount';
import { useActiveAccount } from '../hooks/useAccounts';
import { TransactionTable } from '../components/TransactionTable';
import { Modal } from '../components/ui/Modal';
import { Input } from '../components/ui/Input';
import { BalanceCardSkeleton, TransactionListSkeleton } from '../components/ui/Skeleton';
import clsx from 'clsx';
import { Currency } from '../lib/types';
import { setAuthToken } from '../lib/api';

export const Home = () => {
    const auth = useAuth();
    const { t } = useTranslation();
    const queryClient = useQueryClient();
    const navigate = useNavigate();

    // Multi-account: use active (selected) account, fallback to single account from JWT
    const { account: userAccount, accountId: userAccountId, isLoading: userAccountLoading, error: accountError } = useUserAccount();
    const { activeAccount, accountId: activeAccountId } = useActiveAccount();
    const accountId = activeAccountId || userAccountId;
    const account = activeAccount ?? userAccount;
    // Only show skeleton on initial load — not on account switch (React Query handles data refresh)
    const accountLoading = userAccountLoading && !account;

    // Modals state
    const [activeModal, setActiveModal] = useState<'deposit' | 'withdraw' | null>(null);
    const [amount, setAmount] = useState('');
    const [description, setDescription] = useState('');
    const [formError, setFormError] = useState('');

    // Data Hooks
    const { data: history, isLoading: historyLoading } = useTransactions(accountId, 0);
    const { deposit, withdraw } = useBankingMutations();

    const handleLogout = async () => {
        setAuthToken(null);
        queryClient.clear();
        await auth.signoutRedirect();
    };

    // Form validation
    const validateForm = (): boolean => {
        setFormError('');
        if (!amount || amount.trim() === '') {
            setFormError(t('validation.amountRequired'));
            return false;
        }
        const num = Number(amount);
        if (isNaN(num) || num <= 0) {
            setFormError(t('validation.amountPositive'));
            return false;
        }
        return true;
    };

    // Handle Transaction
    const handleTransaction = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!validateForm() || !accountId) return;

        const modalType = activeModal;
        const amountNum = Number(amount);
        const reqData = {
            accountId,
            data: {
                accountId,
                amount: amountNum.toFixed(2),
                currency: (account?.currency || Currency.USD) as Currency,
                transactionId: crypto.randomUUID(),
                description: description || (modalType === 'deposit' ? 'Deposit' : 'Withdrawal')
            }
        };

        try {
            if (modalType === 'deposit') {
                await deposit.mutateAsync(reqData);
                toast.success(t('toast.depositSuccess'), {
                    description: t('toast.depositSuccessDesc', { amount: `$${amountNum.toFixed(2)}` }),
                    duration: 4000,
                });
            } else if (modalType === 'withdraw') {
                await withdraw.mutateAsync(reqData);
                toast.success(t('toast.withdrawSuccess'), {
                    description: t('toast.withdrawSuccessDesc', { amount: `$${amountNum.toFixed(2)}` }),
                    duration: 4000,
                });
            }
            setActiveModal(null);
            setAmount('');
            setDescription('');
            setFormError('');
        } catch (err: any) {
            const errMsg = err?.response?.data?.message || err?.message || t('toast.error');
            toast.error(t('toast.error'), { description: errMsg, duration: 5000 });
        }
    };

    if (accountLoading) {
        return (
            <div className="space-y-8 pb-20">
                {/* Skeleton header */}
                <div className="flex justify-between items-center">
                    <div className="space-y-2">
                        <div className="h-8 w-64 animate-pulse bg-white/5 rounded-xl" />
                        <div className="h-4 w-40 animate-pulse bg-white/5 rounded-lg" />
                    </div>
                </div>
                <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
                    <div className="lg:col-span-2 space-y-8">
                        <BalanceCardSkeleton />
                        <TransactionListSkeleton rows={4} />
                    </div>
                    <div className="space-y-4">
                        {[1, 2, 3].map(i => (
                            <div key={i} className="h-24 animate-pulse bg-white/5 rounded-2xl" />
                        ))}
                    </div>
                </div>
            </div>
        );
    }

    if (accountError) {
        return (
            <div className="text-center py-20">
                <div className="inline-flex items-center justify-center w-16 h-16 rounded-2xl bg-red-500/10 border border-red-500/20 mb-6">
                    <AlertCircle className="w-8 h-8 text-red-400" />
                </div>
                <h2 className="text-red-400 font-cyber text-2xl mb-3">{t('common.error')}</h2>
                <p className="text-gray-400 mb-6 max-w-md mx-auto">Could not retrieve or create your account. Please try again or contact support.</p>
                <div className="flex items-center justify-center gap-4">
                    <button onClick={() => window.location.reload()} className="px-6 py-3 rounded-xl border border-white/10 text-gray-300 hover:text-white hover:border-white/20 transition-all font-cyber">
                        {t('common.retry')}
                    </button>
                    <button onClick={handleLogout} className="px-6 py-3 rounded-xl bg-red-500/10 border border-red-500/20 text-red-400 hover:bg-red-500/20 transition-all font-cyber">
                        {t('nav.signout')}
                    </button>
                </div>
            </div>
        );
    }

    return (
        <div className="space-y-8 pb-20">
            {/* Header */}
            <div className="flex justify-between items-center">
                <div>
                    <h1 className="text-3xl font-bold text-white font-cyber tracking-wide">
                        {t('home.greeting')}, {auth.user?.profile.given_name || auth.user?.profile.name || 'User'}
                    </h1>
                    <p className="text-gray-400 mt-1 font-mono text-xs opacity-70">ID: {accountId}</p>
                </div>
                <div className="flex items-center gap-4">
                    <div className="hidden lg:block px-4 py-2 rounded-full border border-neon-green/20 bg-neon-green/5 text-neon-green text-sm font-mono animate-pulse">
                        ● {t('home.systemOnline')}
                    </div>
                </div>
            </div>

            <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
                {/* Main Column */}
                <div className="lg:col-span-2 space-y-8">
                    {/* Balance Card */}
                    <motion.div
                        initial={{ scale: 0.95, opacity: 0 }}
                        animate={{ scale: 1, opacity: 1 }}
                        transition={{ duration: 0.5 }}
                        className="p-8 rounded-3xl bg-cyber-gray/50 backdrop-blur-xl border border-neon-blue/20 shadow-[0_0_30px_rgba(0,243,255,0.1)] relative overflow-hidden group"
                    >
                        <div className="absolute -right-20 -top-20 w-64 h-64 bg-neon-blue/10 rounded-full blur-3xl group-hover:bg-neon-blue/20 transition-all duration-700" />

                        <div className="relative z-10">
                            <h2 className="text-gray-400 font-cyber tracking-widest text-sm uppercase mb-2 flex items-center gap-2">
                                <Wallet className="w-4 h-4 text-neon-blue" />
                                {t('home.balance')}
                            </h2>
                            <div className="flex items-baseline gap-2">
                                <span className="text-4xl text-gray-500 font-light">{account?.currency === 'EUR' ? '€' : '$'}</span>
                                <span className="text-6xl lg:text-7xl font-bold font-cyber bg-clip-text text-transparent bg-gradient-to-r from-white via-white to-gray-400 text-glow">
                                    {account?.balance || '0.00'}
                                </span>
                            </div>
                            <div className="mt-3 flex items-center gap-3 text-xs text-gray-500">
                                <span className="px-2 py-1 rounded-full bg-white/5 border border-white/5">
                                    {account?.accountType || 'CHECKING'}
                                </span>
                                <span className={clsx(
                                    "px-2 py-1 rounded-full border",
                                    account?.status === 'ACTIVE'
                                        ? "bg-neon-green/5 border-neon-green/20 text-neon-green"
                                        : "bg-red-500/5 border-red-500/20 text-red-400"
                                )}>
                                    {account?.status || 'ACTIVE'}
                                </span>
                            </div>
                        </div>
                    </motion.div>

                    <div>
                        <h3 className="text-xl font-cyber text-white mb-6 flex items-center gap-2">
                            <span className="w-1 h-6 bg-neon-purple rounded-full shadow-[0_0_10px_#bc13fe]" />
                            {t('home.recentActivity')}
                        </h3>
                        {historyLoading ? (
                            <TransactionListSkeleton rows={4} />
                        ) : (
                            <TransactionTable transactions={history?.transactions} isLoading={false} />
                        )}
                    </div>
                </div>

                {/* Right Column Action Panel */}
                <div className="space-y-6">
                    <h3 className="text-lg font-cyber text-gray-400 uppercase tracking-widest pl-1">{t('home.actions')}</h3>
                    <div className="grid grid-cols-2 lg:grid-cols-1 gap-4">
                        <button
                            onClick={() => navigate('/transfer')}
                            className="flex flex-col items-center justify-center gap-3 p-6 rounded-2xl bg-cyber-gray/30 border border-white/5 hover:bg-neon-blue/20 hover:border-neon-blue/50 hover:text-neon-blue transition-all group"
                        >
                            <div className="p-3 rounded-xl bg-white/5 group-hover:bg-neon-blue/20"><ArrowUpRight /></div>
                            <span className="font-cyber text-sm">{t('home.transfer')}</span>
                        </button>
                        <button
                            onClick={() => { setActiveModal('deposit'); setFormError(''); }}
                            className="flex flex-col items-center justify-center gap-3 p-6 rounded-2xl bg-cyber-gray/30 border border-white/5 hover:bg-neon-green/20 hover:border-neon-green/50 hover:text-neon-green transition-all group"
                        >
                            <div className="p-3 rounded-xl bg-white/5 group-hover:bg-neon-green/20"><ArrowDownLeft /></div>
                            <span className="font-cyber text-sm">{t('home.deposit')}</span>
                        </button>
                        <button
                            onClick={() => { setActiveModal('withdraw'); setFormError(''); }}
                            className="flex flex-col items-center justify-center gap-3 p-6 rounded-2xl bg-cyber-gray/30 border border-white/5 hover:bg-neon-pink/20 hover:border-neon-pink/50 hover:text-neon-pink transition-all group"
                        >
                            <div className="p-3 rounded-xl bg-white/5 group-hover:bg-neon-pink/20"><TrendingUp className="rotate-180" /></div>
                            <span className="font-cyber text-sm">{t('home.withdraw')}</span>
                        </button>
                    </div>
                </div>
            </div>

            {/* Shared Action Modal */}
            <Modal
                isOpen={!!activeModal}
                onClose={() => { setActiveModal(null); setFormError(''); }}
                title={activeModal === 'deposit' ? t('modal.deposit') : t('modal.withdraw')}
            >
                <form onSubmit={handleTransaction} className="space-y-6">
                    <Input
                        label={t('modal.amount')}
                        type="number"
                        value={amount}
                        onChange={(e) => { setAmount(e.target.value); setFormError(''); }}
                        className="text-right text-2xl font-mono"
                        error={formError}
                        min="0.01"
                        step="0.01"
                        autoFocus
                    />
                    <Input
                        label={t('modal.description')}
                        value={description}
                        onChange={(e) => setDescription(e.target.value)}
                    />

                    <div className="flex gap-4 pt-4">
                        <button
                            type="button"
                            onClick={() => { setActiveModal(null); setFormError(''); }}
                            className="flex-1 py-3 rounded-xl border border-white/10 hover:bg-white/5 text-gray-400 transition-colors"
                        >
                            {t('modal.cancel')}
                        </button>
                        <button
                            type="submit"
                            disabled={deposit.isPending || withdraw.isPending || !amount}
                            className={clsx(
                                "flex-1 py-3 rounded-xl font-cyber font-bold text-black transition-all",
                                activeModal === 'deposit'
                                    ? "bg-neon-green hover:bg-white hover:shadow-neon-green"
                                    : "bg-neon-pink hover:bg-white hover:shadow-neon-pink",
                                (deposit.isPending || withdraw.isPending) && "opacity-50 cursor-wait"
                            )}
                        >
                            {deposit.isPending || withdraw.isPending ? t('modal.processing') : t('modal.confirm')}
                        </button>
                    </div>
                </form>
            </Modal>
        </div>
    );
};
