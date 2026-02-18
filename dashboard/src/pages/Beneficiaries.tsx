import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { UserPlus, Trash2, User } from 'lucide-react';
import { motion } from 'framer-motion';
import { useBeneficiaries } from '../hooks/useBeneficiaries';
import { Modal } from '../components/ui/Modal';
import { Input } from '../components/ui/Input';
import { PageSkeleton } from '../components/ui/Skeleton';
import { toast } from 'sonner';
import type { Beneficiary } from '../lib/types';

const UUID_REGEX = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

export const Beneficiaries = () => {
    const { t } = useTranslation();
    const { beneficiaries, isLoading, create, delete: deleteBeneficiary, isCreating } = useBeneficiaries();
    const [showAdd, setShowAdd] = useState(false);
    const [name, setName] = useState('');
    const [targetAccountId, setTargetAccountId] = useState('');
    const [accountNumber, setAccountNumber] = useState('');
    const [group, setGroup] = useState('OTHER');
    const [error, setError] = useState('');

    const handleAdd = async () => {
        setError('');
        if (!name.trim()) {
            setError('Name is required');
            return;
        }
        const tid = targetAccountId.trim();
        if (!UUID_REGEX.test(tid)) {
            setError('Enter a valid account ID (UUID)');
            return;
        }
        try {
            await create({ name: name.trim(), targetAccountId: tid, accountNumber: accountNumber.trim() || undefined, beneficiaryGroup: group });
            toast.success('Beneficiary added');
            setShowAdd(false);
            setName('');
            setTargetAccountId('');
            setAccountNumber('');
        } catch (e: any) {
            toast.error(e?.response?.data?.message || e?.message || 'Failed to add');
        }
    };

    const handleDelete = async (b: Beneficiary) => {
        if (!confirm(`Remove ${b.name}?`)) return;
        try {
            await deleteBeneficiary(b.id);
            toast.success('Beneficiary removed');
        } catch (e: any) {
            toast.error(e?.response?.data?.message || 'Failed to remove');
        }
    };

    if (isLoading) return <PageSkeleton />;

    return (
        <div className="max-w-4xl mx-auto space-y-6">
            <div className="flex justify-between items-center">
                <h1 className="text-3xl font-bold font-cyber tracking-wide" style={{ color: 'var(--text-primary)' }}>
                    {t('nav.beneficiaries')}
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
                    <UserPlus className="w-4 h-4" /> Add beneficiary
                </button>
            </div>

            <p className="text-sm" style={{ color: 'var(--text-muted)' }}>
                Save recipients to send money quickly from the Transfer page.
            </p>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                {beneficiaries.map((b) => (
                    <motion.div
                        key={b.id}
                        initial={{ opacity: 0, y: 10 }}
                        animate={{ opacity: 1, y: 0 }}
                        className="rounded-2xl border p-5 flex items-center justify-between"
                        style={{ backgroundColor: 'var(--bg-secondary)', borderColor: 'var(--border-primary)' }}
                    >
                        <div className="flex items-center gap-3">
                            <div
                                className="w-12 h-12 rounded-xl flex items-center justify-center"
                                style={{ backgroundColor: (b.color || 'var(--accent-blue)') + '30' }}
                            >
                                <User className="w-6 h-6" style={{ color: b.color || 'var(--accent-blue)' }} />
                            </div>
                            <div>
                                <p className="font-semibold" style={{ color: 'var(--text-primary)' }}>{b.name}</p>
                                <p className="text-xs font-mono" style={{ color: 'var(--text-muted)' }}>
                                    {b.targetAccountId.slice(0, 8)}...
                                </p>
                                <span className="text-xs px-2 py-0.5 rounded" style={{ backgroundColor: 'var(--bg-elevated)', color: 'var(--text-secondary)' }}>
                                    {b.beneficiaryGroup}
                                </span>
                            </div>
                        </div>
                        <button
                            onClick={() => handleDelete(b)}
                            className="p-2 rounded-lg border transition-colors hover:border-red-500"
                            style={{ borderColor: 'var(--border-primary)', color: 'var(--text-muted)' }}
                        >
                            <Trash2 className="w-4 h-4" />
                        </button>
                    </motion.div>
                ))}
            </div>

            {beneficiaries.length === 0 && (
                <p className="text-center py-8" style={{ color: 'var(--text-muted)' }}>
                    No beneficiaries yet. Add one to transfer money quickly.
                </p>
            )}

            <Modal
                isOpen={showAdd}
                onClose={() => setShowAdd(false)}
                title="Add beneficiary"
            >
                <div className="space-y-4">
                    <Input label="Name" value={name} onChange={(e) => setName(e.target.value)} placeholder="Recipient name" />
                    <Input
                        label="Account ID (UUID)"
                        value={targetAccountId}
                        onChange={(e) => setTargetAccountId(e.target.value)}
                        placeholder="xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx"
                    />
                    <Input
                        label="Account number (optional)"
                        value={accountNumber}
                        onChange={(e) => setAccountNumber(e.target.value)}
                        placeholder="Optional reference"
                    />
                    <div>
                        <label className="block text-sm mb-1.5" style={{ color: 'var(--text-secondary)' }}>Group</label>
                        <select
                            value={group}
                            onChange={(e) => setGroup(e.target.value)}
                            className="w-full rounded-xl border-2 px-4 py-3 font-mono text-sm focus:outline-none transition-all duration-200"
                            style={{
                                backgroundColor: 'var(--input-bg)',
                                borderColor: 'var(--border-primary)',
                                color: 'var(--text-primary)',
                            }}
                            onFocus={(e) => { e.currentTarget.style.borderColor = 'var(--accent-blue)'; }}
                            onBlur={(e) => { e.currentTarget.style.borderColor = 'var(--border-primary)'; }}
                        >
                            <option value="OTHER" style={{ backgroundColor: 'var(--bg-secondary)', color: 'var(--text-primary)' }}>Other</option>
                            <option value="FAMILY" style={{ backgroundColor: 'var(--bg-secondary)', color: 'var(--text-primary)' }}>Family</option>
                            <option value="FRIENDS" style={{ backgroundColor: 'var(--bg-secondary)', color: 'var(--text-primary)' }}>Friends</option>
                            <option value="BUSINESS" style={{ backgroundColor: 'var(--bg-secondary)', color: 'var(--text-primary)' }}>Business</option>
                        </select>
                    </div>
                    {error && <p className="text-sm text-red-400">{error}</p>}
                    <div className="flex gap-2 justify-end">
                        <button type="button" onClick={() => setShowAdd(false)} className="px-4 py-2 rounded-xl border" style={{ borderColor: 'var(--border-primary)', color: 'var(--text-secondary)' }}>Cancel</button>
                        <button type="button" onClick={handleAdd} disabled={isCreating} className="px-4 py-2 rounded-xl border" style={{ borderColor: 'var(--accent-blue)', color: 'var(--accent-blue)' }}>{isCreating ? 'Adding...' : 'Add'}</button>
                    </div>
                </div>
            </Modal>
        </div>
    );
};
