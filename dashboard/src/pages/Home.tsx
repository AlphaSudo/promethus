import { useState } from 'react';
import { ArrowUpRight, ArrowDownLeft, Wallet, TrendingUp, LogOut } from 'lucide-react';
import { motion } from 'framer-motion';
import { useAuth } from 'react-oidc-context';
import { useAccount, useTransactions, useBankingMutations } from '../hooks/useBanking';
import { TransactionTable } from '../components/TransactionTable';
import { Modal } from '../components/ui/Modal';
import { Input } from '../components/ui/Input';
import clsx from 'clsx';
import { useNavigate } from 'react-router-dom';
import { Currency } from '../lib/types';

export const Home = () => {
    const auth = useAuth();
    const navigate = useNavigate();

    const [accountId, setAccountId] = useState(localStorage.getItem('accountId') || '');
    const [isLinkingAccount, setIsLinkingAccount] = useState(!localStorage.getItem('accountId'));

    // Modals state
    const [activeModal, setActiveModal] = useState<'deposit' | 'withdraw' | null>(null);
    const [amount, setAmount] = useState('');
    const [description, setDescription] = useState('');

    // Data Hooks
    const { data: account, isLoading: accountLoading, error: accountError } = useAccount(accountId);
    const { data: history, isLoading: historyLoading } = useTransactions(accountId, 0);
    const { deposit, withdraw } = useBankingMutations();

    const handleLinkAccount = (e: React.FormEvent) => {
        e.preventDefault();
        if (accountId.trim()) {
            localStorage.setItem('accountId', accountId);
            setIsLinkingAccount(false);
        }
    };

    const handleLogout = () => {
        auth.signoutRedirect();
        localStorage.removeItem('accountId');
    };

    const handleChangeAccount = () => {
        localStorage.removeItem('accountId');
        setAccountId('');
        setIsLinkingAccount(true);
    };

    // Handle Transaction
    const handleTransaction = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!amount || isNaN(Number(amount))) return;

        const modalType = activeModal;
        const reqData = {
            accountId,
            data: {
                amount: Number(amount),
                currency: (account?.currency || Currency.USD) as Currency,
                description: description || (modalType === 'deposit' ? 'Refill' : 'Cash Out')
            }
        };

        try {
            if (modalType === 'deposit') {
                await deposit.mutateAsync(reqData);
            } else if (modalType === 'withdraw') {
                await withdraw.mutateAsync(reqData);
            }
            setActiveModal(null);
            setAmount('');
            setDescription('');
        } catch (err) {
            console.error(err);
            // Toast handled globally via api.ts
        }
    };

    if (isLinkingAccount) {
        return (
            <div className="min-h-[80vh] flex flex-col items-center justify-center p-4">
                <motion.div
                    initial={{ scale: 0.9, opacity: 0 }}
                    animate={{ scale: 1, opacity: 1 }}
                    className="w-full max-w-md p-8 rounded-3xl bg-cyber-gray/50 border border-neon-blue/20 shadow-[0_0_50px_rgba(0,243,255,0.1)] backdrop-blur-xl"
                >
                    <div className="text-center mb-8">
                        <h1 className="text-3xl font-bold font-cyber text-white mb-2">
                            WELCOME, {auth.user?.profile.given_name?.toUpperCase() || 'USER'}
                        </h1>
                        <p className="text-gray-400">Please link your Account ID to continue</p>
                    </div>
                    <form onSubmit={handleLinkAccount} className="space-y-6">
                        <Input
                            label="Account ID"
                            value={accountId}
                            onChange={(e) => setAccountId(e.target.value)}
                            className="font-mono text-center text-lg"
                            autoFocus
                        />
                        <button
                            type="submit"
                            disabled={!accountId}
                            className="w-full py-4 rounded-xl bg-neon-blue text-cyber-black font-cyber font-bold hover:bg-white hover:shadow-[0_0_20px_rgba(0,243,255,0.5)] transition-all disabled:opacity-50 disabled:cursor-not-allowed"
                        >
                            ACCESS DASHBOARD
                        </button>
                        <button
                            type="button"
                            onClick={handleLogout}
                            className="w-full text-sm text-gray-500 hover:text-red-400 transition-colors"
                        >
                            Sign Out
                        </button>
                    </form>
                </motion.div>
            </div>
        );
    }

    if (accountError) {
        return (
            <div className="text-center py-20">
                <h2 className="text-red-500 font-cyber text-2xl mb-4">SYSTEM ERROR</h2>
                <p className="text-gray-400 mb-6">Could not retrieve account details. ID might be invalid.</p>
                <button onClick={handleChangeAccount} className="text-neon-blue hover:underline mr-4">
                    Change Account ID
                </button>
                <button onClick={handleLogout} className="text-red-400 hover:underline">
                    Logout
                </button>
            </div>
        );
    }

    return (
        <div className="space-y-8 pb-20">
            {/* Header */}
            <div className="flex justify-between items-center">
                <div>
                    <h1 className="text-3xl font-bold text-white font-cyber tracking-wide">
                        Good Evening, {auth.user?.profile.given_name || 'Pilot'}
                    </h1>
                    <p className="text-gray-400 mt-1 font-mono text-xs opacity-70">ID: {accountId}</p>
                </div>
                <div className="flex items-center gap-4">
                    <div className="hidden lg:block px-4 py-2 rounded-full border border-neon-green/20 bg-neon-green/5 text-neon-green text-sm font-mono animate-pulse">
                        ● SYSTEM ONLINE
                    </div>
                    <button onClick={handleLogout} className="p-2 hover:bg-white/5 rounded-lg text-gray-500 hover:text-red-400 transition-colors" title="Logout">
                        <LogOut className="w-5 h-5" />
                    </button>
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
                                Total Balance
                            </h2>
                            <div className="flex items-baseline gap-2">
                                <span className="text-4xl text-gray-500 font-light">{account?.currency === 'EUR' ? '€' : '$'}</span>
                                {accountLoading ? (
                                    <div className="h-16 w-48 bg-white/10 rounded animate-pulse inline-block" />
                                ) : (
                                    <span className="text-6xl lg:text-7xl font-bold font-cyber bg-clip-text text-transparent bg-gradient-to-r from-white via-white to-gray-400 text-glow">
                                        {account?.balance || '0.00'}
                                    </span>
                                )}
                            </div>
                        </div>
                    </motion.div>

                    <div>
                        <h3 className="text-xl font-cyber text-white mb-6 flex items-center gap-2">
                            <span className="w-1 h-6 bg-neon-purple rounded-full shadow-[0_0_10px_#bc13fe]" />
                            Recent Activity
                        </h3>
                        <TransactionTable transactions={history?.transactions} isLoading={historyLoading} />
                    </div>
                </div>

                {/* Right Column Action Panel */}
                <div className="space-y-6">
                    <h3 className="text-lg font-cyber text-gray-400 uppercase tracking-widest pl-1">Actions</h3>
                    <div className="grid grid-cols-2 lg:grid-cols-1 gap-4">
                        <button
                            onClick={() => navigate('/transfer')}
                            className="flex flex-col items-center justify-center gap-3 p-6 rounded-2xl bg-cyber-gray/30 border border-white/5 hover:bg-neon-blue/20 hover:border-neon-blue/50 hover:text-neon-blue transition-all group"
                        >
                            <div className="p-3 rounded-xl bg-white/5 group-hover:bg-neon-blue/20"><ArrowUpRight /></div>
                            <span className="font-cyber text-sm">TRANSFER</span>
                        </button>
                        <button
                            onClick={() => setActiveModal('deposit')}
                            className="flex flex-col items-center justify-center gap-3 p-6 rounded-2xl bg-cyber-gray/30 border border-white/5 hover:bg-neon-green/20 hover:border-neon-green/50 hover:text-neon-green transition-all group"
                        >
                            <div className="p-3 rounded-xl bg-white/5 group-hover:bg-neon-green/20"><ArrowDownLeft /></div>
                            <span className="font-cyber text-sm">DEPOSIT</span>
                        </button>
                        <button
                            onClick={() => setActiveModal('withdraw')}
                            className="flex flex-col items-center justify-center gap-3 p-6 rounded-2xl bg-cyber-gray/30 border border-white/5 hover:bg-neon-pink/20 hover:border-neon-pink/50 hover:text-neon-pink transition-all group"
                        >
                            <div className="p-3 rounded-xl bg-white/5 group-hover:bg-neon-pink/20"><TrendingUp className="rotate-180" /></div>
                            <span className="font-cyber text-sm">WITHDRAW</span>
                        </button>
                    </div>
                </div>
            </div>

            {/* Shared Action Modal */}
            <Modal
                isOpen={!!activeModal}
                onClose={() => setActiveModal(null)}
                title={activeModal === 'deposit' ? 'Add Funds' : 'Withdraw Cash'}
            >
                <form onSubmit={handleTransaction} className="space-y-6">
                    <Input
                        label="Amount"
                        type="number"
                        value={amount}
                        onChange={(e) => setAmount(e.target.value)}
                        className="text-right text-2xl font-mono"
                        autoFocus
                    />
                    <Input
                        label="Description (Optional)"
                        value={description}
                        onChange={(e) => setDescription(e.target.value)}
                    />

                    <div className="flex gap-4 pt-4">
                        <button
                            type="button"
                            onClick={() => setActiveModal(null)}
                            className="flex-1 py-3 rounded-xl border border-white/10 hover:bg-white/5 text-gray-400 transition-colors"
                        >
                            Cancel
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
                            {deposit.isPending || withdraw.isPending ? 'PROCESSING...' : 'CONFIRM'}
                        </button>
                    </div>
                </form>
            </Modal>
        </div>
    );
};
