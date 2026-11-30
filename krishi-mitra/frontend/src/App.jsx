import { Navigate, Route, Routes } from 'react-router-dom';
import { useAuth } from './context/AuthContext';
import Layout from './components/Layout';
import { Spinner } from './components/UI';
import Landing from './pages/Landing';
import AuthPage from './pages/AuthPage';
import Dashboard from './pages/Dashboard';
import VoiceAssistant from './pages/VoiceAssistant';
import CropHealth from './pages/CropHealth';
import Weather from './pages/Weather';
import Market from './pages/Market';
import Schemes from './pages/Schemes';
import Profile from './pages/Profile';

function Protected({ children }) {
  const { farmer, loading } = useAuth();
  if (loading) return <div className="p-10"><Spinner /></div>;
  return farmer ? <Layout>{children}</Layout> : <Navigate to="/login" replace />;
}

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<Landing />} />
      <Route path="/login" element={<AuthPage mode="login" />} />
      <Route path="/register" element={<AuthPage mode="register" />} />
      <Route path="/app" element={<Protected><Dashboard /></Protected>} />
      <Route path="/app/assistant" element={<Protected><VoiceAssistant /></Protected>} />
      <Route path="/app/crop" element={<Protected><CropHealth /></Protected>} />
      <Route path="/app/weather" element={<Protected><Weather /></Protected>} />
      <Route path="/app/market" element={<Protected><Market /></Protected>} />
      <Route path="/app/schemes" element={<Protected><Schemes /></Protected>} />
      <Route path="/app/profile" element={<Protected><Profile /></Protected>} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
