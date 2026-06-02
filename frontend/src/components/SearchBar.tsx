import { Search, Loader2, Send } from 'lucide-react';
import clsx from 'clsx';
import { useState } from 'react';

interface SearchBarProps {
  onSearch: (query: string) => Promise<void>;
  placeholder?: string;
  disabled?: boolean;
}

function SearchBar({ onSearch, placeholder = 'Search...', disabled = false }: SearchBarProps) {
  const [query, setQuery] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!query.trim() || loading || disabled) return;

    setLoading(true);
    try {
      await onSearch(query.trim());
    } finally {
      setLoading(false);
    }
  };

  return (
    <form onSubmit={handleSubmit} className="relative">
      <div className="absolute inset-y-0 left-0 pl-4 flex items-center pointer-events-none">
        <Search className="w-5 h-5 text-gray-400" />
      </div>
      
      <input
        type="text"
        value={query}
        onChange={(e) => setQuery(e.target.value)}
        placeholder={placeholder}
        disabled={disabled || loading}
        className={clsx(
          'w-full pl-12 pr-12 py-3 rounded-xl border border-gray-200',
          'focus:outline-none focus:ring-2 focus:ring-primary-500 focus:border-transparent',
          'placeholder-gray-400 transition-all',
          disabled && 'bg-gray-50 cursor-not-allowed'
        )}
      />

      <button
        type="submit"
        disabled={!query.trim() || loading || disabled}
        className={clsx(
          'absolute inset-y-0 right-0 pr-4 flex items-center',
          'text-primary-600 hover:text-primary-700 disabled:text-gray-300'
        )}
      >
        {loading ? (
          <Loader2 className="w-5 h-5 animate-spin" />
        ) : (
          <Send className="w-5 h-5" />
        )}
      </button>
    </form>
  );
}

export default SearchBar;