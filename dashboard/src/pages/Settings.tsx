import { useAuth } from 'react-oidc-context';
import { useTranslation } from 'react-i18next';
import { useUserAccount } from '../hooks/useUserAccount';
import { User, Shield, CreditCard, Mail } from 'lucide-react';

export const Settings = () => {
    const auth = useAuth();
    const { t } = useTranslation();
    const { account, isLoading } = useUserAccount();

    if (isLoading) {
        return <div className="text-center py-20 text-gray-400 font-cyber">{t('common.loading')}</div>;
    }

    return (
        <div className="max-w-4xl mx-auto space-y-8">
            <h1 className="text-3xl font-bold text-white font-cyber tracking-wide mb-8">
                {t('settings.title')}
            </h1>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                {/* Profile Card */}
                <div className="bg-cyber-gray/30 border border-white/5 rounded-3xl p-6 backdrop-blur-sm">
                    <div className="flex items-center gap-4 mb-6">
                        <div className="w-12 h-12 rounded-full bg-neon-blue/10 flex items-center justify-center text-neon-blue border border-neon-blue/20">
                            <User className="w-6 h-6" />
                        </div>
                        <div>
                            <h3 className="text-lg font-cyber text-white">
                                {auth.user?.profile.name || 'User'}
                            </h3>
                            <p className="text-xs text-gray-400 font-mono">
                                {auth.user?.profile.preferred_username || 'n/a'}
                            </p>
                        </div>
                    </div>

                    <div className="space-y-4">
                        <div className="flex justify-between p-3 rounded-xl bg-white/5 border border-white/5">
                            <span className="text-gray-400 text-sm flex items-center gap-2">
                                <Mail className="w-3 h-3" /> {t('settings.email')}
                            </span>
                            <span className="text-white font-mono text-sm">{auth.user?.profile.email}</span>
                        </div>
                        <div className="flex justify-between p-3 rounded-xl bg-white/5 border border-white/5">
                            <span className="text-gray-400 text-sm">{t('settings.accountId')}</span>
                            <span className="text-white font-mono text-sm">{account?.accountId}</span>
                        </div>
                        <div className="flex justify-between p-3 rounded-xl bg-white/5 border border-white/5">
                            <span className="text-gray-400 text-sm">{t('settings.status')}</span>
                            <span className={`text-sm font-bold ${account?.status === 'ACTIVE' ? 'text-neon-green' : 'text-red-500'}`}>
                                {account?.status}
                            </span>
                        </div>
                        <div className="flex justify-between p-3 rounded-xl bg-white/5 border border-white/5">
                            <span className="text-gray-400 text-sm">{t('settings.currency')}</span>
                            <span className="text-white font-mono text-sm">{account?.currency}</span>
                        </div>
                    </div>
                </div>

                {/* Security & System */}
                <div className="space-y-6">
                    <div className="bg-cyber-gray/30 border border-white/5 rounded-3xl p-6 backdrop-blur-sm flex items-center justify-between">
                        <div className="flex items-center gap-4">
                            <Shield className="w-6 h-6 text-neon-purple" />
                            <div>
                                <h4 className="text-white font-cyber text-sm">{t('settings.security')}</h4>
                                <p className="text-xs text-gray-500">{t('settings.authenticatedVia')}</p>
                            </div>
                        </div>
                        <div className="w-10 h-6 bg-neon-purple/20 rounded-full border border-neon-purple/50 relative">
                            <div className="absolute right-1 top-1 w-4 h-4 bg-neon-purple rounded-full shadow-[0_0_5px_#bc13fe]" />
                        </div>
                    </div>

                    <div className="bg-cyber-gray/30 border border-white/5 rounded-3xl p-6 backdrop-blur-sm flex items-center justify-between pointer-events-none opacity-50">
                        <div className="flex items-center gap-4">
                            <CreditCard className="w-6 h-6 text-neon-pink" />
                            <div>
                                <h4 className="text-white font-cyber text-sm">Virtual Cards</h4>
                                <p className="text-xs text-gray-500">Coming Soon</p>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    );
};
