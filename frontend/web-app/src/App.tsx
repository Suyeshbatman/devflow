import { Route, Routes } from 'react-router'
import './App.css'
import { RequireAuth } from './auth/RequireAuth'
import { useAuth } from './auth/authContext'
import { CartProvider } from './cart/CartProvider'
import { Layout } from './components/Layout'
import { CartPage } from './pages/CartPage'
import { HomePage } from './pages/HomePage'
import { LoginPage } from './pages/LoginPage'
import { NewProductPage } from './pages/NewProductPage'
import { NotFoundPage } from './pages/NotFoundPage'
import { OrderDetailPage } from './pages/OrderDetailPage'
import { OrdersPage } from './pages/OrdersPage'
import { ProductDetailPage } from './pages/ProductDetailPage'
import { ProductsPage } from './pages/ProductsPage'
import { ProfilePage } from './pages/ProfilePage'
import { RegisterPage } from './pages/RegisterPage'
import { NotificationsProvider } from './notifications/NotificationsProvider'
import { AiToolsPage } from './pages/AiToolsPage'
import { SalesPage } from './pages/SalesPage'

// [COMPONENT]
function App() {
    // [HOOK] App is inside AuthProvider (see main.tsx), so it can read the user.
    const { user } = useAuth()
    // [VARIABLE] null while logged out or while /me is still loading.
    const userId = user?.id ?? null

    return (
        // [KEY] A different key = React unmounts the old CartProvider (dropping its state) and mounts
        //       a new one, which loads THIS user's cart from localStorage.
        <CartProvider key={userId ?? 'guest'} userId={userId}>
            {/* [KEY] A new user = a new provider: the old connection closes (effect cleanup), the old alerts are gone.
          enabled: only connect once we know who's logged in. */}
            <NotificationsProvider key={userId ?? 'guest'} enabled={userId !== null}>
            <Routes>
                <Route path="/login" element={<LoginPage />} />
                <Route path="/register" element={<RegisterPage />} />

                <Route element={<RequireAuth />}>
                    <Route element={<Layout />}>
                        <Route index element={<HomePage />} />
                        <Route path="profile" element={<ProfilePage />} />
                        <Route path="products" element={<ProductsPage />} />
                        <Route path="products/new" element={<NewProductPage />} />
                        <Route path="products/:id" element={<ProductDetailPage />} />
                        <Route path="cart" element={<CartPage />} />
                        <Route path="orders" element={<OrdersPage />} />
                        <Route path="orders/:id" element={<OrderDetailPage />} />
                        <Route path="ai" element={<AiToolsPage />} />
                        <Route path="sales" element={<SalesPage />} />
                    </Route>
                </Route>

                <Route path="*" element={<NotFoundPage />} />
            </Routes>
            </NotificationsProvider>
        </CartProvider>
    )
}

export default App