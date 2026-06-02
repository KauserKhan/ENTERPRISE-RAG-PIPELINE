import { useState, useRef, useEffect } from 'react';
import { ragApi } from '../services/api';
import { useAppStore } from '../hooks/useAppStore';
import { Send, Bot, User, Loader2, Database, Zap, MessageSquare } from 'lucide-react';
import clsx from 'clsx';

function Chat() {
  const [query, setQuery] = useState('');
  const [loading, setLoading] = useState(false);
  const [sources, setSources] = useState<any[]>([]);
  const { messages, addMessage, clearMessages, sessionId } = useAppStore();
  const messagesEndRef = useRef<HTMLDivElement>(null);

  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  };

  useEffect(() => {
    scrollToBottom();
  }, [messages]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!query.trim() || loading) return;

    const userMessage = query.trim();
    setQuery('');
    addMessage('user', userMessage);

    setLoading(true);
    try {
      const response = await ragApi.query(userMessage, {
        sessionId,
        topK: 10,
        vectorWeight: 0.7,
        bm25Weight: 0.3,
      });

      addMessage('assistant', response.response);
      setSources(response.sources || []);
    } catch (error: any) {
      addMessage('assistant', `Error: ${error.response?.data?.message || 'Failed to process query'}`);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="flex flex-col h-[calc(100vh-8rem)]">
      {/* Header */}
      <div className="flex items-center justify-between mb-4">
        <div className="flex items-center gap-3">
          <div className="p-2 bg-primary-100 rounded-lg">
            <MessageSquare className="w-5 h-5 text-primary-600" />
          </div>
          <div>
            <h2 className="font-semibold text-gray-900">RAG Chat</h2>
            <p className="text-xs text-gray-500">Hybrid search with BM25 reranking</p>
          </div>
        </div>
        <button
          onClick={clearMessages}
          className="text-sm text-gray-500 hover:text-gray-700"
        >
          Clear chat
        </button>
      </div>

      {/* Messages */}
      <div className="flex-1 overflow-y-auto space-y-4 mb-4">
        {messages.length === 0 ? (
          <div className="flex flex-col items-center justify-center h-full text-center">
            <div className="p-4 bg-gray-100 rounded-full mb-4">
              <Bot className="w-8 h-8 text-gray-400" />
            </div>
            <h3 className="text-lg font-medium text-gray-700">Start a conversation</h3>
            <p className="text-sm text-gray-500 mt-1 max-w-md">
              Ask questions about your documents and get accurate answers 
              powered by hybrid vector and keyword search.
            </p>

            {/* Example queries */}
            <div className="mt-6 grid grid-cols-2 gap-2 max-w-lg">
              {[
                'What is the main topic?',
                'Summarize the key points',
                'Find relevant examples',
                'Explain the concepts',
              ].map((example, i) => (
                <button
                  key={i}
                  onClick={() => setQuery(example)}
                  className="px-4 py-2 text-sm text-left bg-gray-50 hover:bg-gray-100 rounded-lg border border-gray-200"
                >
                  {example}
                </button>
              ))}
            </div>
          </div>
        ) : (
          messages.map((message, index) => (
            <div
              key={index}
              className={clsx(
                'flex items-start gap-3',
                message.role === 'user' ? 'flex-row-reverse' : ''
              )}
            >
              <div className={clsx(
                'w-8 h-8 rounded-full flex items-center justify-center flex-shrink-0',
                message.role === 'user' ? 'bg-primary-100' : 'bg-secondary-100'
              )}>
                {message.role === 'user' ? (
                  <User className="w-4 h-4 text-primary-600" />
                ) : (
                  <Bot className="w-4 h-4 text-secondary-600" />
                )}
              </div>

              <div className={clsx(
                'max-w-[70%] rounded-2xl px-4 py-3',
                message.role === 'user' 
                  ? 'bg-primary-600 text-white' 
                  : 'bg-gray-100 text-gray-900'
              )}>
                <p className="whitespace-pre-wrap">{message.content}</p>
              </div>
            </div>
          ))
        )}

        {loading && (
          <div className="flex items-start gap-3">
            <div className="w-8 h-8 rounded-full bg-secondary-100 flex items-center justify-center">
              <Bot className="w-4 h-4 text-secondary-600" />
            </div>
            <div className="bg-gray-100 rounded-2xl px-4 py-3">
              <Loader2 className="w-5 h-5 animate-spin text-gray-500" />
            </div>
          </div>
        )}

        <div ref={messagesEndRef} />
      </div>

      {/* Sources */}
      {sources.length > 0 && (
        <div className="mb-4 p-4 bg-gray-50 rounded-lg max-h-48 overflow-y-auto">
          <h4 className="font-medium text-gray-700 mb-2 flex items-center gap-2">
            <Database className="w-4 h-4" />
            Retrieved Sources ({sources.length})
          </h4>
          <div className="space-y-2">
            {sources.map((source, i) => (
              <div key={i} className="text-sm bg-white p-3 rounded-lg border border-gray-200">
                <div className="flex items-center justify-between mb-1">
                  <span className="font-medium text-gray-700">
                    Chunk {source.chunkIndex + 1}
                  </span>
                  <span className="text-xs text-gray-400">
                    Score: {source.score?.toFixed(3)}
                  </span>
                </div>
                <p className="text-gray-600 text-xs line-clamp-2">
                  {source.chunkText}
                </p>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Input */}
      <form onSubmit={handleSubmit} className="flex gap-3">
        <input
          type="text"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder="Ask a question about your documents..."
          disabled={loading}
          className="flex-1 px-4 py-3 rounded-xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-500"
        />
        <button
          type="submit"
          disabled={!query.trim() || loading}
          className={clsx(
            'px-6 py-3 rounded-xl font-medium text-white transition-colors',
            'bg-primary-600 hover:bg-primary-700',
            'disabled:bg-gray-400 disabled:cursor-not-allowed'
          )}
        >
          <Send className="w-5 h-5" />
        </button>
      </form>

      {/* Search Info */}
      <div className="mt-2 flex items-center gap-4 text-xs text-gray-500">
        <span className="flex items-center gap-1">
          <Zap className="w-3 h-3" />
          Hybrid Search
        </span>
        <span>Vector: 70% | BM25: 30%</span>
        <span>RRF K=60</span>
      </div>
    </div>
  );
}

export default Chat;