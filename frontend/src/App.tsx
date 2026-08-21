import { Routes, Route, Navigate } from 'react-router-dom'
import Login from './pages/Login'
import Register from './pages/Register'
import Dashboard from './pages/Dashboard'
import UploadAnalysis from './pages/UploadAnalysis'
import History from './pages/History'
import RecordDetail from './pages/RecordDetail'
import ProtectedRoute from './components/ProtectedRoute'
import MainLayout from './layouts/MainLayout'

function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />
      <Route path="/" element={<Navigate to="/dashboard" replace />} />
      
      {/* Protected Routes */}
      <Route element={<ProtectedRoute />}>
        <Route element={<MainLayout />}>
          <Route path="/dashboard" element={<Dashboard />} />
          <Route path="/upload" element={<UploadAnalysis />} />
          <Route path="/history" element={<History />} />
          <Route path="/records/:id" element={<RecordDetail />} />
        </Route>
      </Route>
    </Routes>
  )
}

export default App
