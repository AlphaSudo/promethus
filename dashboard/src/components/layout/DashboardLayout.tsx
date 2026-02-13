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
    Zap
} from 'lucide-react';
import clsx from 'clsx';
import { motion, AnimatePresence } from 'framer-motion';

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

    return (
        <div className="flex min-h-screen bg-cyber-black text-white selection:bg-neon-green/30">
            {/* Mobile Menu Button */}
            <button
                onClick={() => setIsMobileMenuOpen(!isMobileMenuOpen)}
                className="lg:hidden fixed top-4 right-4 z-50 p-2 bg-cyber-gray/80 backdrop-blur-md rounded-lg border border-white/10 text-neon-blue"
            >
                {isMobileMenuOpen ? <X /> : <Menu />}
            </button>

            {/* Sidebar */}
            <aside
                className={clsx(
                    "fixed inset-y-0 left-0 z-40 w-72 bg-cyber-black/90 backdrop-blur-xl border-r border-white/5 transform transition-transform duration-300 lg:translate-x-0 lg:static",
                    isMobileMenuOpen ? "translate-x-0" : "-translate-x-full"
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
                        <SidebarLink to="/" icon={LayoutDashboard}>Dashboard</SidebarLink>
                        <SidebarLink to="/transactions" icon={ArrowLeftRight}>Transactions</SidebarLink>
                        <SidebarLink to="/transfer" icon={CreditCard}>Transfer</SidebarLink>
                        <SidebarLink to="/settings" icon={Settings}>Settings</SidebarLink>
                    </nav>

                    {/* User Profile */}
                    <div className="pt-6 border-t border-white/5 relative z-10">
                        <div className="flex items-center gap-3 p-3 rounded-xl bg-white/5 border border-white/5 hover:border-neon-green/30 transition-colors group cursor-pointer">
                            <div className="w-10 h-10 rounded-full bg-gradient-to-tr from-neon-green to-emerald-600 border-2 border-cyber-black shadow-lg" />
                            <div className="flex-1 min-w-0">
                                <p className="text-sm font-medium text-white group-hover:text-neon-green transition-colors font-cyber truncate">
                                    Neo Anderson
                                </p>
                                <p className="text-xs text-gray-500 truncate">neo@matrix.io</p>
                            </div>
                            <LogOut className="w-4 h-4 text-gray-400 group-hover:text-red-400 transition-colors" />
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
