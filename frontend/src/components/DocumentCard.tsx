import { FileText, CheckCircle, XCircle, Clock, Loader2, Database } from 'lucide-react';
import clsx from 'clsx';

interface DocumentCardProps {
  document: {
    id: string;
    title: string;
    fileType?: string;
    fileSize?: number;
    wordCount?: number;
    ingestionStatus: string;
    createdAt: string;
    chunkCount?: number;
  };
  onDelete?: (id: string) => void;
  onView?: (id: string) => void;
}

function DocumentCard({ document, onDelete, onView }: DocumentCardProps) {
  const statusConfig = {
    COMPLETED: { icon: CheckCircle, color: 'text-green-600 bg-green-50' },
    FAILED: { icon: XCircle, color: 'text-red-600 bg-red-50' },
    PROCESSING: { icon: Loader2, color: 'text-blue-600 bg-blue-50 animate-spin' },
    PENDING: { icon: Clock, color: 'text-yellow-600 bg-yellow-50' },
  };

  const status = statusConfig[document.ingestionStatus as keyof typeof statusConfig] || statusConfig.PENDING;
  const StatusIcon = status.icon;

  const formatFileSize = (bytes?: number) => {
    if (!bytes) return 'N/A';
    if (bytes < 1024) return `${bytes} B`;
    if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
    return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
  };

  const formatDate = (dateStr: string) => {
    return new Date(dateStr).toLocaleDateString('en-US', {
      month: 'short',
      day: 'numeric',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
    });
  };

  return (
    <div className="bg-white rounded-lg border border-gray-200 p-4 hover:shadow-md transition-shadow">
      <div className="flex items-start justify-between">
        <div className="flex items-start gap-3">
          <div className="w-10 h-10 bg-gray-100 rounded-lg flex items-center justify-center">
            <FileText className="w-5 h-5 text-gray-600" />
          </div>
          <div>
            <h3 className="font-medium text-gray-900 line-clamp-1">{document.title}</h3>
            <div className="flex items-center gap-3 mt-1 text-sm text-gray-500">
              <span>{formatFileSize(document.fileSize)}</span>
              {document.wordCount && <span>{document.wordCount.toLocaleString()} words</span>}
              {document.chunkCount !== undefined && (
                <span className="flex items-center gap-1">
                  <Database className="w-3 h-3" />
                  {document.chunkCount} chunks
                </span>
              )}
            </div>
          </div>
        </div>

        <div className={clsx('flex items-center gap-1 px-2 py-1 rounded-full text-xs font-medium', status.color)}>
          <StatusIcon className="w-3 h-3" />
          <span>{document.ingestionStatus}</span>
        </div>
      </div>

      <div className="flex items-center justify-between mt-4 pt-4 border-t border-gray-100">
        <span className="text-xs text-gray-400">{formatDate(document.createdAt)}</span>
        
        <div className="flex items-center gap-2">
          <button
            onClick={() => onView?.(document.id)}
            className="px-3 py-1 text-xs font-medium text-primary-600 hover:bg-primary-50 rounded-md transition-colors"
          >
            View
          </button>
          <button
            onClick={() => onDelete?.(document.id)}
            className="px-3 py-1 text-xs font-medium text-red-600 hover:bg-red-50 rounded-md transition-colors"
          >
            Delete
          </button>
        </div>
      </div>
    </div>
  );
}

export default DocumentCard;