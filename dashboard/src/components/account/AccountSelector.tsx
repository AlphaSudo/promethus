import { useState, useRef, useEffect } from 'react';
import { ChevronDown, Wallet } from 'lucide-react';
import clsx from 'clsx';
import type { AccountSummary } from '../../lib/types';

interface AccountSelectorProps {
    accounts: AccountSummary[];
    selectedAccountId: string | null;
    onSelect: (accountId: string) => void;
    isLoading?: boolean;
    className?: string;
}

export function AccountSelector({
    accounts,
    selectedAccountId,
    onSelect,
    isLoading,
    className,
}: AccountSelectorProps) {
    const [open, setOpen] = useState(false);
    const ref = useRef<HTMLDivElement>(null);

    useEffect(() => {
        const handleClickOutside = (e: MouseEvent) => {
            if (ref.current && !ref.current.contains(e.target as Node)) setOpen(false);
        };
        document.addEventListener('mousedown', handleClickOutside);
        return () => document.removeEventListener('mousedown', handleClickOutside);
    }, []);

    const active = accounts.find((a) => a.accountId === selectedAccountId) ?? accounts[0];

    if (isLoading || !active) {
        return (
            <div
                className={clsx(
                    'flex items-center gap-2 px-3 py-2 rounded-xl border animate-pulse',
                    className
                )}
                style={{
                    backgroundColor: 'var(--bg-elevated)',
                    borderColor: 'var(--border-primary)',
                }}
            >
                <div className="w-8 h-8 rounded-lg bg-white/10" />
                <div className="h-4 w-24 rounded bg-white/10" />
            </div>
        );
    }

    const label = active.nickname?.trim() || `${active.accountType} • ${active.accountId.slice(0, 8)}...`;
    const color = active.colorHex || 'var(--accent-blue)';

    return (
        <div className={clsx('relative', className)} ref={ref}>
            <button
                type="button"
                onClick={() => setOpen((o) => !o)}
                className="flex items-center gap-2 w-full px-3 py-2 rounded-xl border transition-colors text-left"
                style={{
                    backgroundColor: 'var(--bg-elevated)',
                    borderColor: 'var(--border-primary)',
                    color: 'var(--text-primary)',
                }}
                id="account-selector-button"
                aria-haspopup="listbox"
                aria-expanded={open}
            >
                <div
                    className="w-8 h-8 rounded-lg flex items-center justify-center flex-shrink-0"
                    style={{ backgroundColor: color + '30', borderLeft: `3px solid ${color}` }}
                >
                    <Wallet className="w-4 h-4" style={{ color }} />
                </div>
                <span className="flex-1 truncate font-medium text-sm">{label}</span>
                <ChevronDown className={clsx('w-4 h-4 flex-shrink-0 opacity-70 transition-transform', open && 'rotate-180')} />
            </button>
            {open && (
                <div
                    className="absolute top-full left-0 right-0 mt-1 py-1 rounded-xl border shadow-xl z-50"
                    style={{
                        backgroundColor: 'var(--bg-secondary)',
                        borderColor: 'var(--border-primary)',
                    }}
                    role="listbox"
                >
                    {accounts.map((acc) => {
                        const isSelected = acc.accountId === selectedAccountId;
                        const accLabel = acc.nickname?.trim() || `${acc.accountType} • ${acc.accountId.slice(0, 8)}...`;
                        const accColor = acc.colorHex || 'var(--accent-blue)';
                        return (
                            <button
                                key={acc.accountId}
                                type="button"
                                role="option"
                                aria-selected={isSelected}
                                onClick={() => {
                                    onSelect(acc.accountId);
                                    setOpen(false);
                                }}
                                className={clsx(
                                    'flex items-center gap-2 w-full px-3 py-2 text-left text-sm transition-colors',
                                    isSelected && 'font-semibold'
                                )}
                                style={{
                                    color: isSelected ? 'var(--accent-blue)' : 'var(--text-secondary)',
                                    backgroundColor: isSelected ? 'rgba(0,243,255,0.08)' : 'transparent',
                                }}
                            >
                                <div
                                    className="w-6 h-6 rounded flex-shrink-0"
                                    style={{ backgroundColor: accColor + '40', borderLeft: `2px solid ${accColor}` }}
                                />
                                <span className="truncate">{accLabel}</span>
                                {acc.isPrimary && (
                                    <span className="text-xs ml-1 opacity-80" style={{ color: 'var(--accent-blue)' }}>
                                        Primary
                                    </span>
                                )}
                            </button>
                        );
                    })}
                </div>
            )}
        </div>
    );
}
