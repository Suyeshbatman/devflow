// [IMPORT] Routes picks the best-matching <Route> for the current URL; Route maps a path to an element.
import { Route, Routes } from 'react-router'
import './App.css'
import { RequireAuth } from './auth/RequireAuth'
import { Layout } from './components/Layout'
import { HomePage } from './pages/HomePage'
import { LoginPage } from './pages/LoginPage'
import { NotFoundPage } from './pages/NotFoundPage'
import { ProfilePage } from './pages/ProfilePage'
import { RegisterPage } from './pages/RegisterPage'
import { NewProductPage } from './pages/NewProductPage'
import { ProductDetailPage } from './pages/ProductDetailPage'
import { ProductsPage } from './pages/ProductsPage'

// [COMPONENT]
function App() {
    return (
        <Routes>
            {/* [ROUTE] Public pages. */}
            <Route path="/login" element={<LoginPage />} />
            <Route path="/register" element={<RegisterPage />} />

            {/* [LAYOUT ROUTE] No path: adds the login check without adding to the URL. */}
            <Route element={<RequireAuth />}>
                {/* [LAYOUT ROUTE] Draws the top bar; children render in its <Outlet />. */}
                <Route element={<Layout />}>
                    {/* [INDEX ROUTE] "index" = the default child: shown at the parent's URL, i.e. "/". */}
                    <Route index element={<HomePage />} />
                    {/* [ROUTE] A relative path: becomes "/profile". */}
                    <Route path="profile" element={<ProfilePage />} />
                    {/* [ROUTE] The catalog: /products (page/category/sort live in "?..." and don't affect matching). */}
                    <Route path="products" element={<ProductsPage />} />
                    {/* [ROUTE] A FIXED segment ("new")... */}
                    <Route path="products/new" element={<NewProductPage />} />
                    {/* [ROUTE] ...and a DYNAMIC one (":id"). React Router ranks fixed segments above dynamic ones,
              so /products/new goes to NewProductPage, never to the detail page with id "new". */}
                    <Route path="products/:id" element={<ProductDetailPage />} />
                </Route>
            </Route>

            {/* [CATCH-ALL] "*" matches anything that no other route matched. */}
            <Route path="*" element={<NotFoundPage />} />
        </Routes>
    )
}

export default App