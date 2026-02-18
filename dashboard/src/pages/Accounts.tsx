import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Wallet, Plus, Star, Edit2, Check } from 'lucide-react';
import { motion } from 'framer-motion';
import { useActiveAccount, useUpdateAccountPreferences } from '../hooks/useAccounts';
import { useUserAccount } from '../hooks/useUserAccount';
import { bankingApi } from '../lib/api';
import { Modal } from '../components/ui/Modal';
import { Input } from '../components/ui/Input';
import { PageSkeleton } from '../components/ui/Skeleton';
import { toast } from 'sonner';
import { Currency } from '../lib/types';
import type { AccountSummary } from '../lib/types';

const COLOR_OPTIONS = [
    '#0ea5e9', // cyan/blue
    '#22c55e', // green
    '#f97316', // orange
    '#eab308', // yellow
    '#a855f7', // purple
    '#ec4899', // pink
    '#6b7280', // gray
] as const;

export const Accounts = () => {
    const { t } = useTranslation();
    const { account: userAccount } = useUserAccount();
    const { accounts, isLoading, ownerId, refetch } = useActiveAccount();
    const updatePrefs = useUpdateAccountPreferences();
    const [showAdd, setShowAdd] = useState(false);
    const [editing, setEditing] = useState<AccountSummary | null>(null);
    const [nickname, setNickname] = useState('');
    const [colorHex, setColorHex] = useState('');
    const [isPrimary, setIsPrimary] = useState(false);

    const handleCreateAccount = async () => {
        if (!ownerId || !userAccount) return;
        try {
            await bankingApi.createAccount({
                ownerId,
                currency: userAccount.currency as Currency,
                accountType: 'CHECKING',
            });
            toast.success('Account created');
            refetch();
            setShowAdd(false);
        } catch (e: any) {
            toast.error(e?.response?.data?.message || 'Failed to create account');
        }
    };

    const handleSavePreferences = async () => {
        if (!editing) return;
        try {
            await updatePrefs.mutateAsync({
                accountId: editing.accountId,
                nickname: nickname || null,
                colorHex: colorHex || null,
                isPrimary,
            });
            toast.success('Preferences updated');
            setEditing(null);
            refetch();
        } catch (e: any) {
            toast.error(e?.response?.data?.message || 'Failed to update');
        }
    };

    const openEdit = (acc: AccountSummary) => {
        setEditing(acc);
        setNickname(acc.nickname ?? '');
        setColorHex(acc.colorHex ?? '');
        setIsPrimary(acc.isPrimary);
    };

    if (isLoading) return <PageSkeleton />;

    return (
        <div className="max-w-4xl mx-auto space-y-6">
            <div className="flex justify-between items-center">
                <h1 className="text-3xl font-bold font-cyber tracking-wide" style={{ color: 'var(--text-primary)' }}>
                    {t('nav.accounts')}
                </h1>
                <button
                    onClick={() => setShowAdd(true)}
                    className="flex items-center gap-2 px-4 py-2 rounded-xl border transition-colors"
                    style={{
                        backgroundColor: 'var(--bg-elevated)',
                        borderColor: 'var(--accent-blue)',
                        color: 'var(--accent-blue)',
                    }}
                >
                    <Plus className="w-4 h-4" /> Add account
                </button>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                {accounts.map((acc) => (
                    <motion.div
                        key={acc.accountId}
                        initial={{ opacity: 0, y: 10 }}
                        animate={{ opacity: 1, y: 0 }}
                        className="rounded-2xl border p-5 flex items-center justify-between"
                        style={{
                            backgroundColor: 'var(--bg-secondary)',
                            borderColor: acc.colorHex ? `${acc.colorHex}40` : 'var(--border-primary)',
                        }}
                    >
                        <div className="flex items-center gap-3">
                            <div
                                className="w-12 h-12 rounded-xl flex items-center justify-center"
                                style={{ backgroundColor: (acc.colorHex || 'var(--accent-blue)') + '30' }}
                            >
                                <Wallet className="w-6 h-6" style={{ color: acc.colorHex || 'var(--accent-blue)' }} />
                            </div>
                            <div>
                                <p className="font-semibold" style={{ color: 'var(--text-primary)' }}>
                                    {acc.nickname?.trim() || acc.accountType}
                                </p>
                                <p className="text-sm font-mono" style={{ color: 'var(--text-muted)' }}>
                                    {acc.accountId.slice(0, 8)}...
                                </p>
                                <p className="text-lg font-bold mt-1" style={{ color: 'var(--accent-green)' }}>
                                    {acc.balance} {acc.currency}
                                </p>
                            </div>
                        </div>
                        <div className="flex items-center gap-2">
                            {acc.isPrimary && (
                                <span className="flex items-center gap-1 text-xs" style={{ color: 'var(--accent-blue)' }}>
                                    <Star className="w-3 h-3 fill-current" /> Primary
                                </span>
                            )}
                            <button
                                onClick={() => openEdit(acc)}
                                className="p-2 rounded-lg border transition-colors"
                                style={{ borderColor: 'var(--border-primary)', color: 'var(--text-secondary)' }}
                            >
                                <Edit2 className="w-4 h-4" />
                            </button>
                        </div>
                    </motion.div>
                ))}
            </div>

            <Modal
                isOpen={showAdd}
                onClose={() => setShowAdd(false)}
                title="Create account"
            >
                <div className="space-y-4">
                    <p className="text-sm" style={{ color: 'var(--text-secondary)' }}>
                        Create a new CHECKING account in {userAccount?.currency ?? 'USD'}.
                    </p>
                    <div className="flex gap-2 justify-end">
                        <button type="button" onClick={() => setShowAdd(false)} className="px-4 py-2 rounded-xl border" style={{ borderColor: 'var(--border-primary)', color: 'var(--text-secondary)' }}>Cancel</button>
                        <button type="button" onClick={handleCreateAccount} className="px-4 py-2 rounded-xl border" style={{ borderColor: 'var(--accent-blue)', color: 'var(--accent-blue)' }}>Create</button>
                    </div>
                </div>
            </Modal>

            <Modal
                isOpen={!!editing}
                onClose={() => setEditing(null)}
                title="Edit account"
            >
                <div className="space-y-4">
                    <Input
                        label="Nickname"
                        value={nickname}
                        onChange={(e) => setNickname(e.target.value)}
                        placeholder="e.g. Main"
                    />
                    <div className="space-y-2">
                        <p className="text-sm" style={{ color: 'var(--text-secondary)' }}>Color</p>
                        <div className="flex flex-wrap gap-2">
                            {COLOR_OPTIONS.map((color) => {
                                const selected = colorHex === color;
                                return (
                                    <button
                                        key={color}
                                        type="button"
                                        onClick={() => setColorHex(selected ? '' : color)}
                                        className="w-8 h-8 rounded-lg flex items-center justify-center border transition-transform hover:scale-105"
                                        style={{
                                            backgroundColor: color,
                                            borderColor: selected ? 'white' : 'transparent',
                                        }}
                                    >
                                        {selected && <Check className="w-4 h-4 text-white" />}
                                    </button>
                                );
                            })}
                        </div>
                    </div>
                    <label className="flex items-center gap-2 cursor-pointer">
                        <input
                            type="checkbox"
                            checked={isPrimary}
                            onChange={(e) => setIsPrimary(e.target.checked)}
                        />
                        <span style={{ color: 'var(--text-secondary)' }}>Set as primary account</span>
                    </label>
                    <div className="flex gap-2 justify-end">
                        <button type="button" onClick={() => setEditing(null)} className="px-4 py-2 rounded-xl border" style={{ borderColor: 'var(--border-primary)', color: 'var(--text-secondary)' }}>Cancel</button>
                        <button type="button" onClick={handleSavePreferences} className="px-4 py-2 rounded-xl border" style={{ borderColor: 'var(--accent-blue)', color: 'var(--accent-blue)' }}>Save</button>
                    </div>
                </div>
            </Modal>
        </div>
    );
};
