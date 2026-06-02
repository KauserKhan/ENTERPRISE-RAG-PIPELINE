import { useState, useEffect } from 'react';
import { statsApi, syncApi } from '../services/api';
import { 
  Database, 
  RefreshCw, 
  CheckCircle, 
  Loader2, 
  AlertCircle,
  ExternalLink,
  Settings2
} from 'lucide-react';

function Settings() {
  const [syncStatus, setSyncStatus] = useState<any>(null);
  const [syncing, setSyncing] = useState(false);
  const [syncMessage, setSyncMessage] = useState('');

  useEffect(() => {
    loadSyncStatus();
  }, []);

  const loadSyncStatus = async () => {
    try {
      const status = await syncApi.getStatus();
      setSyncStatus(status);
    } catch (error) {
      console.error('Failed to load sync status:', error);
    }
  };

  const handleSync = async () => {
    setSyncing(true);
    setSyncMessage('Syncing chunks to Pinecone...');
    try {
      const result = await syncApi.syncToPinecone(100);
      setSyncMessage(`Synced ${result.totalSynced} chunks in ${result.elapsedMs}ms`);
      loadSyncStatus();
    } catch (error: any) {
      setSyncMessage(`Error: ${error.response?.data?.message || 'Sync failed'}`);
    } finally {
      setSyncing(false);
    }
  };

  return (
    <div className="max-w-4xl space-y-6">
      {/* Header */}
      <div>
        <h1 className="text-2xl font-bold text-gray-900">Settings</h1>
        <p className="text-sm text-gray-500 mt-1">
          Configure pipeline settings and sync operations
        </p>
      </div>

      {/* Vector Store Configuration */}
      <div className="bg-white rounded-xl border border-gray-200 p-6">
        <h2 className="text-lg font-semibold text-gray-900 mb-4 flex items-center gap-2">
          <Database className="w-5 h-5" />
          Vector Store Configuration
        </h2>

        <div className="space-y-4">
          {/* PostgreSQL/pgvector */}
          <div className="p-4 bg-gray-50 rounded-lg">
            <div className="flex items-center justify-between">
              <div>
                <h3 className="font-medium text-gray-900">PostgreSQL with pgvector</h3>
                <p className="text-sm text-gray-500 mt-1">Local vector storage</p>
              </div>
              <div className="flex items-center gap-2">
                <div className="w-2 h-2 bg-green-500 rounded-full" />
                <span className="text-sm text-green-600">Connected</span>
              </div>
            </div>
            <div className="mt-3 grid grid-cols-2 gap-4 text-sm">
              <div>
                <span className="text-gray-500">Total Chunks:</span>
                <span className="ml-2 font-medium">{syncStatus?.totalChunks?.toLocaleString() || 0}</span>
              </div>
              <div>
                <span className="text-gray-500">Embedded:</span>
                <span className="ml-2 font-medium">{syncStatus?.embeddedChunks?.toLocaleString() || 0}</span>
              </div>
            </div>
          </div>

          {/* Pinecone */}
          <div className="p-4 bg-gray-50 rounded-lg">
            <div className="flex items-center justify-between">
              <div>
                <h3 className="font-medium text-gray-900">Pinecone Cloud</h3>
                <p className="text-sm text-gray-500 mt-1">Managed vector database</p>
              </div>
              <a 
                href="https://www.pinecone.io/" 
                target="_blank" 
                rel="noopener noreferrer"
                className="text-sm text-primary-600 hover:text-primary-700 flex items-center gap-1"
              >
                Manage <ExternalLink className="w-3 h-3" />
              </a>
            </div>
            <div className="mt-3 grid grid-cols-2 gap-4 text-sm">
              <div>
                <span className="text-gray-500">Vectors:</span>
                <span className="ml-2 font-medium">{syncStatus?.pineconeTotalVectors?.toLocaleString() || 0}</span>
              </div>
              <div>
                <span className="text-gray-500">Fullness:</span>
                <span className="ml-2 font-medium">{((syncStatus?.pineconeFullness || 0) * 100).toFixed(1)}%</span>
              </div>
              <div>
                <span className="text-gray-500">Unindexed:</span>
                <span className="ml-2 font-medium text-yellow-600">{syncStatus?.unindexed?.toLocaleString() || 0}</span>
              </div>
            </div>
          </div>
        </div>
      </div>

      {/* Sync Operations */}
      <div className="bg-white rounded-xl border border-gray-200 p-6">
        <h2 className="text-lg font-semibold text-gray-900 mb-4 flex items-center gap-2">
          <RefreshCw className="w-5 h-5" />
          Sync Operations
        </h2>

        <div className="space-y-4">
          <button
            onClick={handleSync}
            disabled={syncing}
            className="flex items-center gap-2 px-4 py-2 bg-primary-600 text-white rounded-lg font-medium hover:bg-primary-700 disabled:opacity-50 disabled:cursor-not-allowed"
          >
            {syncing ? (
              <Loader2 className="w-4 h-4 animate-spin" />
            ) : (
              <RefreshCw className="w-4 h-4" />
            )}
            Sync to Pinecone
          </button>

          {syncMessage && (
            <div className={`p-3 rounded-lg text-sm ${
              syncMessage.includes('Error') ? 'bg-red-50 text-red-700' : 'bg-green-50 text-green-700'
            }`}>
              {syncMessage.includes('Error') ? (
                <AlertCircle className="w-4 h-4 inline mr-2" />
              ) : (
                <CheckCircle className="w-4 h-4 inline mr-2" />
              )}
              {syncMessage}
            </div>
          )}
        </div>
      </div>

      {/* Search Configuration */}
      <div className="bg-white rounded-xl border border-gray-200 p-6">
        <h2 className="text-lg font-semibold text-gray-900 mb-4 flex items-center gap-2">
          <Settings2 className="w-5 h-5" />
          Search Configuration
        </h2>

        <div className="space-y-4">
          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">
                Vector Weight
              </label>
              <input
                type="number"
                step="0.1"
                min="0"
                max="1"
                defaultValue="0.7"
                className="w-full px-3 py-2 border border-gray-200 rounded-lg"
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">
                BM25 Weight
              </label>
              <input
                type="number"
                step="0.1"
                min="0"
                max="1"
                defaultValue="0.3"
                className="w-full px-3 py-2 border border-gray-200 rounded-lg"
              />
            </div>
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">
                Chunk Size
              </label>
              <input
                type="number"
                defaultValue="512"
                className="w-full px-3 py-2 border border-gray-200 rounded-lg"
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">
                Chunk Overlap
              </label>
              <input
                type="number"
                defaultValue="50"
                className="w-full px-3 py-2 border border-gray-200 rounded-lg"
              />
            </div>
          </div>

          <button className="px-4 py-2 bg-gray-900 text-white rounded-lg font-medium hover:bg-gray-800">
            Save Configuration
          </button>
        </div>
      </div>

      {/* Environment Info */}
      <div className="bg-gray-50 rounded-xl p-6">
        <h2 className="text-lg font-semibold text-gray-900 mb-4">Environment</h2>
        <div className="grid grid-cols-2 gap-4 text-sm">
          <div>
            <span className="text-gray-500">Backend URL:</span>
            <span className="ml-2 font-mono text-gray-700">http://localhost:8080/api</span>
          </div>
          <div>
            <span className="text-gray-500">Frontend URL:</span>
            <span className="ml-2 font-mono text-gray-700">http://localhost:5173</span>
          </div>
          <div>
            <span className="text-gray-500">Embedding Model:</span>
            <span className="ml-2 font-mono text-gray-700">text-embedding-3</span>
          </div>
          <div>
            <span className="text-gray-500">Embedding Dimensions:</span>
            <span className="ml-2 font-mono text-gray-700">1536</span>
          </div>
        </div>
      </div>
    </div>
  );
}

export default Settings;