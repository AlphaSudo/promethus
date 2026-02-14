import { useState } from 'react';
import { NavLink, Outlet, useLocation } from 'react-router-dom';
import {
    LayoutDashboard,
    ArrowLeftRight,
    CreditCard,
    Settings,
    LogOut,
    Menu,
    X,
    Zap,
    Sun,
    Moon,
    Languages,
    ShieldCheck,
} from 'lucide-react';
import clsx from 'clsx';
import { motion, AnimatePresence } from 'framer-motion';
import { useAuth } from 'react-oidc-context';
import { useTranslation } from 'react-i18next';
import { useQueryClient } from '@tanstack/react-query';
import { useTheme } from '../../lib/theme';
import { useUserRole } from '../../hooks/useUserAccount';
import { setAuthToken } from '../../lib/api';

const SidebarLink = ({ to, icon: Icon, children }: { to: string; icon: any; children: React.ReactNode }) => {
    return (
        <NavLink
            to={to}
            className={({ isActive }) =>
                clsx(
                    "flex items-center gap-3 px-4 py-3 rounded-xl transition-all duration-300 group",
                    isActive
                        ? "bg-neon-blue/10 text-neon-blue border border-neon-blue/50 shadow-[0_0_15px_rgba(0,243,255,0.3)]"
                        : "text-gray-400 hover:text-white hover:bg-white/5 hover:border-white/10 border border-transparent"
                )
            }
        >
            <Icon className="w-5 h-5 group-hover:drop-shadow-[0_0_5px_currentColor] transition-all" />
            <span className="font-medium tracking-wide font-cyber">{children}</span>
        </NavLink>
    );
};

export const DashboardLayout = () => {
    const [isMobileMenuOpen, setIsMobileMenuOpen] = useState(false);
    const location = useLocation();
    const auth = useAuth();
    const { t, i18n } = useTranslation();
    const { theme, toggleTheme } = useTheme();
    const role = useUserRole();
    const isRTL = i18n.language === 'ar';
    const queryClient = useQueryClient();

    const toggleLanguage = () => {
        i18n.changeLanguage(i18n.language === 'ar' ? 'en' : 'ar');
    };

    const handleLogout = async () => {
        setAuthToken(null);
        queryClient.clear();
        await auth.signoutRedirect();
    };

    return (
        <div className={clsx("flex min-h-screen bg-cyber-black text-white selection:bg-neon-green/30", isRTL && "flex-row-reverse")} dir={isRTL ? 'rtl' : 'ltr'}>
            {/* Mobile Menu Button */}
            <button
                onClick={() => setIsMobileMenuOpen(!isMobileMenuOpen)}
                className={clsx(
                    "lg:hidden fixed top-4 z-50 p-2 bg-cyber-gray/80 backdrop-blur-md rounded-lg border border-white/10 text-neon-blue",
                    isRTL ? "left-4" : "right-4"
                )}
            >
                {isMobileMenuOpen ? <X /> : <Menu />}
            </button>

            {/* Sidebar */}
            <aside
                className={clsx(
                    "fixed inset-y-0 z-40 w-72 bg-cyber-black/90 backdrop-blur-xl border-r border-white/5 transform transition-transform duration-300 lg:translate-x-0 lg:static",
                    isRTL ? "right-0 border-r-0 border-l border-white/5" : "left-0",
                    isMobileMenuOpen ? "translate-x-0" : (isRTL ? "translate-x-full" : "-translate-x-full")
                )}
            >
                <div className="h-full flex flex-col p-6 relative overflow-hidden">
                    {/* Background Glow Effect */}
                    <div className="absolute top-0 left-0 w-full h-1/2 bg-gradient-to-b from-neon-blue/5 to-transparent pointer-events-none" />

                    {/* Logo */}
                    <div className="flex items-center gap-3 mb-10 relative z-10 pl-2">
                        <div className="w-10 h-10 rounded-lg bg-gradient-to-br from-neon-blue to-neon-purple flex items-center justify-center shadow-[0_0_15px_rgba(0,243,255,0.5)]">
                            <Zap className="text-white w-6 h-6 fill-current" />
                        </div>
                        <div>
                            <h1 className="text-2xl font-bold font-cyber tracking-wider text-transparent bg-clip-text bg-gradient-to-r from-white to-gray-400">
                                PROMETHEUS
                            </h1>
                            <p className="text-xs text-neon-blue font-mono tracking-widest uppercase opacity-80">
                                Cyber Banking
                            </p>
                        </div>
                    </div>

                    {/* Navigation */}
                    <nav className="space-y-2 flex-1 relative z-10">
                        <SidebarLink to="/" icon={LayoutDashboard}>{t('nav.dashboard')}</SidebarLink>
                        <SidebarLink to="/transactions" icon={ArrowLeftRight}>{t('nav.transactions')}</SidebarLink>
                        <SidebarLink to="/transfer" icon={CreditCard}>{t('nav.transfer')}</SidebarLink>
                        <SidebarLink to="/settings" icon={Settings}>{t('nav.settings')}</SidebarLink>
                        {role === 'admin' && (
                            <SidebarLink to="/admin" icon={ShieldCheck}>{t('nav.admin')}</SidebarLink>
                        )}
                    </nav>

                    {/* Quick Actions */}
                    <div className="flex gap-2 mb-4 relative z-10">
                        <button
                            onClick={toggleLanguage}
                            className="flex-1 flex items-center justify-center gap-2 py-2 rounded-xl bg-white/5 border border-white/5 text-gray-400 hover:text-white hover:border-white/10 transition-all text-xs"
                            id="sidebar-language-toggle"
                        >
                            <Languages className="w-3.5 h-3.5" />
                            {i18n.language === 'ar' ? 'EN' : 'AR'}
                        </button>
                        <button
                            onClick={toggleTheme}
                            className="flex-1 flex items-center justify-center gap-2 py-2 rounded-xl bg-white/5 border border-white/5 text-gray-400 hover:text-white hover:border-white/10 transition-all text-xs"
                            id="sidebar-theme-toggle"
                        >
                            {theme === 'dark' ? <Sun className="w-3.5 h-3.5" /> : <Moon className="w-3.5 h-3.5" />}
                            {theme === 'dark' ? t('common.light') : t('common.dark')}
                        </button>
                    </div>

                    {/* User Profile */}
                    <div className="pt-6 border-t border-white/5 relative z-10">
                        <div className="flex items-center gap-3 p-3 rounded-xl bg-white/5 border border-white/5 hover:border-neon-green/30 transition-colors group">
                            <div className="w-10 h-10 rounded-full bg-gradient-to-tr from-neon-green to-emerald-600 border-2 border-cyber-black shadow-lg flex items-center justify-center text-white font-cyber text-sm font-bold">
                                {(auth.user?.profile.name?.[0] || 'U').toUpperCase()}
                            </div>
                            <div className="flex-1 min-w-0">
                                <p className="text-sm font-medium text-white group-hover:text-neon-green transition-colors font-cyber truncate">
                                    {auth.user?.profile.name || 'User'}
                                </p>
                                <p className="text-xs text-gray-500 truncate">{auth.user?.profile.email || ''}</p>
                            </div>
                            <button onClick={handleLogout} title={t('nav.signout')}>
                                <LogOut className="w-4 h-4 text-gray-400 group-hover:text-red-400 transition-colors" />
                            </button>
                        </div>
                    </div>
                </div>
            </aside>

            {/* Main Content */}
            <main className="flex-1 min-w-0 overflow-auto relative">
                {/* Top Gradient */}
                <div className="absolute top-0 left-0 w-full h-32 bg-gradient-to-b from-neon-purple/5 to-transparent pointer-events-none" />

                <div className="max-w-7xl mx-auto p-4 lg:p-8 pt-20 lg:pt-8 relative z-0">
                    <AnimatePresence mode="wait">
                        <motion.div
                            key={location.pathname}
                            initial={{ opacity: 0, y: 20 }}
                            animate={{ opacity: 1, y: 0 }}
                            exit={{ opacity: 0, y: -20 }}
                            transition={{ duration: 0.3, ease: "easeOut" }}
                        >
                            <Outlet />
                        </motion.div>
                    </AnimatePresence>
                </div>
            </main>
        </div>
    );
};
