import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
// [IMPORT] The router that uses real URLs and the browser's History API.
import { BrowserRouter } from 'react-router'
import './index.css'
import App from './App.tsx'
import { AuthProvider } from './auth/AuthProvider'

createRoot(document.getElementById('root')!).render(
    <StrictMode>
        {/* [PROVIDER] Everything inside can use routing (Link, useNavigate, Routes...). */}
        <BrowserRouter>
            {/* [PROVIDER] Everything inside can call useAuth(). */}
            <AuthProvider>
                <App />
            </AuthProvider>
        </BrowserRouter>
    </StrictMode>,
)
