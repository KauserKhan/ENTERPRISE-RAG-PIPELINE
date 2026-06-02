import { useState } from 'react';
import { benchmarkApi, statsApi } from '../services/api';
import { 
  Play, 
  BarChart3, 
  Database, 
  Zap, 
  Clock, 
  CheckCircle,
  Loader2,
  TrendingUp
} from 'lucide-react';
import { LineChart, Line, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer, BarChart, Bar } from 'recharts';

function Benchmark() {
  const [running, setRunning] = useState(false);
  const [results, setResults] = useState<any[]>([]);
  const [currentResult, setCurrentResult] = useState<any>(null);
  const [loading, setLoading] = useState(false);

  const runBenchmark = async (type: string, vectors: number) => {
    setRunning(true);
    try {
      const response = await benchmarkApi.runSync(type, vectors);
      setCurrentResult(response);
      setResults((prev) => [response, ...prev]);
    } catch (error: any) {
      console.error('Benchmark failed:', error);
      alert(error.response?.data?.message || 'Benchmark failed');
    } finally {
      setRunning(false);
    }
  };

  const runQuickBenchmark = async () => {
    setLoading(true);
    try {
      const response = await benchmarkApi.quickBenchmark(100);
      setCurrentResult(response);
    } catch (error) {
      console.error('Quick benchmark failed:', error);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="space-y-6">
      {/* Header */}
      <div>
        <h1 className="text-2xl font-bold text-gray-900">Benchmark Suite</h1>
        <p className="text-sm text-gray-500 mt-1">
          Compare pgvector vs Pinecone performance with hybrid search
        </p>
      </div>

      {/* Benchmark Controls */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-4">
        {/* pgvector Benchmark */}
        <div className="bg-white rounded-xl border border-gray-200 p-5">
          <div className="flex items-center gap-3 mb-4">
            <div className="p-2 bg-blue-100 rounded-lg">
              <Database className="w-5 h-5 text-blue-600" />
            </div>
            <div>
              <h3 className="font-semibold text-gray-900">pgvector</h3>
              <p className="text-xs text-gray-500">Local PostgreSQL</p>
            </div>
          </div>
          <button
            onClick={() => runBenchmark('pgvector', 1000)}
            disabled={running}
            className="w-full px-4 py-2 bg-blue-600 text-white rounded-lg font-medium hover:bg-blue-700 disabled:opacity-50 disabled:cursor-not-allowed flex items-center justify-center gap-2"
          >
            {running ? <Loader2 className="w-4 h-4 animate-spin" /> : <Play className="w-4 h-4" />}
            Run Benchmark
          </button>
        </div>

        {/* Pinecone Benchmark */}
        <div className="bg-white rounded-xl border border-gray-200 p-5">
          <div className="flex items-center gap-3 mb-4">
            <div className="p-2 bg-purple-100 rounded-lg">
              <Zap className="w-5 h-5 text-purple-600" />
            </div>
            <div>
              <h3 className="font-semibold text-gray-900">Pinecone</h3>
              <p className="text-xs text-gray-500">Cloud Vector DB</p>
            </div>
          </div>
          <button
            onClick={() => runBenchmark('pinecone', 1000)}
            disabled={running}
            className="w-full px-4 py-2 bg-purple-600 text-white rounded-lg font-medium hover:bg-purple-700 disabled:opacity-50 disabled:cursor-not-allowed flex items-center justify-center gap-2"
          >
            {running ? <Loader2 className="w-4 h-4 animate-spin" /> : <Play className="w-4 h-4" />}
            Run Benchmark
          </button>
        </div>

        {/* Hybrid Benchmark */}
        <div className="bg-white rounded-xl border border-gray-200 p-5">
          <div className="flex items-center gap-3 mb-4">
            <div className="p-2 bg-green-100 rounded-lg">
              <TrendingUp className="w-5 h-5 text-green-600" />
            </div>
            <div>
              <h3 className="font-semibold text-gray-900">Hybrid</h3>
              <p className="text-xs text-gray-500">Vector + BM25 RRF</p>
            </div>
          </div>
          <button
            onClick={() => runBenchmark('hybrid', 1000)}
            disabled={running}
            className="w-full px-4 py-2 bg-green-600 text-white rounded-lg font-medium hover:bg-green-700 disabled:opacity-50 disabled:cursor-not-allowed flex items-center justify-center gap-2"
          >
            {running ? <Loader2 className="w-4 h-4 animate-spin" /> : <Play className="w-4 h-4" />}
            Run Benchmark
          </button>
        </div>
      </div>

      {/* Comparison Benchmark */}
      <div className="bg-gradient-to-r from-primary-600 to-secondary-600 rounded-xl p-6 text-white">
        <div className="flex items-center justify-between">
          <div>
            <h3 className="text-lg font-semibold">Full Comparison</h3>
            <p className="text-sm text-white/80 mt-1">
              Compare all three methods side by side
            </p>
          </div>
          <button
            onClick={() => runBenchmark('comparison', 1000)}
            disabled={running}
            className="px-6 py-3 bg-white text-primary-600 rounded-lg font-medium hover:bg-gray-100 disabled:opacity-50 disabled:cursor-not-allowed flex items-center gap-2"
          >
            {running ? <Loader2 className="w-4 h-4 animate-spin" /> : <BarChart3 className="w-4 h-4" />}
            Run Comparison
          </button>
        </div>
      </div>

      {/* Current Result */}
      {currentResult && (
        <div className="bg-white rounded-xl border border-gray-200 p-5">
          <h3 className="text-lg font-semibold text-gray-900 mb-4 flex items-center gap-2">
            <CheckCircle className="w-5 h-5 text-green-600" />
            Latest Result: {currentResult.benchmarkName}
          </h3>
          
          <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
            <div className="p-4 bg-gray-50 rounded-lg">
              <p className="text-sm text-gray-500">Vectors</p>
              <p className="text-2xl font-bold text-gray-900">{currentResult.vectorCount}</p>
            </div>
            <div className="p-4 bg-gray-50 rounded-lg">
              <p className="text-sm text-gray-500">Avg Latency</p>
              <p className="text-2xl font-bold text-gray-900">{currentResult.avgLatencyMs?.toFixed(2)}ms</p>
            </div>
            <div className="p-4 bg-gray-50 rounded-lg">
              <p className="text-sm text-gray-500">P95 Latency</p>
              <p className="text-2xl font-bold text-gray-900">{currentResult.p95LatencyMs?.toFixed(2)}ms</p>
            </div>
            <div className="p-4 bg-gray-50 rounded-lg">
              <p className="text-sm text-gray-500">P99 Latency</p>
              <p className="text-2xl font-bold text-gray-900">{currentResult.p99LatencyMs?.toFixed(2)}ms</p>
            </div>
          </div>

          <div className="grid grid-cols-2 md:grid-cols-4 gap-4 mt-4">
            <div className="p-4 bg-gray-50 rounded-lg">
              <p className="text-sm text-gray-500">Recall@10</p>
              <p className="text-2xl font-bold text-gray-900">{(currentResult.recallAt10 * 100).toFixed(1)}%</p>
            </div>
            <div className="p-4 bg-gray-50 rounded-lg">
              <p className="text-sm text-gray-500">MRR</p>
              <p className="text-2xl font-bold text-gray-900">{currentResult.mrr?.toFixed(3)}</p>
            </div>
            <div className="p-4 bg-gray-50 rounded-lg">
              <p className="text-sm text-gray-500">NDCG</p>
              <p className="text-2xl font-bold text-gray-900">{currentResult.ndcg?.toFixed(3)}</p>
            </div>
            <div className="p-4 bg-gray-50 rounded-lg">
              <p className="text-sm text-gray-500">Queries</p>
              <p className="text-2xl font-bold text-gray-900">{currentResult.queryCount}</p>
            </div>
          </div>
        </div>
      )}

      {/* Benchmark History */}
      <div className="bg-white rounded-xl border border-gray-200 p-5">
        <h3 className="text-lg font-semibold text-gray-900 mb-4">Results History</h3>
        {results.length === 0 ? (
          <p className="text-gray-500 text-center py-8">No benchmark results yet</p>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full">
              <thead>
                <tr className="text-left text-sm text-gray-500 border-b">
                  <th className="pb-3 font-medium">Benchmark</th>
                  <th className="pb-3 font-medium">Vectors</th>
                  <th className="pb-3 font-medium">Avg Latency</th>
                  <th className="pb-3 font-medium">P95</th>
                  <th className="pb-3 font-medium">Storage</th>
                  <th className="pb-3 font-medium">Date</th>
                </tr>
              </thead>
              <tbody>
                {results.map((result, index) => (
                  <tr key={index} className="border-b last:border-0">
                    <td className="py-3 font-medium">{result.benchmarkName}</td>
                    <td className="py-3">{result.vectorCount}</td>
                    <td className="py-3">{result.avgLatencyMs?.toFixed(2)}ms</td>
                    <td className="py-3">{result.p95LatencyMs?.toFixed(2)}ms</td>
                    <td className="py-3">{result.storageMb?.toFixed(1)} MB</td>
                    <td className="py-3 text-gray-500 text-sm">
                      {result.createdAt ? new Date(result.createdAt).toLocaleString() : '-'}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}

export default Benchmark;