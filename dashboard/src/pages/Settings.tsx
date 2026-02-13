import { useAccount } from '../hooks/useBanking';
import { useAuth } from 'react-oidc-context';
import { User, Shield, CreditCard, Mail } from 'lucide-react';

export const Settings = () => {
    const auth = useAuth();
    const accountId = localStorage.getItem('accountId');
    const { data: account } = useAccount(accountId || '');

    if (!accountId) return <div className="text-center py-20 text-gray-500">PLEASE_LINK_ACCOUNT</div>;

    return (
        <div className="max-w-4xl mx-auto space-y-8">
            <h1 className="text-3xl font-bold text-white font-cyber tracking-wide mb-8">
                System Configuration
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
                                {auth.user?.profile.name || 'Unknown Pilot'}
                            </h3>
                            <p className="text-xs text-gray-400 font-mono">
                                {auth.user?.profile.preferred_username || 'n/a'}
                            </p>
                        </div>
                    </div>

                    <div className="space-y-4">
                        <div className="flex justify-between p-3 rounded-xl bg-white/5 border border-white/5">
                            <span className="text-gray-400 text-sm flex items-center gap-2">
                                <Mail className="w-3 h-3" /> Email
                            </span>
                            <span className="text-white font-mono text-sm">{auth.user?.profile.email}</span>
                        </div>
                        <div className="flex justify-between p-3 rounded-xl bg-white/5 border border-white/5">
                            <span className="text-gray-400 text-sm">Account ID</span>
                            <span className="text-white font-mono text-sm">{account?.accountId}</span>
                        </div>
                        <div className="flex justify-between p-3 rounded-xl bg-white/5 border border-white/5">
                            <span className="text-gray-400 text-sm">Status</span>
                            <span className={`text-sm font-bold ${account?.status === 'ACTIVE' ? 'text-neon-green' : 'text-red-500'}`}>
                                {account?.status}
                            </span>
                        </div>
                        <div className="flex justify-between p-3 rounded-xl bg-white/5 border border-white/5">
                            <span className="text-gray-400 text-sm">Currency</span>
                            <span className="text-white font-mono text-sm">{account?.currency}</span>
                        </div>
                    </div>
                </div>

                {/* Security & Notifications (Mock) */}
                <div className="space-y-6">
                    <div className="bg-cyber-gray/30 border border-white/5 rounded-3xl p-6 backdrop-blur-sm flex items-center justify-between group pointer-events-none opacity-50">
                        <div className="flex items-center gap-4">
                            <Shield className="w-6 h-6 text-neon-purple" />
                            <div>
                                <h4 className="text-white font-cyber text-sm">OIDC Security</h4>
                                <p className="text-xs text-gray-500">Authenticated via Keycloak</p>
                            </div>
                        </div>
                        <div className="w-10 h-6 bg-neon-purple/20 rounded-full border border-neon-purple/50 relative">
                            <div className="absolute right-1 top-1 w-4 h-4 bg-neon-purple rounded-full shadow-[0_0_5px_#bc13fe]" />
                        </div>
                    </div>

                    <div className="bg-cyber-gray/30 border border-white/5 rounded-3xl p-6 backdrop-blur-sm flex items-center justify-between group pointer-events-none opacity-50">
                        <div className="flex items-center gap-4">
                            <CreditCard className="w-6 h-6 text-neon-pink" />
                            <div>
                                <h4 className="text-white font-cyber text-sm">Virtual Cards</h4>
                                <p className="text-xs text-gray-500">Generate disposable numbers</p>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    );
};
