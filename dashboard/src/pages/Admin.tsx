import { useTranslation } from 'react-i18next';
import { useUserRole } from '../hooks/useUserAccount';
import { Navigate } from 'react-router-dom';
import { motion } from 'framer-motion';
import { Users, Activity, Shield, Database, Server, Heart } from 'lucide-react';

export const Admin = () => {
    const { t } = useTranslation();
    const role = useUserRole();

    // Only admins can access this page
    if (role !== 'admin') {
        return <Navigate to="/" replace />;
    }

    const stats = [
        {
            label: t('admin.systemHealth'),
            value: t('admin.healthy'),
            icon: Heart,
            color: 'text-neon-green',
            bg: 'bg-neon-green/10',
            border: 'border-neon-green/20',
        },
        {
            label: 'PostgreSQL',
            value: 'Connected',
            icon: Database,
            color: 'text-neon-blue',
            bg: 'bg-neon-blue/10',
            border: 'border-neon-blue/20',
        },
        {
            label: 'Redis',
            value: 'Connected',
            icon: Server,
            color: 'text-neon-purple',
            bg: 'bg-neon-purple/10',
            border: 'border-neon-purple/20',
        },
        {
            label: 'Casdoor',
            value: 'Active',
            icon: Shield,
            color: 'text-amber-400',
            bg: 'bg-amber-400/10',
            border: 'border-amber-400/20',
        },
    ];

    return (
        <div className="space-y-8">
            <div className="flex items-center justify-between">
                <div>
                    <h1 className="text-3xl font-bold text-white font-cyber tracking-wide">
                        {t('admin.title')}
                    </h1>
                    <p className="text-gray-400 mt-1 text-sm">System overview and management</p>
                </div>
                <div className="px-4 py-2 rounded-full border border-amber-400/30 bg-amber-400/10 text-amber-400 text-xs font-cyber font-bold tracking-wide">
                    ADMIN ACCESS
                </div>
            </div>

            {/* System Health Grid */}
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
                {stats.map((stat, i) => (
                    <motion.div
                        key={stat.label}
                        initial={{ opacity: 0, y: 20 }}
                        animate={{ opacity: 1, y: 0 }}
                        transition={{ delay: i * 0.1 }}
                        className={`p-6 rounded-2xl bg-cyber-gray/30 border ${stat.border} backdrop-blur-sm`}
                    >
                        <div className="flex items-center gap-3 mb-3">
                            <div className={`p-2 rounded-lg ${stat.bg}`}>
                                <stat.icon className={`w-5 h-5 ${stat.color}`} />
                            </div>
                            <span className="text-gray-400 text-sm font-cyber">{stat.label}</span>
                        </div>
                        <p className={`text-lg font-bold font-cyber ${stat.color}`}>
                            {stat.value}
                        </p>
                    </motion.div>
                ))}
            </div>

            {/* Quick Links */}
            <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                <motion.div
                    initial={{ opacity: 0, x: -20 }}
                    animate={{ opacity: 1, x: 0 }}
                    transition={{ delay: 0.4 }}
                    className="p-6 rounded-2xl bg-cyber-gray/30 border border-white/5 backdrop-blur-sm"
                >
                    <div className="flex items-center gap-3 mb-4">
                        <Users className="w-6 h-6 text-neon-blue" />
                        <h3 className="text-lg font-cyber text-white">{t('admin.manageUsers')}</h3>
                    </div>
                    <p className="text-gray-400 text-sm mb-4">View and manage user accounts, roles, and permissions.</p>
                    <a
                        href="http://localhost:8000"
                        target="_blank"
                        rel="noopener noreferrer"
                        className="inline-flex items-center gap-2 px-4 py-2 rounded-lg bg-neon-blue/10 text-neon-blue text-sm font-cyber hover:bg-neon-blue/20 transition-colors border border-neon-blue/20"
                    >
                        Open Casdoor Console →
                    </a>
                </motion.div>

                <motion.div
                    initial={{ opacity: 0, x: 20 }}
                    animate={{ opacity: 1, x: 0 }}
                    transition={{ delay: 0.5 }}
                    className="p-6 rounded-2xl bg-cyber-gray/30 border border-white/5 backdrop-blur-sm"
                >
                    <div className="flex items-center gap-3 mb-4">
                        <Activity className="w-6 h-6 text-neon-purple" />
                        <h3 className="text-lg font-cyber text-white">{t('admin.systemHealth')}</h3>
                    </div>
                    <p className="text-gray-400 text-sm mb-4">Monitor service health, metrics, and performance.</p>
                    <a
                        href="http://localhost:8082/actuator/health"
                        target="_blank"
                        rel="noopener noreferrer"
                        className="inline-flex items-center gap-2 px-4 py-2 rounded-lg bg-neon-purple/10 text-neon-purple text-sm font-cyber hover:bg-neon-purple/20 transition-colors border border-neon-purple/20"
                    >
                        Health Endpoint →
                    </a>
                </motion.div>
            </div>
        </div>
    );
};
