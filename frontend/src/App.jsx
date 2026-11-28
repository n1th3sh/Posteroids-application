import { BrowserRouter as Router, Routes, Route, Navigate, useLocation } from 'react-router-dom';
import Home from './Home';
import WallPosters from './WallPosters';
import Polaroids from './Polaroids';
import AddtoCart from './AddtoCart';
import ViewCard from './ViewCard';
import SearchResults from './SearchResults';
import Header from './Header';
import { AuthProvider } from './auth/AuthContext';
import { CartProvider } from './features/cart/CartProvider';
import { LoginPage, RegisterPage } from './auth/AuthPages';
import { useAuth } from './auth/AuthContext';
import OrdersPage from './OrdersPage';

function AuthenticatedRoute({ children }) {
  const { ready, token } = useAuth();
  const location = useLocation();

  if (!ready) return <main className="auth-check" role="status">Checking your account…</main>;
  if (!token) return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  return children;
}

function App() {
  return (
    <AuthProvider>
      <CartProvider>
      <Router>
        <Header />
        <Routes>
          <Route path="/" element={<Home />} />
          <Route path="/Home" element={<Home />} />
          <Route path="/WallPosters" element={<WallPosters />} />
          <Route path="/Polaroids" element={<Polaroids />} />
          <Route path="/ViewCard/:category/:id" element={<ViewCard />} />
          <Route path="/AddtoCart" element={<AddtoCart />} />
          <Route path="/orders" element={<AuthenticatedRoute><OrdersPage /></AuthenticatedRoute>} />
          <Route path="/Search" element={<SearchResults />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
        </Routes>
      </Router>
      </CartProvider>
    </AuthProvider>
  );
}

export default App;
