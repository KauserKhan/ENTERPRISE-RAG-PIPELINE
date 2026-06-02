import { useState } from 'react';
import { documentApi } from '../services/api';
import UploadZone from '../components/UploadZone';
import { CheckCircle, XCircle, Loader2, RefreshCw } from 'lucide-react';

interface UploadResult {
  documentId: string;
  title: string;
  status: string;
  message: string;
  jobId?: string;
}

function Upload() {
  const [results, setResults] = useState<UploadResult[]>([]);
  const [showResults, setShowResults] = useState(false);

  const handleUpload = async (files: File[]) => {
    const uploadResults: UploadResult[] = [];

    for (const file of files) {
      try {
        const result = await documentApi.upload(file);
        uploadResults.push({
          documentId: result.documentId || result.id,
          title: result.title || file.name,
          status: result.status,
          message: result.message,
          jobId: result.jobId,
        });
      } catch (error: any) {
        uploadResults.push({
          documentId: '',
          title: file.name,
          status: 'ERROR',
          message: error.response?.data?.message || 'Upload failed',
        });
      }
    }

    setResults(uploadResults);
    setShowResults(true);
  };

  return (
    <div className="max-w-3xl mx-auto space-y-6">
      {/* Header */}
      <div>
        <h1 className="text-2xl font-bold text-gray-900">Upload Documents</h1>
        <p className="text-sm text-gray-500 mt-1">
          Upload documents for ingestion into the RAG pipeline
        </p>
      </div>

      {/* Upload Zone */}
      <UploadZone onUpload={handleUpload} />

      {/* Results */}
      {showResults && (
        <div className="bg-white rounded-xl border border-gray-200 p-5">
          <div className="flex items-center justify-between mb-4">
            <h3 className="font-semibold text-gray-900">Upload Results</h3>
            <button
              onClick={() => setShowResults(false)}
              className="text-sm text-gray-500 hover:text-gray-700"
            >
              Clear
            </button>
          </div>

          <div className="space-y-3">
            {results.map((result, index) => (
              <div
                key={index}
                className="flex items-center gap-3 p-3 bg-gray-50 rounded-lg"
              >
                {result.status === 'PROCESSING' || result.status === 'PENDING' ? (
                  <Loader2 className="w-5 h-5 text-blue-600 animate-spin" />
                ) : result.status === 'COMPLETED' ? (
                  <CheckCircle className="w-5 h-5 text-green-600" />
                ) : result.status === 'DUPLICATE' ? (
                  <RefreshCw className="w-5 h-5 text-yellow-600" />
                ) : (
                  <XCircle className="w-5 h-5 text-red-600" />
                )}

                <div className="flex-1">
                  <p className="font-medium text-gray-900">{result.title}</p>
                  <p className="text-sm text-gray-500">{result.message}</p>
                </div>

                <span className={`text-sm font-medium ${
                  result.status === 'COMPLETED' ? 'text-green-600' :
                  result.status === 'PROCESSING' || result.status === 'PENDING' ? 'text-blue-600' :
                  result.status === 'DUPLICATE' ? 'text-yellow-600' :
                  'text-red-600'
                }`}>
                  {result.status}
                </span>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Instructions */}
      <div className="bg-blue-50 rounded-xl p-5">
        <h3 className="font-semibold text-blue-900 mb-2">How it works</h3>
        <ol className="text-sm text-blue-800 space-y-2">
          <li className="flex items-start gap-2">
            <span className="font-medium">1.</span>
            Upload your document (PDF, DOCX, TXT, or MD)
          </li>
          <li className="flex items-start gap-2">
            <span className="font-medium">2.</span>
            The document is parsed and split into chunks
          </li>
          <li className="flex items-start gap-2">
            <span className="font-medium">3.</span>
            Each chunk is converted to a vector embedding using OpenAI
          </li>
          <li className="flex items-start gap-2">
            <span className="font-medium">4.</span>
            Chunks are indexed in both pgvector and Pinecone
          </li>
          <li className="flex items-start gap-2">
            <span className="font-medium">5.</span>
            The document is ready for hybrid search queries
          </li>
        </ol>
      </div>
    </div>
  );
}

export default Upload;