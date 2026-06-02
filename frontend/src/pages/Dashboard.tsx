import { useEffect, useState } from 'react';
import { 
  FileText, 
  Database, 
  MessageSquare, 
  TrendingUp,
  CheckCircle,
  Clock,
  XCircle,
  Loader2
} from 'lucide-react';
import { statsApi } from '../services/api';
import StatsCard from '../components/StatsCard';
import { BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer } from 'recharts';

function Dashboard() {
  const [stats, setStats] = useState<any>(null);
  const [health, setHealth] = useState<any>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    loadStats();
    const interval = setInterval(loadStats, 30000);
    return () => clearInterval(interval);
  }, []);

  const loadStats = async () => {
    try {
      const [statsData, healthData] = await Promise.all([
        statsApi.getStats(),
        statsApi.getHealth(),
      ]);
      setStats(statsData);
      setHealth(healthData);
    } catch (error) {
      console.error('Failed to load stats:', error);
    } finally {
      setLoading(false);
    }
  };

  if (loading) {
    return (
      <div className="flex items-center justify-center h-64">
        <Loader2 className="w-8 h-8 animate-spin text-primary-600" />
      </div>
    );
  }

  const statusData = stats?.documentsByStatus 
    ? Object.entries(stats.documentsByStatus).map(([status, count]) => ({
        name: status,
        count,
      }))
    : [];

  const typeData = stats?.documentsByType
    ? Object.entries(stats.documentsByType).map(([type, count]) => ({
        name: type,
        count,
      }))
    : [];

  return (
    <div className="space-y-6">
      {/* Stats Grid */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
        <StatsCard
          title="Total Documents"
          value={stats?.totalDocuments || 0}
          icon={<FileText className="w-6 h-6" />}
          color="primary"
          trend={12}
        />
        <StatsCard
          title="Total Chunks"
          value={stats?.totalChunks?.toLocaleString() || 0}
          icon={<Database className="w-6 h-6" />}
          color="secondary"
        />
        <StatsCard
          title="Total Queries"
          value={stats?.totalQueries?.toLocaleString() || 0}
          icon={<MessageSquare className="w-6 h-6" />}
          color="success"
          trend={8}
        />
        <StatsCard
          title="Avg Query Latency"
          value={`${stats?.avgQueryLatencyMs || 0}ms`}
          icon={<TrendingUp className="w-6 h-6" />}
          color="warning"
        />
      </div>

      {/* Status Cards */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        <div className="bg-white rounded-xl border border-gray-200 p-5 flex items-center gap-4">
          <div className="p-3 rounded-xl bg-green-50">
            <CheckCircle className="w-6 h-6 text-green-600" />
          </div>
          <div>
            <p className="text-sm text-gray-500">Completed</p>
            <p className="text-2xl font-bold text-gray-900">{stats?.completedDocuments || 0}</p>
          </div>
        </div>
        <div className="bg-white rounded-xl border border-gray-200 p-5 flex items-center gap-4">
          <div className="p-3 rounded-xl bg-yellow-50">
            <Clock className="w-6 h-6 text-yellow-600" />
          </div>
          <div>
            <p className="text-sm text-gray-500">Pending</p>
            <p className="text-2xl font-bold text-gray-900">{stats?.pendingDocuments || 0}</p>
          </div>
        </div>
        <div className="bg-white rounded-xl border border-gray-200 p-5 flex items-center gap-4">
          <div className="p-3 rounded-xl bg-red-50">
            <XCircle className="w-6 h-6 text-red-600" />
          </div>
          <div>
            <p className="text-sm text-gray-500">Failed</p>
            <p className="text-2xl font-bold text-gray-900">{stats?.failedDocuments || 0}</p>
          </div>
        </div>
      </div>

      {/* Charts */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Document Status Chart */}
        <div className="bg-white rounded-xl border border-gray-200 p-5">
          <h3 className="text-lg font-semibold text-gray-900 mb-4">Documents by Status</h3>
          {statusData.length > 0 ? (
            <div className="h-64">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={statusData}>
                  <CartesianGrid strokeDasharray="3 3" />
                  <XAxis dataKey="name" />
                  <YAxis />
                  <Tooltip />
                  <Bar dataKey="count" fill="#3b82f6" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          ) : (
            <p className="text-gray-500 text-center py-8">No data available</p>
          )}
        </div>

        {/* Document Types Chart */}
        <div className="bg-white rounded-xl border border-gray-200 p-5">
          <h3 className="text-lg font-semibold text-gray-900 mb-4">Documents by Type</h3>
          {typeData.length > 0 ? (
            <div className="h-64">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={typeData}>
                  <CartesianGrid strokeDasharray="3 3" />
                  <XAxis dataKey="name" />
                  <YAxis />
                  <Tooltip />
                  <Bar dataKey="count" fill="#9333ea" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          ) : (
            <p className="text-gray-500 text-center py-8">No data available</p>
          )}
        </div>
      </div>

      {/* Health Status */}
      <div className="bg-white rounded-xl border border-gray-200 p-5">
        <h3 className="text-lg font-semibold text-gray-900 mb-4">System Health</h3>
        <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
          <div className="flex items-center gap-3">
            <div className={`w-3 h-3 rounded-full ${health?.status === 'UP' ? 'bg-green-500' : 'bg-red-500'}`} />
            <span className="text-sm text-gray-600">Overall: {health?.status || 'Unknown'}</span>
          </div>
          <div className="flex items-center gap-3">
            <div className={`w-3 h-3 rounded-full ${health?.database === 'UP' ? 'bg-green-500' : 'bg-red-500'}`} />
            <span className="text-sm text-gray-600">PostgreSQL/pgvector</span>
          </div>
          <div className="flex items-center gap-3">
            <div className={`w-3 h-3 rounded-full ${health?.pinecone === 'UP' ? 'bg-green-500' : 'bg-red-500'}`} />
            <span className="text-sm text-gray-600">Pinecone</span>
          </div>
        </div>
      </div>

      {/* Vector Store Stats */}
      <div className="bg-white rounded-xl border border-gray-200 p-5">
        <h3 className="text-lg font-semibold text-gray-900 mb-4">Vector Store Distribution</h3>
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div className="p-4 bg-gray-50 rounded-lg">
            <p className="text-sm text-gray-500">PostgreSQL (pgvector)</p>
            <p className="text-2xl font-bold text-gray-900">
              {stats?.storeVectorCounts?.postgresql?.toLocaleString() || 0}
            </p>
            <p className="text-xs text-gray-400">vectors indexed</p>
          </div>
          <div className="p-4 bg-gray-50 rounded-lg">
            <p className="text-sm text-gray-500">Pinecone (Cloud)</p>
            <p className="text-2xl font-bold text-gray-900">
              {stats?.storeVectorCounts?.pinecone?.toLocaleString() || 0}
            </p>
            <p className="text-xs text-gray-400">vectors synced</p>
          </div>
        </div>
      </div>
    </div>
  );
}

export default Dashboard;