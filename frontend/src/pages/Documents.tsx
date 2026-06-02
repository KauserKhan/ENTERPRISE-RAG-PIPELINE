import { useEffect, useState, useCallback } from 'react';
import { documentApi } from '../services/api';
import DocumentCard from '../components/DocumentCard';
import SearchBar from '../components/SearchBar';
import { Loader2, RefreshCw, ChevronLeft, ChevronRight } from 'lucide-react';
import clsx from 'clsx';

function Documents() {
  const [documents, setDocuments] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [currentPage, setCurrentPage] = useState(0);
  const [searchResults, setSearchResults] = useState<any[] | null>(null);

  const loadDocuments = useCallback(async (page = 0) => {
    setLoading(true);
    try {
      const response = await documentApi.getAll(page, 12);
      setDocuments(response.content || []);
      setTotalPages(response.totalPages || 0);
      setTotalElements(response.totalElements || 0);
      setCurrentPage(page);
    } catch (error) {
      console.error('Failed to load documents:', error);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadDocuments();
  }, [loadDocuments]);

  const handleSearch = async (keyword: string) => {
    setLoading(true);
    try {
      const results = await documentApi.search(keyword);
      setSearchResults(results);
    } catch (error) {
      console.error('Search failed:', error);
    } finally {
      setLoading(false);
    }
  };

  const handleDelete = async (id: string) => {
    if (!confirm('Are you sure you want to delete this document?')) return;

    try {
      await documentApi.delete(id);
      loadDocuments(currentPage);
    } catch (error) {
      console.error('Delete failed:', error);
    }
  };

  const handleView = async (id: string) => {
    try {
      const chunks = await documentApi.getChunks(id);
      console.log('Document chunks:', chunks);
      // TODO: Show chunks in a modal
    } catch (error) {
      console.error('Failed to load chunks:', error);
    }
  };

  const displayDocuments = searchResults !== null ? searchResults : documents;

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Documents</h1>
          <p className="text-sm text-gray-500 mt-1">
            {totalElements.toLocaleString()} documents indexed
          </p>
        </div>
        <button
          onClick={() => loadDocuments(currentPage)}
          className="flex items-center gap-2 px-4 py-2 text-sm font-medium text-gray-700 bg-white border border-gray-200 rounded-lg hover:bg-gray-50"
        >
          <RefreshCw className="w-4 h-4" />
          Refresh
        </button>
      </div>

      {/* Search */}
      <SearchBar
        onSearch={handleSearch}
        placeholder="Search documents by title or content..."
      />

      {/* Documents Grid */}
      {loading ? (
        <div className="flex items-center justify-center h-64">
          <Loader2 className="w-8 h-8 animate-spin text-primary-600" />
        </div>
      ) : displayDocuments.length === 0 ? (
        <div className="text-center py-12">
          <p className="text-gray-500">No documents found</p>
          <p className="text-sm text-gray-400 mt-1">
            Upload documents to get started
          </p>
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {displayDocuments.map((doc) => (
            <DocumentCard
              key={doc.id}
              document={doc}
              onDelete={handleDelete}
              onView={handleView}
            />
          ))}
        </div>
      )}

      {/* Pagination */}
      {searchResults === null && totalPages > 1 && (
        <div className="flex items-center justify-between">
          <p className="text-sm text-gray-500">
            Page {currentPage + 1} of {totalPages}
          </p>
          <div className="flex items-center gap-2">
            <button
              onClick={() => loadDocuments(currentPage - 1)}
              disabled={currentPage === 0}
              className={clsx(
                'p-2 rounded-lg border border-gray-200',
                'hover:bg-gray-50 disabled:opacity-50 disabled:cursor-not-allowed'
              )}
            >
              <ChevronLeft className="w-4 h-4" />
            </button>
            <button
              onClick={() => loadDocuments(currentPage + 1)}
              disabled={currentPage >= totalPages - 1}
              className={clsx(
                'p-2 rounded-lg border border-gray-200',
                'hover:bg-gray-50 disabled:opacity-50 disabled:cursor-not-allowed'
              )}
            >
              <ChevronRight className="w-4 h-4" />
            </button>
          </div>
        </div>
      )}

      {searchResults !== null && (
        <button
          onClick={() => setSearchResults(null)}
          className="text-sm text-primary-600 hover:text-primary-700"
        >
          Clear search results
        </button>
      )}
    </div>
  );
}

export default Documents;