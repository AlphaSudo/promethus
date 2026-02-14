import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { BrowserRouter, Routes, Route } from 'react-router-dom';
import { AuthProvider, useAuth } from 'react-oidc-context';
import { Toaster, toast } from 'sonner';
import { useEffect, useMemo } from 'react';

import { DashboardLayout } from './components/layout/DashboardLayout';
import { ProtectedRoute } from './components/ProtectedRoute';
import { Landing } from './pages/Landing';
import { Home } from './pages/Home';
import { Transactions } from './pages/Transactions';
import { Transfer } from './pages/Transfer';
import { Settings } from './pages/Settings';
import { Admin } from './pages/Admin';
import { NotFound } from './pages/NotFound';

import { oidcConfig } from './lib/auth';
import { ThemeProvider } from './lib/theme';
import { setAuthToken, registerErrorHandler, registerTokenRefresher } from './lib/api';
import './lib/i18n';

// Create a client
const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      refetchOnWindowFocus: false,
      staleTime: 1000 * 60 * 5, // 5 minutes
    },
  },
});

function AuthHandler({ children }: { children: React.ReactNode }) {
  const auth = useAuth();

  // Set token SYNCHRONOUSLY during render — before any children mount or queries fire.
  // useEffect fires AFTER render, which causes a race: queries trigger before the token is set → 401.
  // useMemo runs during render, guaranteeing the token is ready before children mount.
  useMemo(() => {
    if (auth.isAuthenticated && auth.user?.access_token) {
      setAuthToken(auth.user.access_token);
    } else {
      setAuthToken(null);
    }
  }, [auth.isAuthenticated, auth.user?.access_token]);

  useEffect(() => {
    // Register token refresher for 401 auto-retry
    registerTokenRefresher(async () => {
      try {
        const user = await auth.signinSilent();
        if (user?.access_token) {
          setAuthToken(user.access_token);
          return user.access_token;
        }
      } catch (err) {
        console.error('Silent token refresh failed, redirecting to login:', err);
        auth.signinRedirect();
      }
      return null;
    });
  }, [auth]);

  useEffect(() => {
    // Handle access token expiring event
    const handleExpiring = () => {
      console.log('Access token expiring soon, will auto-renew...');
    };

    auth.events?.addAccessTokenExpiring(handleExpiring);
    return () => auth.events?.removeAccessTokenExpiring(handleExpiring);
  }, [auth.events]);

  useEffect(() => {
    // Register global error handler
    registerErrorHandler((msg) => {
      toast.error('System Error', {
        description: msg,
        duration: 5000,
        style: { background: '#121225', color: '#ff4d4d', borderColor: '#ff4d4d' }
      });
    });
  }, []);

  return <>{children}</>;
}

function App() {
  return (
    <ThemeProvider>
      <AuthProvider {...oidcConfig}>
        <QueryClientProvider client={queryClient}>
          <BrowserRouter>
            <AuthHandler>
              <Toaster position="top-right" theme="dark" richColors />
              <Routes>
                {/* Public route — Landing page */}
                <Route path="/welcome" element={<Landing />} />

                {/* Protected routes — Dashboard */}
                <Route element={<DashboardLayout />}>
                  <Route path="/" element={
                    <ProtectedRoute>
                      <Home />
                    </ProtectedRoute>
                  } />
                  <Route path="/transactions" element={
                    <ProtectedRoute>
                      <Transactions />
                    </ProtectedRoute>
                  } />
                  <Route path="/transfer" element={
                    <ProtectedRoute>
                      <Transfer />
                    </ProtectedRoute>
                  } />
                  <Route path="/settings" element={
                    <ProtectedRoute>
                      <Settings />
                    </ProtectedRoute>
                  } />
                  <Route path="/admin" element={
                    <ProtectedRoute>
                      <Admin />
                    </ProtectedRoute>
                  } />
                </Route>

                {/* Catch-all */}
                <Route path="*" element={<NotFound />} />
              </Routes>
            </AuthHandler>
          </BrowserRouter>
        </QueryClientProvider>
      </AuthProvider>
    </ThemeProvider>
  );
}

export default App;
