import { Navigate } from 'react-router-dom';

export default function ProtectedRoute({ children }) {
  const apiKey = localStorage.getItem('api_key');
  const apiSecret = localStorage.getItem('api_secret');

  if (!apiKey || !apiSecret) {
    return <Navigate to="/login" replace />;
  }

  return children;
}
